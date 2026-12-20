package com.permafrost.block;

import com.permafrost.Permafrost;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, Permafrost.MODID);

    public static final RegistryObject<Block> HEARTH = BLOCKS.register("hearth",
            () -> new HearthBlock(BlockBehaviour.Properties.of(Material.STONE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .lightLevel(HearthBlock::lightLevel)));

    private ModBlocks() {}
}
