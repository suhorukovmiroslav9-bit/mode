package com.elementalx.disaster.disasters;

import com.elementalx.block.ModBlocks;
import com.elementalx.disaster.DisasterEvent;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class MeteorShowerDisaster extends BaseDisaster {

    private int meteorsSpawned = 0;
    private int maxMeteors;

    // Pending impacts: [tick_to_impact, centerX, surfaceY, centerZ]
    private final Deque<long[]> pendingImpacts = new ArrayDeque<>();
    private long tickCounter = 0;

    @Override
    public void start(DisasterEvent event) {
        meteorsSpawned = 0;
        maxMeteors = 20 + random.nextInt(31);
        pendingImpacts.clear();
        tickCounter = 0;
    }

    @Override
    public void tick(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        int intensity = event.getIntensity();
        tickCounter++;

        int spawnInterval = Math.max(10, 50 - intensity * 15);
        if (meteorsSpawned < maxMeteors && event.getTicksRemaining() % spawnInterval == 0) {
            spawnMeteor(world, center, event.getRadius());
            meteorsSpawned++;
        }

        // Streak particles
        if (event.getTicksRemaining() % 3 == 0 && meteorsSpawned < maxMeteors) {
            BlockPos rp = randomOffsetPos(center, event.getRadius());
            world.spawnParticles(ParticleTypes.FLAME,
                    rp.getX(), world.getTopY() + 10, rp.getZ(), 3, 5, 10, 5, 0.8);
        }

        // Process pending impacts
        while (!pendingImpacts.isEmpty() && pendingImpacts.peek()[0] <= tickCounter) {
            long[] impact = pendingImpacts.poll();
            BlockPos iCenter = new BlockPos((int)impact[1], (int)impact[2], (int)impact[3]);
            createCrater(world, iCenter);
        }
    }

    private void spawnMeteor(ServerWorld world, BlockPos center, int radius) {
        BlockPos groundTarget = randomOffsetPos(center, radius);
        BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, groundTarget);
        int spawnY = surface.getY() + 80;

        BlockPos spawnPos = new BlockPos(groundTarget.getX(), spawnY, groundTarget.getZ());
        FallingBlockEntity meteor = FallingBlockEntity.spawnFromBlock(
                world, spawnPos, Blocks.MAGMA_BLOCK.getDefaultState());
        meteor.setVelocity(0, -3.0, 0);
        meteor.dropItem = false;

        // At 3 blocks/tick falling 80 blocks → ~27 ticks to land
        pendingImpacts.add(new long[]{ tickCounter + 27,
                groundTarget.getX(), surface.getY(), groundTarget.getZ() });
    }

    private void createCrater(ServerWorld world, BlockPos center) {
        int craterRadius = 3 + random.nextInt(3);

        for (int dx = -craterRadius; dx <= craterRadius; dx++) {
            for (int dy = -craterRadius; dy <= 1; dy++) {
                for (int dz = -craterRadius; dz <= craterRadius; dz++) {
                    if (dx*dx + dy*dy + dz*dz <= craterRadius*craterRadius) {
                        BlockPos p = center.add(dx, dy, dz);
                        if (!world.getBlockState(p).isOf(Blocks.BEDROCK))
                            world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                    }
                }
            }
        }

        world.setBlockState(center.down(), ModBlocks.METEOR_ORE.getDefaultState(), Block.NOTIFY_ALL);

        for (int dx = -craterRadius-1; dx <= craterRadius+1; dx++) {
            for (int dz = -craterRadius-1; dz <= craterRadius+1; dz++) {
                BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, center.add(dx, 0, dz));
                if (world.getBlockState(surface.up()).isAir())
                    world.setBlockState(surface.up(), Blocks.FIRE.getDefaultState(), Block.NOTIFY_ALL);
            }
        }

        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER,
                center.getX(), center.getY(), center.getZ(), 3, 3, 2, 3, 0.5);
        world.spawnParticles(ParticleTypes.LAVA,
                center.getX(), center.getY(), center.getZ(), 20, 3, 2, 3, 0.3);

        List<ServerPlayerEntity> players = world.getPlayers();
        for (ServerPlayerEntity player : players) {
            double dist = player.getPos().distanceTo(Vec3d.ofCenter(center));
            if (dist < craterRadius + 3)
                player.damage(world.getDamageSources().generic(), Float.MAX_VALUE);
            else if (dist < craterRadius + 8)
                player.damage(world.getDamageSources().generic(), 15.0f);
        }
    }

    @Override
    public void end(DisasterEvent event) { pendingImpacts.clear(); }

    @Override
    public int getDurationTicks(int intensity) {
        return switch (intensity) { case 0 -> 90*20; case 2 -> 3*60*20; default -> 2*60*20; };
    }
}
