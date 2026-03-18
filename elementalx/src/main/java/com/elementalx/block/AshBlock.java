package com.elementalx.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class AshBlock extends Block {

    public AshBlock(Settings settings) {
        super(settings);
    }

    @Override
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        if (entity instanceof PlayerEntity player && !world.isClient) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 1, true, false));
        }
        super.onEntityWalk(world, pos, entity);
    }
}
