package com.elementalx.disaster.disasters;

import com.elementalx.block.ModBlocks;
import com.elementalx.disaster.DisasterEvent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * Volcano — eruption with lava bombs, ash, and lava flows.
 */
public class VolcanoDisaster extends BaseDisaster {

    private BlockPos volcanoTop;
    private final List<BlockPos> lavaFlowBlocks = new ArrayList<>();
    private int phase = 0; // 0=ash, 1=eruption

    @Override
    public void start(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        lavaFlowBlocks.clear();
        phase = 0;

        // Find the highest point — volcano top
        volcanoTop = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, center).up();

        // Phase 1: ash and smoke (first 5 seconds)
        spawnAshCloud(world, volcanoTop, 30);
    }

    @Override
    public void tick(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        int total = event.getTotalTicks();
        int remaining = event.getTicksRemaining();

        // Phase 0: Ash/smoke (first 30%)
        if (remaining > total * 0.7) {
            if (remaining % 10 == 0) {
                spawnAshCloud(world, volcanoTop, 20);
                placeAsh(world, event.getCenter(), event.getRadius() / 2, event.getIntensity());
            }
        }
        // Phase 1: Full eruption
        else {
            // Smoke + ash
            if (remaining % 5 == 0) {
                spawnAshCloud(world, volcanoTop, 40);
                placeAsh(world, event.getCenter(), event.getRadius(), event.getIntensity());
            }

            // Lava bombs every 20 ticks
            if (remaining % 20 == 0) {
                launchLavaBombs(world, volcanoTop, event.getCenter(), event.getIntensity());
            }

            // Lava flow every 40 ticks
            if (remaining % 40 == 0) {
                spreadLava(world, volcanoTop, event.getIntensity());
            }

            // Damage players near lava
            if (remaining % 20 == 0) {
                List<ServerPlayerEntity> players = getPlayersInRadius(world, event.getCenter(), event.getRadius());
                for (ServerPlayerEntity player : players) {
                    if (player.getBlockPos().isWithinDistance(volcanoTop, 20)) {
                        player.damage(world.getDamageSources().inFire(), 3.0f);
                    }
                }
            }
        }
    }

    private void spawnAshCloud(ServerWorld world, BlockPos top, int count) {
        for (int i = 0; i < count; i++) {
            double dx = (random.nextDouble() - 0.5) * 10;
            double dz = (random.nextDouble() - 0.5) * 10;
            world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    top.getX() + dx, top.getY() + 2, top.getZ() + dz,
                    3, 2, 3, 2, 0.1);
        }
        // Large ash cloud going upward
        world.spawnParticles(ParticleTypes.LARGE_SMOKE,
                top.getX(), top.getY() + 5, top.getZ(), 10, 3, 1, 3, 0.05);
    }

    private void placeAsh(ServerWorld world, BlockPos center, int radius, int intensity) {
        int count = 5 + intensity * 5;
        for (int i = 0; i < count; i++) {
            BlockPos rp = randomOffsetPos(center, radius);
            BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
            if (world.getBlockState(surface.up()).isAir()) {
                world.setBlockState(surface.up(), ModBlocks.ASH.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
    }

    private void launchLavaBombs(ServerWorld world, BlockPos top, BlockPos center, int intensity) {
        int bombs = 1 + intensity;
        for (int i = 0; i < bombs; i++) {
            BlockPos target = randomOffsetPos(center, 50);
            Vec3d targetVec = Vec3d.ofCenter(target);
            Vec3d startVec = Vec3d.ofCenter(top);

            Vec3d dir = targetVec.subtract(startVec).normalize();

            FireballEntity fireball = new FireballEntity(world, null,
                    dir.x * 1.5, dir.y * 1.5 + 0.5, dir.z * 1.5);
            fireball.setPosition(startVec);
            fireball.explosionPower = 2 + intensity;
            world.spawnEntity(fireball);
        }
    }

    private static final int[][] LAVA_DIRS = {{1,0},{-1,0},{0,1},{0,-1}};

    private void spreadLava(ServerWorld world, BlockPos top, int intensity) {
        if (lavaFlowBlocks.isEmpty()) {
            world.setBlockState(top, Blocks.LAVA.getDefaultState(), Block.NOTIFY_ALL);
            lavaFlowBlocks.add(top);
            return;
        }
        BlockPos last = lavaFlowBlocks.get(lavaFlowBlocks.size() - 1);
        for (int[] dir : LAVA_DIRS) {
            BlockPos next = last.add(dir[0], -1, dir[1]);
            if (world.getBlockState(next).isAir()) {
                world.setBlockState(next, Blocks.LAVA.getDefaultState(), Block.NOTIFY_ALL);
                lavaFlowBlocks.add(next);
                break;
            }
        }
    }

    @Override
    public void end(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        // Lava cools to obsidian
        for (BlockPos pos : lavaFlowBlocks) {
            if (world.getBlockState(pos).isOf(Blocks.LAVA)) {
                world.setBlockState(pos, Blocks.OBSIDIAN.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
        lavaFlowBlocks.clear();
    }

    @Override
    public int getDurationTicks(int intensity) {
        return switch (intensity) {
            case 0 -> 2 * 60 * 20;
            case 2 -> 5 * 60 * 20;
            default -> 3 * 60 * 20;
        };
    }
}
