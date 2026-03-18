package com.elementalx.disaster.disasters;

import com.elementalx.disaster.DisasterEvent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.List;

/**
 * Earthquake — cracks in the ground, camera shake (sent via packet),
 * 10% chance of lava from fissures.
 */
public class EarthquakeDisaster extends BaseDisaster {

    // Tracks fissure creation ticks
    private int fissureTimer = 0;

    @Override
    public void start(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        fissureTimer = 0;

        // Send camera shake to clients
        broadcastShake(event, 1.5f);

        // Smoke at the start
        for (int i = 0; i < 30; i++) {
            BlockPos rp = randomOffsetPos(center, 20);
            BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
            world.spawnParticles(ParticleTypes.SMOKE, surface.getX(), surface.getY(), surface.getZ(),
                    5, 2, 0.5, 2, 0.02);
        }
    }

    @Override
    public void tick(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        int intensity = event.getIntensity();
        int ticks = event.getTicksRemaining();

        // Strong shake during first half
        if (ticks % 10 == 0 && ticks > event.getTotalTicks() / 2) {
            broadcastShake(event, 2.0f + intensity * 0.5f);
        }

        // Create fissures every 40 ticks
        fissureTimer++;
        if (fissureTimer >= 40) {
            fissureTimer = 0;
            int numFissures = 1 + intensity;
            for (int i = 0; i < numFissures; i++) {
                BlockPos fissureStart = randomOffsetPos(center, event.getRadius() / 2);
                createFissure(world, fissureStart, intensity);
            }
        }

        // Damage particles and knock players
        if (ticks % 20 == 0) {
            List<ServerPlayerEntity> players = getPlayersInRadius(world, center, event.getRadius());
            for (ServerPlayerEntity player : players) {
                player.damage(world.getDamageSources().flyIntoWall(), 1.0f);
                // Knock player around
                double kx = (random.nextDouble() - 0.5) * 0.5;
                double kz = (random.nextDouble() - 0.5) * 0.5;
                player.addVelocity(kx, 0.15, kz);
            }
        }

        // Ambient particles
        if (ticks % 5 == 0) {
            BlockPos rp = randomOffsetPos(center, event.getRadius());
            BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
            world.spawnParticles(ParticleTypes.FALLING_DUST,
                    surface.getX(), surface.getY(), surface.getZ(),
                    3, 1, 0.1, 1, 0.3);
        }
    }

    private void createFissure(ServerWorld world, BlockPos start, int intensity) {
        int length = 10 + random.nextInt(11);  // 10-20 blocks
        int depth  = 3 + random.nextInt(3);    // 3-5 blocks
        int dx = random.nextBoolean() ? 1 : 0;
        int dz = dx == 0 ? 1 : 0;

        boolean lava = random.nextInt(10) == 0; // 10% chance

        BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, start);

        for (int i = 0; i < length; i++) {
            for (int d = 0; d < depth; d++) {
                BlockPos crack = surface.add(dx * i, -d, dz * i);
                BlockState below = world.getBlockState(crack);
                if (!below.isAir()) {
                    if (d == depth - 1 && lava) {
                        world.setBlockState(crack, Blocks.LAVA.getDefaultState(), Block.NOTIFY_ALL);
                    } else {
                        world.setBlockState(crack, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                    }
                }
            }
            // Particles along crack
            world.spawnParticles(ParticleTypes.SMOKE,
                    surface.getX() + dx * i, surface.getY(), surface.getZ() + dz * i,
                    2, 0.3, 0.1, 0.3, 0.02);
        }
    }

    @Override
    public void end(DisasterEvent event) {
        // Cracks remain — no cleanup
        broadcastShake(event, 0f);
    }

    private void broadcastShake(DisasterEvent event, float strength) {
        // Shake is handled client-side via packet (ModPackets sends DISASTER_START with type=EARTHQUAKE)
        // Client-side reads shake strength from intensity
    }

    @Override
    public int getDurationTicks(int intensity) {
        return switch (intensity) {
            case 0 -> 20 * 20;  // 20 sec
            case 2 -> 30 * 20;  // 30 sec
            default -> 25 * 20; // 25 sec
        };
    }
}
