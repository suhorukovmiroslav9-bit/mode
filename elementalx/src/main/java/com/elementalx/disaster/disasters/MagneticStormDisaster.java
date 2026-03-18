package com.elementalx.disaster.disasters;

import com.elementalx.disaster.DisasterEvent;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.List;

public class MagneticStormDisaster extends BaseDisaster {

    @Override
    public void start(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        int creepers = 3 + event.getIntensity() * 2;
        for (int i = 0; i < creepers; i++) {
            BlockPos rp = randomOffsetPos(center, event.getRadius());
            BlockPos surface = world.getTopPosition(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, rp);
            CreeperEntity creeper = EntityType.CREEPER.create(world);
            if (creeper != null) {
                creeper.setPos(surface.getX(), surface.getY(), surface.getZ());
                creeper.setCharged(true);
                world.spawnEntity(creeper);
            }
        }
    }

    @Override
    public void tick(DisasterEvent event) {
        ServerWorld world = event.getWorld();
        BlockPos center = event.getCenter();
        if (event.getTicksRemaining() % 10 == 0) {
            List<ServerPlayerEntity> players = getPlayersInRadius(world, center, event.getRadius());
            for (ServerPlayerEntity player : players) {
                world.spawnParticles(ParticleTypes.ELECTRIC_SPARK,
                        player.getX(), player.getY() + 1, player.getZ(), 10, 1, 1, 1, 0.3);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 40, 0));
            }
        }
        if (event.getTicksRemaining() % 60 == 0) {
            for (int i = 0; i < 10; i++) {
                BlockPos rp = randomOffsetPos(center, event.getRadius());
                if (world.getBlockState(rp).isOf(Blocks.REDSTONE_TORCH)) {
                    world.setBlockState(rp, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                }
            }
        }
    }

    @Override
    public void end(DisasterEvent event) {}

    @Override
    public int getDurationTicks(int intensity) {
        return switch (intensity) { case 0 -> 60*20; case 2 -> 2*60*20; default -> 90*20; };
    }
}
