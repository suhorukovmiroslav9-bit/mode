package com.elementalx.block;

import com.elementalx.item.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MeteorOreBlock extends Block {

    private final Random random = new Random();

    public MeteorOreBlock(Settings settings) {
        super(settings);
    }

    @Override
    public List<ItemStack> getDroppedStacks(BlockState state, LootContextParameterSet.Builder builder) {
        List<ItemStack> drops = new ArrayList<>();
        int roll = random.nextInt(10);
        if (roll < 4) {
            drops.add(new ItemStack(net.minecraft.item.Items.GOLD_INGOT, 1 + random.nextInt(3)));
        } else if (roll < 7) {
            drops.add(new ItemStack(net.minecraft.item.Items.DIAMOND, 1));
        } else {
            drops.add(new ItemStack(ModItems.METEOR_IRON, 1 + random.nextInt(2)));
        }
        return drops;
    }
}
