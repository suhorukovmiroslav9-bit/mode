package com.elementalx.block;

import com.elementalx.ElementalX;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.Block;
import net.minecraft.block.Material;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public class ModBlocks {

    // Meteor Ore — drops rare resources
    public static final Block METEOR_ORE = new MeteorOreBlock(
            FabricBlockSettings.of(Material.STONE)
                    .strength(4.0f, 8.0f)
                    .requiresTool()
                    .sounds(BlockSoundGroup.STONE)
    );

    // Ash — left by volcanos, slows movement
    public static final Block ASH = new AshBlock(
            FabricBlockSettings.of(Material.AGGREGATE)
                    .strength(0.3f)
                    .sounds(BlockSoundGroup.SAND)
                    .noCollision()
    );

    // Permafrost — left by blizzards
    public static final Block PERMAFROST = new Block(
            FabricBlockSettings.of(Material.SOIL)
                    .strength(1.5f)
                    .sounds(BlockSoundGroup.GRAVEL)
    );

    // Scorched Earth — left after forest fires
    public static final Block SCORCHED_EARTH = new Block(
            FabricBlockSettings.of(Material.SOIL)
                    .strength(0.5f)
                    .sounds(BlockSoundGroup.GRAVEL)
    );

    public static void register() {
        registerBlock("meteor_ore",     METEOR_ORE);
        registerBlock("ash",            ASH);
        registerBlock("permafrost",     PERMAFROST);
        registerBlock("scorched_earth", SCORCHED_EARTH);
    }

    private static void registerBlock(String name, Block block) {
        Identifier id = new Identifier(ElementalX.MOD_ID, name);
        Registry.register(Registries.BLOCK, id, block);
        Registry.register(Registries.ITEM, id,
                new BlockItem(block, new FabricItemSettings()));
    }
}
