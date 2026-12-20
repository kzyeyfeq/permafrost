package com.permafrost.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ice pick: the only tool that lets you harvest ice blocks intact.
 * The actual "drop the ice block" logic lives in WarmthHandler#onBreak.
 */
public class IcePickItem extends PickaxeItem {
    public IcePickItem(Properties properties) {
        super(Tiers.IRON, 1, -2.8F, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.permafrost.ice_pick"));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
