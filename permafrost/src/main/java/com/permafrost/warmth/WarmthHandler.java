package com.permafrost.warmth;

import com.permafrost.Permafrost;
import com.permafrost.PermafrostConfig;
import com.permafrost.item.IcePickItem;
import com.permafrost.item.ModItems;
import com.permafrost.net.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.Map;

@Mod.EventBusSubscriber(modid = Permafrost.MODID)
public final class WarmthHandler {
    private WarmthHandler() {}

    private static final Map<Item, Float> WARM_FOODS = Map.ofEntries(
            Map.entry(Items.COOKED_BEEF, 8.0F),
            Map.entry(Items.COOKED_PORKCHOP, 8.0F),
            Map.entry(Items.COOKED_MUTTON, 8.0F),
            Map.entry(Items.COOKED_CHICKEN, 7.0F),
            Map.entry(Items.COOKED_RABBIT, 7.0F),
            Map.entry(Items.COOKED_COD, 6.0F),
            Map.entry(Items.COOKED_SALMON, 6.0F),
            Map.entry(Items.BAKED_POTATO, 6.0F),
            Map.entry(Items.MUSHROOM_STEW, 14.0F),
            Map.entry(Items.RABBIT_STEW, 16.0F),
            Map.entry(Items.BEETROOT_SOUP, 12.0F));

    // ------------------------------------------------------------------ ticking

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.side != LogicalSide.SERVER) {
            return;
        }
        if (!(e.player instanceof ServerPlayer sp) || sp.isCreative() || sp.isSpectator() || !sp.isAlive()) {
            return;
        }

        float w = WarmthData.get(sp);

        // frost overlay and slight shaking use vanilla powder-snow visuals; never reach "fully frozen"
        if (w < 35.0F) {
            sp.setTicksFrozen((int) ((1.0F - w / 35.0F) * 138.0F));
        }

        if (sp.tickCount % 20 != 0) {
            return;
        }

        float enclosure = Environment.enclosure(sp.level, sp.blockPosition());
        float drain = Environment.computeDrain(sp, enclosure);
        w = Math.max(0.0F, w - drain);
        WarmthData.set(sp, w);

        applyEffects(sp, w);
        notifyStage(sp, w);
        ModNetwork.sendWarmth(sp, WarmthData.get(sp));
    }

    private static void applyEffects(ServerPlayer sp, float w) {
        if (w < 40.0F) {
            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, w < 15.0F ? 1 : 0, true, false, false));
        }
        if (w < 20.0F) {
            sp.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 0, true, false, false));
        }
        if (w < 8.0F) {
            sp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, true, false, false));
            sp.causeFoodExhaustion(0.15F);
        }
        if (w <= 0.01F && sp.tickCount % 40 == 0) {
            sp.hurt(DamageSource.FREEZE, 1.0F);
        }
    }

    private static void notifyStage(ServerPlayer sp, float w) {
        int stage = w >= 70.0F ? 0 : w >= 40.0F ? 1 : w >= 20.0F ? 2 : w >= 5.0F ? 3 : 4;
        CompoundTag t = WarmthData.tag(sp);
        int prev = t.getInt("stage");
        if (stage > prev) {
            sp.displayClientMessage(Component.translatable("msg.permafrost.stage." + stage), true);
        }
        t.putInt("stage", stage);
    }

    // ------------------------------------------------------------------ player lifecycle

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) {
            return;
        }
        CompoundTag t = WarmthData.tag(sp);
        if (!t.getBoolean("kit_given")) {
            t.putBoolean("kit_given", true);
            if (PermafrostConfig.STARTER_KIT.get()) {
                ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(ModItems.HEARTH.get()));
                ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(Items.FLINT_AND_STEEL));
                ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(Items.BUCKET));
                ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(Items.SPRUCE_LOG, 6));
                ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(Items.COOKED_BEEF, 4));
            }
            sp.sendSystemMessage(Component.translatable("msg.permafrost.welcome"));
        }
        ModNetwork.sendWarmth(sp, WarmthData.get(sp));
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        CompoundTag old = e.getOriginal().getPersistentData().getCompound(WarmthData.KEY).copy();
        old.putFloat("warmth", WarmthData.MAX);
        old.putInt("stage", 0);
        e.getEntity().getPersistentData().put(WarmthData.KEY, old);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            ModNetwork.sendWarmth(sp, WarmthData.get(sp));
        }
    }

    // ------------------------------------------------------------------ digging

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer sp) || sp.isCreative()) {
            return;
        }
        BlockState state = e.getState();
        Block block = state.getBlock();
        ItemStack held = sp.getMainHandItem();

        float cost = coldCost(block);
        if (cost > 0.0F) {
            WarmthData.add(sp, -cost * (held.isEmpty() ? 1.0F : 0.35F));
        }

        // Ice pick harvests ice blocks intact instead of melting them into water.
        if (isIce(block) && held.getItem() instanceof IcePickItem
                && e.getLevel() instanceof ServerLevel level) {
            BlockPos pos = e.getPos();
            Block.popResource(level, pos, new ItemStack(block.asItem()));
            held.hurtAndBreak(1, sp, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
            level.destroyBlock(pos, false, sp);
            sp.causeFoodExhaustion(0.02F);
            e.setCanceled(true);
        }
    }

    private static boolean isIce(Block b) {
        return b == Blocks.ICE || b == Blocks.PACKED_ICE || b == Blocks.BLUE_ICE;
    }

    private static float coldCost(Block b) {
        if (b == Blocks.SNOW) return 0.8F;
        if (b == Blocks.POWDER_SNOW) return 1.5F;
        if (b == Blocks.SNOW_BLOCK) return 2.5F;
        if (b == Blocks.ICE) return 3.0F;
        if (b == Blocks.PACKED_ICE) return 4.0F;
        if (b == Blocks.BLUE_ICE) return 5.0F;
        return 0.0F;
    }

    // ------------------------------------------------------------------ hot food

    @SubscribeEvent
    public static void onUseFinish(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) {
            return;
        }
        Float gain = WARM_FOODS.get(e.getItem().getItem());
        if (gain != null) {
            WarmthData.add(sp, gain);
        }
    }

}
