package com.permafrost.item;

import com.permafrost.Permafrost;
import com.permafrost.block.ModBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Permafrost.MODID);

    public static final RegistryObject<Item> HEARTH = ITEMS.register("hearth",
            () -> new BlockItem(ModBlocks.HEARTH.get(), new Item.Properties().tab(Permafrost.TAB)));

    public static final RegistryObject<Item> ICE_PICK = ITEMS.register("ice_pick",
            () -> new IcePickItem(new Item.Properties().tab(Permafrost.TAB)));

    public static final RegistryObject<Item> HOT_BREW = ITEMS.register("hot_brew",
            () -> new HotBrewItem(new Item.Properties().tab(Permafrost.TAB).stacksTo(16)));

    private ModItems() {}
}
