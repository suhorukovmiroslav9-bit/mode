package com.elementalx.item;

import com.elementalx.network.ModPackets;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class StaffOfCataclysmItem extends Item {

    public StaffOfCataclysmItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient) {
            if (user.isSneaking()) {
                openSettingsScreen();
            } else {
                openWheelScreen();
            }
        }
        return TypedActionResult.success(user.getStackInHand(hand));
    }

    @Environment(EnvType.CLIENT)
    private void openWheelScreen() {
        MinecraftClient.getInstance().setScreen(
                new com.elementalx.client.screen.DisasterWheelScreen()
        );
    }

    @Environment(EnvType.CLIENT)
    private void openSettingsScreen() {
        MinecraftClient.getInstance().setScreen(
                new com.elementalx.client.screen.TomeScreen()
        );
    }
}
