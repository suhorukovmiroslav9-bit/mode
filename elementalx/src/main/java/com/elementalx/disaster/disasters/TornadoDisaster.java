package com.elementalx.disaster.disasters;

import com.elementalx.disaster.DisasterEvent;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

import java.util.List;

/**
 * Tornado — funnel shape, sucks in entities, hurls them when it passes.
 */
public class TornadoDisaster extends BaseDisaster {

    // Tornado moves across the terrain
    private double tornadoX;
    private double tornadoZ;
    private double dirX;
    private double dirZ;

    @Override
    public void start(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        tornadoX = center.getX();
        tornadoZ = center.getZ();

        // Random movement direction
        double angle = random.nextDouble() * Math.PI * 2;
        dirX = Math.cos(angle) * 0.4;
        dirZ = Math.sin(angle) * 0.4;
    }

    @Override
    public void tick(DisasterEvent event) {
        ServerWorld world = event.getWorld();

        // Move tornado
        tornadoX += dirX;
        tornadoZ += dirZ;

        // Occasionally change direction slightly
        if (random.nextInt(20) == 0) {
            double turn = (random.nextDouble() - 0.5) * 0.3;
            double newDirX = dirX * Math.cos(turn) - dirZ * Math.sin(turn);
            double newDirZ = dirX * Math.sin(turn) + dirZ * Math.cos(turn);
            dirX = newDirX;
            dirZ = newDirZ;
        }

        int groundY = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING,
                new BlockPos((int)tornadoX, 64, (int)tornadoZ)).getY();

        // Spawn funnel particles (spiral shape, 40-50 blocks high)
        spawnFunnelParticles(world, groundY);

        // Suck in nearby entities
        Box suckBox = new Box(tornadoX - 15, groundY - 5, tornadoZ - 15,
                              tornadoX + 15, groundY + 50, tornadoZ + 15);

        List<LivingEntity> entities = world.getEntitiesByClass(LivingEntity.class, suckBox, e -> true);
        for (LivingEntity entity : entities) {
            double dist = Math.sqrt(
                    Math.pow(entity.getX() - tornadoX, 2) +
                    Math.pow(entity.getZ() - tornadoZ, 2));

            if (dist < 8) {
                // Inside funnel — pull upward and spin
                double vx = (tornadoX - entity.getX()) * 0.08;
                double vy = 0.3;
                double vz = (tornadoZ - entity.getZ()) * 0.08;
                // Add rotation
                double spin = 0.4;
                entity.setVelocity(vx + spin * (entity.getZ() - tornadoZ) * 0.05,
                                   vy,
                                   vz - spin * (entity.getX() - tornadoX) * 0.05);
                entity.velocityModified = true;

                if (entity instanceof ServerPlayerEntity player) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 40, 0));
                }
            } else if (dist < 15) {
                // Approaching — pull toward funnel
                double vx = (tornadoX - entity.getX()) * 0.04;
                double vz2 = (tornadoZ - entity.getZ()) * 0.04;
                entity.addVelocity(vx, 0.05, vz2);
                entity.velocityModified = true;
            }
        }

        // Uproot loose blocks (sand, gravel)
        if (event.getTicksRemaining() % 10 == 0) {
            BlockPos tornadoPos = new BlockPos((int)tornadoX, groundY, (int)tornadoZ);
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    BlockPos bp = tornadoPos.add(dx, 0, dz);
                    BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, bp);
                    var block = world.getBlockState(surface);
                    if (block.isOf(Blocks.SAND) || block.isOf(Blocks.GRAVEL) ||
                        block.isOf(Blocks.OAK_LEAVES) || block.isOf(Blocks.BIRCH_LEAVES)) {
                        world.breakBlock(surface, false);
                    }
                }
            }
        }
    }

    private void spawnFunnelParticles(ServerWorld world, int groundY) {
        for (int h = 0; h < 50; h += 2) {
            // Spiral radius shrinks as h increases (wider at bottom, narrow at top)
            double radius = Math.max(1, 8.0 - (h * 0.14));
            int numPoints = 4;
            for (int p = 0; p < numPoints; p++) {
                double angle = (System.currentTimeMillis() * 0.005 + h * 0.3 + p * (Math.PI * 2 / numPoints));
                double px = tornadoX + Math.cos(angle) * radius;
                double pz = tornadoZ + Math.sin(angle) * radius;
                world.spawnParticles(ParticleTypes.CLOUD,
                        px, groundY + h, pz, 1, 0.1, 0.05, 0.1, 0.02);
            }
        }
    }

    @Override
    public void end(DisasterEvent event) {
        // Nothing special on end
    }

    @Override
    public int getDurationTicks(int intensity) {
        return switch (intensity) {
            case 0 -> 60 * 20;  // 1 min
            case 2 -> 2 * 60 * 20;
            default -> 90 * 20;
        };
    }
}
