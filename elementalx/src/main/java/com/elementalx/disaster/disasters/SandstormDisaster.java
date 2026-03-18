package com.elementalx.disaster.disasters;

import com.elementalx.disaster.DisasterEvent;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * Sandstorm — blinding particles, damage without helmet, new dunes.
 */
public class SandstormDisaster extends BaseDisaster {

    private final List<BlockPos> spawnedDunes = new ArrayList<>();

    @Override
    public void start(DisasterEvent event) {
        spawnedDunes.clear();
    }

    @Override
    public void tick(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        int intensity = event.getIntensity();

        // Dense sand particles from all directions
        if (event.getTicksRemaining() % 2 == 0) {
            spawnSandParticles(world, center, event.getRadius(), intensity);
        }

        // Damage players without helmet every 40 ticks
        if (event.getTicksRemaining() % 40 == 0) {
            List<ServerPlayerEntity> players = getPlayersInRadius(world, center, event.getRadius());
            for (ServerPlayerEntity player : players) {
                boolean hasHelm = !player.getInventory().getArmorStack(3).isEmpty();
                if (!hasHelm) {
                    player.damage(world.getDamageSources().generic(), 1.0f);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0));
                }
            }
        }

        // Spawn temporary dunes every 60 ticks
        if (event.getTicksRemaining() % 60 == 0) {
            spawnDune(world, center, event.getRadius());
        }

        // Cover player footprints (fill grass with sand)
        if (event.getTicksRemaining() % 30 == 0) {
            coverTracks(world, center, event.getRadius() / 2);
        }
    }

    private void spawnSandParticles(ServerWorld world, BlockPos center, int radius, int intensity) {
        int count = 10 + intensity * 10;
        for (int i = 0; i < count; i++) {
            double px = center.getX() + (random.nextDouble() - 0.5) * radius * 2;
            double pz = center.getZ() + (random.nextDouble() - 0.5) * radius * 2;
            BlockPos col = new BlockPos((int)px, center.getY(), (int)pz);
            int groundY = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, col).getY();

            double py = groundY + random.nextDouble() * 5;
            // Sand-colored particles
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.SAND.getDefaultState()),
                    px, py, pz, 3, 2, 0.5, 2, 0.4);
        }
    }

    private void spawnDune(ServerWorld world, BlockPos center, int radius) {
        BlockPos rp = randomOffsetPos(center, radius);
        BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
        int duneH = 2 + random.nextInt(3);
        int duneR = 3 + random.nextInt(4);

        for (int dx = -duneR; dx <= duneR; dx++) {
            for (int dz = -duneR; dz <= duneR; dz++) {
                int dist = Math.abs(dx) + Math.abs(dz);
                int h = Math.max(0, duneH - dist / 2);
                for (int y = 0; y <= h; y++) {
                    BlockPos bp = surface.add(dx, y, dz);
                    if (world.getBlockState(bp).isAir() || world.getBlockState(bp).isOf(Blocks.GRASS_BLOCK)) {
                        world.setBlockState(bp, Blocks.SAND.getDefaultState(), Block.NOTIFY_ALL);
                        spawnedDunes.add(bp);
                    }
                }
            }
        }
    }

    private void coverTracks(ServerWorld world, BlockPos center, int radius) {
        for (int i = 0; i < 5; i++) {
            BlockPos rp = randomOffsetPos(center, radius);
            BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
            if (world.getBlockState(surface).isOf(Blocks.GRASS_BLOCK)) {
                world.setBlockState(surface, Blocks.SAND.getDefaultState(), Block.NOTIFY_ALL);
                spawnedDunes.add(surface);
            }
        }
    }

    @Override
    public void end(DisasterEvent event) {
        // Dunes stay (they're permanent)
        spawnedDunes.clear();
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
