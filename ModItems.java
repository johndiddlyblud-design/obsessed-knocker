package com.knocker;

import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModItems {
    public static final Item KNOCKER_BOOK = reg("knocker_book", new Item(new FabricItemSettings().maxCount(1)));
    public static final Item PET_ROCK = reg("pet_rock", new PetRockItem(new FabricItemSettings().maxCount(1)));
    public static final Item WHISPER = reg("whisper", new WhisperItem(new FabricItemSettings().maxCount(1)));
    public static final Item SPAWN_EGG = reg("knocker_spawn_egg", new SpawnEggItem(ModEntities.KNOCKER, 0x000000, 0xFFFFFF, new FabricItemSettings()));

    private static Item reg(String n, Item i) {
        return Registry.register(Registries.ITEM, new Identifier(KnockerMod.ID, n), i);
    }

    public static void init() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> {
            e.add(KNOCKER_BOOK);
            e.add(PET_ROCK);
            e.add(WHISPER);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(e -> e.add(SPAWN_EGG));
    }
}
