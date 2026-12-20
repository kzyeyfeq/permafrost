package com.permafrost.block;

import com.permafrost.Permafrost;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Permafrost.MODID);

    public static final RegistryObject<BlockEntityType<HearthBlockEntity>> HEARTH = BLOCK_ENTITIES.register("hearth",
            () -> BlockEntityType.Builder.of(HearthBlockEntity::new, ModBlocks.HEARTH.get()).build(null));

    private ModBlockEntities() {}
}
