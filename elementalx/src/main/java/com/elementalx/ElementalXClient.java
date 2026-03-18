package com.elementalx;

import com.elementalx.client.DisasterClientHandler;
import com.elementalx.item.ModItems;
import com.elementalx.network.ModPackets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ElementalXClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ModPackets.registerClientReceivers();
        DisasterClientHandler.init();
        ElementalX.LOGGER.info("[ElementalX] Client initialized.");
    }
}
