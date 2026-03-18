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
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Forest Fire — lightning strikes trees, fire spreads, smoke damages players.
 */
public class ForestFireDisaster extends BaseDisaster {

    private int lightningCount = 0;
    private static final int MAX_LIGHTNING = 15;

    @Override
    public void start(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        lightningCount = 0;

        // Strike 3-5 trees immediately
        int strikes = 3 + random.nextInt(3);
        for (int i = 0; i < strikes; i++) {
            strikeLightning(world, center, event.getRadius());
        }
    }

    @Override
    public void tick(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        int intensity = event.getIntensity();

        // Lightning strikes every 30-60 ticks
        if (lightningCount < MAX_LIGHTNING && event.getTicksRemaining() % (30 - intensity * 8) == 0) {
            strikeLightning(world, center, event.getRadius());
            lightningCount++;
        }

        // Smoke particles rising high
        if (event.getTicksRemaining() % 10 == 0) {
            for (int i = 0; i < 5; i++) {
                BlockPos rp = randomOffsetPos(center, event.getRadius() / 2);
                BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
                // Smoke goes 50 blocks high
                for (int h = 0; h < 50; h += 5) {
                    world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            surface.getX() + 0.5, surface.getY() + h, surface.getZ() + 0.5,
                            1, 0.5, 0.5, 0.5, 0.05);
                }
            }
        }

        // Damage players in smoke (near fire) without helmet
        if (event.getTicksRemaining() % 40 == 0) {
            List<ServerPlayerEntity> players = getPlayersInRadius(world, center, event.getRadius());
            for (ServerPlayerEntity player : players) {
                // Check if player is near burning blocks
                if (isNearFire(world, player.getBlockPos())) {
                    boolean hasHelm = !player.getInventory().getArmorStack(3).isEmpty();
                    if (!hasHelm) {
                        player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 60, 0));
                        player.damage(world.getDamageSources().magic(), 1.0f);
                    }
                }
            }
        }

        // Spread fire faster — set additional fire blocks
        if (event.getTicksRemaining() % 15 == 0) {
            spreadFire(world, center, event.getRadius(), intensity);
        }
    }

    private void strikeLightning(ServerWorld world, BlockPos center, int radius) {
        BlockPos target = randomOffsetPos(center, radius);
        BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, target);
        LightningEntity lightning = EntityType.LIGHTNING_BOLT.create(world);
        if (lightning != null) {
            lightning.refreshPositionAfterTeleport(Vec3d.ofBottomCenter(surface));
            world.spawnEntity(lightning);
        }
    }

    private void spreadFire(ServerWorld world, BlockPos center, int radius, int intensity) {
        int checks = 3 + intensity * 3;
        for (int i = 0; i < checks; i++) {
            BlockPos rp = randomOffsetPos(center, radius);
            BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, rp);
            BlockPos above = surface;
            if (world.getBlockState(surface.up()).isAir() &&
                    world.getBlockState(surface).isSolidBlock(world, surface)) {
                world.setBlockState(above.up(), Blocks.FIRE.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
    }

    private boolean isNearFire(ServerWorld world, BlockPos pos) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    BlockPos check = pos.add(dx, dy, dz);
                    if (world.getBlockState(check).isOf(Blocks.FIRE)) return true;
                }
            }
        }
        return false;
    }

    @Override
    public void end(DisasterEvent event) {
        // Fire gradually dies — no forced cleanup, leave scorched earth
    }

    @Override
    public int getDurationTicks(int intensity) {
        return switch (intensity) {
            case 0 -> 2 * 60 * 20;  // 2 min
            case 2 -> 3 * 60 * 20;  // 3 min
            default -> 150 * 20;    // 2.5 min
        };
    }
}
