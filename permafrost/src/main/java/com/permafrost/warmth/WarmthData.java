package com.permafrost.warmth;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Stores the player's warmth (0..100) in the entity's persistent data. */
public final class WarmthData {
    public static final String KEY = "permafrost";
    public static final float MAX = 100.0F;

    private WarmthData() {}

    public static CompoundTag tag(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(KEY, Tag.TAG_COMPOUND)) {
            root.put(KEY, new CompoundTag());
        }
        return root.getCompound(KEY);
    }

    public static float get(Player player) {
        CompoundTag t = tag(player);
        return t.contains("warmth") ? t.getFloat("warmth") : MAX;
    }

    public static void set(Player player, float value) {
        tag(player).putFloat("warmth", Mth.clamp(value, 0.0F, MAX));
    }

    public static void add(Player player, float delta) {
        set(player, get(player) + delta);
    }
}
