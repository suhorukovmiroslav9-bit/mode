package com.elementalx.disaster.disasters;

import com.elementalx.disaster.DisasterEvent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluids;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * Flood / Tsunami — water rises 10-15 blocks, a wave moves inland.
 */
public class FloodDisaster extends BaseDisaster {

    private final List<BlockPos> placedWater = new ArrayList<>();
    private int waveProgress = 0;
    private int waveDir = 0; // 0=north, 1=east, 2=south, 3=west

    @Override
    public void start(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        placedWater.clear();
        waveProgress = 0;
        waveDir = random.nextInt(4);

        // Initial water rise in center area
        raiseWater(world, center, 20, 5 + event.getIntensity() * 5);
    }

    @Override
    public void tick(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        int ticks = event.getTicksRemaining();
        int total = event.getTotalTicks();

        // Wave advances every 10 ticks
        if (ticks % 10 == 0 && waveProgress < event.getRadius()) {
            waveProgress += 3;
            advanceTsunamiWave(world, center, waveProgress, 10 + event.getIntensity() * 3);
        }

        // Ambient wave particles
        if (ticks % 5 == 0) {
            for (int i = 0; i < 10; i++) {
                BlockPos rp = randomOffsetPos(center, Math.min(waveProgress + 5, event.getRadius()));
                world.spawnParticles(ParticleTypes.SPLASH,
                        rp.getX(), center.getY() + 3, rp.getZ(), 5, 2, 0.5, 2, 0.2);
            }
        }

        // Drain water in last 20% of duration
        if (ticks < total * 0.2 && ticks % 5 == 0) {
            drainWater(world, 20);
        }
    }

    private void raiseWater(ServerWorld world, BlockPos center, int radius, int height) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx*dx + dz*dz > radius*radius) continue;
                BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING,
                        center.add(dx, 0, dz));
                for (int h = 0; h < height; h++) {
                    BlockPos water = surface.up(h);
                    if (world.getBlockState(water).isAir()) {
                        world.setBlockState(water, Blocks.WATER.getDefaultState(), Block.NOTIFY_ALL);
                        placedWater.add(water);
                    }
                }
            }
        }
    }

    private void advanceTsunamiWave(ServerWorld world, BlockPos center, int dist, int height) {
        // Direction vector
        int[] dx = {0, 1, 0, -1};
        int[] dz = {-1, 0, 1, 0};
        int wx = dx[waveDir];
        int wz = dz[waveDir];

        // Create a wall of water perpendicular to movement direction
        int perpRange = 40;
        for (int perp = -perpRange; perp <= perpRange; perp++) {
            int px = center.getX() + wx * dist + (waveDir % 2 == 0 ? perp : 0);
            int pz = center.getZ() + wz * dist + (waveDir % 2 == 1 ? perp : 0);
            BlockPos colBase = new BlockPos(px, 0, pz);
            BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, colBase);

            for (int h = -2; h < height; h++) {
                BlockPos wp = surface.up(h);
                BlockState state = world.getBlockState(wp);
                if (state.isAir() || state.getFluidState().isOf(Fluids.EMPTY)) {
                    // Don't place over obsidian/bedrock
                    if (!state.isOf(Blocks.OBSIDIAN) && !state.isOf(Blocks.BEDROCK)) {
                        if (!state.isAir()) {
                            world.breakBlock(wp, true); // Sweep away loose blocks
                        }
                        world.setBlockState(wp, Blocks.WATER.getDefaultState(), Block.NOTIFY_ALL);
                        placedWater.add(wp);
                    }
                }
            }
        }

        // Big splash particles at wave front
        BlockPos waveFront = new BlockPos(
                center.getX() + wx * dist,
                center.getY() + height,
                center.getZ() + wz * dist);
        world.spawnParticles(ParticleTypes.SPLASH,
                waveFront.getX(), waveFront.getY(), waveFront.getZ(),
                50, 20, 2, 20, 0.5);
    }

    private void drainWater(ServerWorld world, int count) {
        for (int i = 0; i < count && !placedWater.isEmpty(); i++) {
            int idx = placedWater.size() - 1;
            BlockPos pos = placedWater.remove(idx);
            if (world.getBlockState(pos).isOf(Blocks.WATER)) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
    }

    @Override
    public void end(DisasterEvent event) {
        // Drain remaining water
        ServerWorld world = event.getWorld();
        drainWater(world, placedWater.size());
    }

    @Override
    public int getDurationTicks(int intensity) {
        return 5 * 60 * 20; // 5 minutes
    }
}
