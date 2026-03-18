package com.elementalx;

import com.elementalx.block.ModBlocks;
import com.elementalx.command.DisasterCommand;
import com.elementalx.disaster.DisasterManager;
import com.elementalx.item.ModItems;
import com.elementalx.network.ModPackets;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ElementalX implements ModInitializer {

    public static final String MOD_ID = "elementalx";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModBlocks.register();
        ModItems.register();
        ModPackets.register();
        DisasterCommand.register();
        ServerTickEvents.END_SERVER_TICK.register(DisasterManager.INSTANCE::onServerTick);
        LOGGER.info("[ElementalX] Mod initialized — prepare for chaos!");
    }
}
