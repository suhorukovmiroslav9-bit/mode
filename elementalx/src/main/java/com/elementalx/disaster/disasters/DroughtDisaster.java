package com.elementalx.disaster.disasters;

import com.elementalx.disaster.DisasterEvent;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;

public class DroughtDisaster extends BaseDisaster {

    private final List<BlockPos> driedWater = new ArrayList<>();

    @Override
    public void start(DisasterEvent event) {
        driedWater.clear();
        event.getWorld().setWeather(0, 0, false, false);
    }

    @Override
    public void tick(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        int intensity = event.getIntensity();

        if (event.getTicksRemaining() % 20 == 0) {
            for (int i = 0; i < 5 + intensity * 3; i++) {
                BlockPos rp = randomOffsetPos(center, event.getRadius());
                for (int dy = -5; dy <= 5; dy++) {
                    BlockPos check = rp.add(0, dy, 0);
                    if (world.getBlockState(check).isOf(Blocks.WATER)) {
                        world.setBlockState(check, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                        driedWater.add(check);
                        break;
                    }
                }
            }
        }

        if (event.getTicksRemaining() % 40 == 0) {
            for (int i = 0; i < 3; i++) {
                BlockPos rp = randomOffsetPos(center, event.getRadius());
                BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
                if (world.getBlockState(surface).isOf(Blocks.FARMLAND)) {
                    world.setBlockState(surface, Blocks.DIRT.getDefaultState(), Block.NOTIFY_ALL);
                }
            }
        }

        if (event.getTicksRemaining() % 5 == 0) {
            BlockPos rp = randomOffsetPos(center, event.getRadius() / 2);
            BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
            world.spawnParticles(ParticleTypes.FLAME,
                    surface.getX(), surface.getY() + 0.1, surface.getZ(), 1, 0.5, 0.01, 0.5, 0.02);
        }
    }

    @Override
    public void end(DisasterEvent event) { driedWater.clear(); }

    @Override
    public int getDurationTicks(int intensity) {
        return switch (intensity) { case 0 -> 3*60*20; case 2 -> 5*60*20; default -> 4*60*20; };
    }
}
