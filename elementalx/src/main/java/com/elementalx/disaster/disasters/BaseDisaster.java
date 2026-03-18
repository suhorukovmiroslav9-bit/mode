package com.elementalx.disaster.disasters;

import com.elementalx.disaster.DisasterEvent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.List;
import java.util.Random;

public abstract class BaseDisaster {

    protected final Random random = new Random();

    /** Called once when disaster begins */
    public abstract void start(DisasterEvent event);

    /** Called every server tick while disaster is active */
    public abstract void tick(DisasterEvent event);

    /** Called once when disaster ends */
    public abstract void end(DisasterEvent event);

    /** Duration in server ticks based on intensity */
    public abstract int getDurationTicks(int intensity);

    // ===== Utility Methods =====

    protected List<ServerPlayerEntity> getPlayersInRadius(ServerWorld world, BlockPos center, int radius) {
        Box box = new Box(center).expand(radius);
        return world.getEntitiesByClass(ServerPlayerEntity.class, box, p -> true);
    }

    protected BlockPos findSurface(ServerWorld world, BlockPos pos) {
        BlockPos surface = world.getTopPosition(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, pos);
        return surface;
    }

    protected void spawnParticlesAtPos(ServerWorld world, ParticleEffect particle, BlockPos pos,
                                        int count, double spread) {
        world.spawnParticles(particle,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                count, spread, spread, spread, 0.1);
    }

    protected void safeFillSphere(ServerWorld world, BlockPos center, int radius, BlockState fill) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx*dx + dy*dy + dz*dz <= radius*radius) {
                        BlockPos p = center.add(dx, dy, dz);
                        world.setBlockState(p, fill, Block.NOTIFY_ALL);
                    }
                }
            }
        }
    }

    protected BlockPos randomOffsetPos(BlockPos center, int range) {
        int dx = random.nextInt(range * 2) - range;
        int dz = random.nextInt(range * 2) - range;
        return center.add(dx, 0, dz);
    }
}
