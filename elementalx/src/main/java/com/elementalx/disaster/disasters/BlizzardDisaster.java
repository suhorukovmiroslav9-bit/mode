package com.elementalx.disaster.disasters;

import com.elementalx.disaster.DisasterEvent;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;

public class BlizzardDisaster extends BaseDisaster {

    private final List<BlockPos> frozenWater   = new ArrayList<>();
    private final List<BlockPos> permafrostPlaced = new ArrayList<>();

    @Override
    public void start(DisasterEvent event) {
        frozenWater.clear();
        permafrostPlaced.clear();
    }

    @Override
    public void tick(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        int intensity = event.getIntensity();

        if (event.getTicksRemaining() % 10 == 0)
            freezeWater(world, center, event.getRadius(), intensity);

        if (event.getTicksRemaining() % 3 == 0) {
            for (int i = 0; i < 15; i++) {
                BlockPos rp = randomOffsetPos(center, event.getRadius());
                BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
                world.spawnParticles(ParticleTypes.SNOWFLAKE,
                        rp.getX(), surface.getY() + 5 + random.nextInt(10), rp.getZ(),
                        3, 2, 0.5, 2, 0.1);
            }
        }

        if (event.getTicksRemaining() % 20 == 0) {
            List<ServerPlayerEntity> players = getPlayersInRadius(world, center, event.getRadius());
            for (ServerPlayerEntity player : players) {
                int armor = countArmor(player);
                if (armor < 2) {
                    player.damage(world.getDamageSources().freeze(), 1.0f + (2 - armor));
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
                }
            }
        }

        if (event.getTicksRemaining() % 80 == 0 && intensity >= 1)
            spawnIceberg(world, center);

        if (event.getTicksRemaining() % 30 == 0) {
            BlockPos rp = randomOffsetPos(center, event.getRadius());
            BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
            var state = world.getBlockState(surface);
            if (state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.DIRT)) {
                world.setBlockState(surface, Blocks.PACKED_ICE.getDefaultState(), Block.NOTIFY_ALL);
                permafrostPlaced.add(surface);
            }
        }
    }

    private void freezeWater(ServerWorld world, BlockPos center, int radius, int intensity) {
        for (int i = 0; i < 5 + intensity * 5; i++) {
            BlockPos rp = randomOffsetPos(center, radius);
            BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                BlockPos check = surface.add(dx, 0, dz);
                if (world.getBlockState(check).isOf(Blocks.WATER)) {
                    world.setBlockState(check, Blocks.ICE.getDefaultState(), Block.NOTIFY_ALL);
                    frozenWater.add(check);
                }
            }
        }
    }

    private void spawnIceberg(ServerWorld world, BlockPos center) {
        BlockPos rp = randomOffsetPos(center, 30);
        BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
        int height = 5 + random.nextInt(8), baseR = 3 + random.nextInt(3);
        for (int dy = 0; dy < height; dy++) {
            int r = Math.max(1, baseR - dy / 2);
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (dx*dx + dz*dz <= r*r) {
                    BlockPos bp = surface.add(dx, dy, dz);
                    var s = world.getBlockState(bp);
                    if (s.isAir() || s.isOf(Blocks.WATER))
                        world.setBlockState(bp, Blocks.ICE.getDefaultState(), Block.NOTIFY_ALL);
                }
            }
        }
    }

    private int countArmor(ServerPlayerEntity player) {
        int c = 0;
        for (int i = 0; i < 4; i++) if (!player.getInventory().getArmorStack(i).isEmpty()) c++;
        return c;
    }

    @Override
    public void end(DisasterEvent event) { frozenWater.clear(); permafrostPlaced.clear(); }

    @Override
    public int getDurationTicks(int intensity) {
        return switch (intensity) { case 0 -> 2*60*20; case 2 -> 5*60*20; default -> 3*60*20; };
    }
}
