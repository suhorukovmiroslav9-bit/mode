package com.elementalx.item;

import com.elementalx.ElementalX;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModItems {

    // Meteor Iron — new ingot from meteor ore
    public static final Item METEOR_IRON = new Item(new FabricItemSettings().maxCount(64));

    // Tome of Elements — GUI controller
    public static final Item TOME_OF_ELEMENTS = new TomeOfElementsItem(
            new FabricItemSettings().maxCount(1)
    );

    // Staff of Cataclysm — wheel selector
    public static final Item STAFF_OF_CATACLYSM = new StaffOfCataclysmItem(
            new FabricItemSettings().maxCount(1)
    );

    public static void register() {
        reg("meteor_iron",       METEOR_IRON);
        reg("tome_of_elements",  TOME_OF_ELEMENTS);
        reg("staff_of_cataclysm", STAFF_OF_CATACLYSM);
    }

    private static void reg(String name, Item item) {
        Registry.register(Registries.ITEM, new Identifier(ElementalX.MOD_ID, name), item);
    }
}
