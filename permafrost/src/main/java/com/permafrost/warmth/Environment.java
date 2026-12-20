package com.permafrost.warmth;

import com.permafrost.PermafrostConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Server-side helpers that evaluate how cold it is around a player. */
public final class Environment {
    private Environment() {}

    /** Steps from start along (dx,dy,dz) and reports whether a motion-blocking block is hit within max blocks. */
    public static boolean rayBlocked(Level level, BlockPos start, int dx, int dy, int dz, int max) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 1; i <= max; i++) {
            m.set(start.getX() + dx * i, start.getY() + dy * i, start.getZ() + dz * i);
            BlockState s = level.getBlockState(m);
            if (s.getMaterial().blocksMotion()) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasRoof(Level level, BlockPos pos) {
        return rayBlocked(level, pos, 0, 1, 0, 7);
    }

    /**
     * 0 = standing in the open. Roof only = 0.35. Roof and walls on every side (igloo) = 1.0.
     */
    public static float enclosure(Level level, BlockPos feet) {
        BlockPos head = feet.above();
        if (!hasRoof(level, head)) {
            return 0.0F;
        }
        int blocked = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                if (rayBlocked(level, head, dx, 0, dz, 4)) {
                    blocked++;
                }
            }
        }
        return 0.35F + 0.65F * (blocked / 8.0F);
    }

    /** Warmth lost per second for this player right now. */
    public static float computeDrain(ServerPlayer sp, float enclosure) {
        Level level = sp.level;
        BlockPos pos = sp.blockPosition();
        double d = PermafrostConfig.BASE_DRAIN.get();

        float temp = level.getBiome(pos).value().getBaseTemperature();
        d *= temp <= 0.15F ? 1.0D : temp <= 0.5F ? 0.85D : temp <= 1.0F ? 0.7D : 0.55D;

        long t = level.getDayTime() % 24000L;
        if (t >= 13000L && t < 23000L) {
            d *= 1.35D;
        }

        boolean exposed = enclosure <= 0.0F;
        if (exposed) {
            if (level.isThundering()) {
                d *= 2.2D;
            } else if (level.isRaining()) {
                d *= 1.5D;
            }
            if (pos.getY() > 100) {
                d *= 1.25D;
            }
        }

        d *= armorFactor(sp);
        d *= 1.0D - 0.65D * enclosure;

        if (PermafrostConfig.DAYS_ESCALATION.get()) {
            long days = level.getDayTime() / 24000L;
            d *= 1.0D + Math.min(1.0D, days * 0.02D);
        }

        if (sp.isInWaterOrBubble()) {
            d += 2.5D;
        } else if (level.getBlockState(pos).is(Blocks.POWDER_SNOW)) {
            d += 1.0D;
        }

        if (isWarmItem(sp.getMainHandItem()) || isWarmItem(sp.getOffhandItem())) {
            d -= 0.12D;
        }
        return (float) Math.max(0.0D, d);
    }

    private static boolean isWarmItem(ItemStack stack) {
        return stack.is(Items.TORCH) || stack.is(Items.SOUL_TORCH)
                || stack.is(Items.LANTERN) || stack.is(Items.SOUL_LANTERN);
    }

    /** Leather insulates, cold metal armor drains warmth faster. */
    private static float armorFactor(ServerPlayer sp) {
        float f = 1.0F;
        for (ItemStack s : sp.getArmorSlots()) {
            if (s.getItem() instanceof ArmorItem armor) {
                ArmorMaterial m = armor.getMaterial();
                if (m == ArmorMaterials.LEATHER) {
                    f -= 0.10F;
                } else if (m == ArmorMaterials.IRON || m == ArmorMaterials.CHAIN
                        || m == ArmorMaterials.GOLD || m == ArmorMaterials.DIAMOND) {
                    f += 0.04F;
                }
            }
        }
        return Math.max(0.5F, f);
    }
}
