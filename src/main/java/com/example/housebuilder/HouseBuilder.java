package com.example.housebuilder;

import java.util.function.Function;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public class HouseBuilder implements ModInitializer {
    public static final String MOD_ID = "housebuilder";

    @Override
    public void onInitialize() {
        Item wand = register("wand", WandItem::new);
        Item blueprint = register("blueprint", BlueprintItem::new);

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
            output.accept(wand);
            output.accept(blueprint);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> BuildQueue.tick(server));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            BuildQueue.clear();
            Preview.clear();
            WandItem.clear();
        });
    }

    private static Item register(String name, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key).stacksTo(1)));
    }
}
