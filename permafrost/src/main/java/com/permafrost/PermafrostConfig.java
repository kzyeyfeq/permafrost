package com.permafrost;

import net.minecraftforge.common.ForgeConfigSpec;

public final class PermafrostConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue BASE_DRAIN;
    public static final ForgeConfigSpec.DoubleValue HEARTH_HEAT;
    public static final ForgeConfigSpec.DoubleValue FUEL_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue DAYS_ESCALATION;
    public static final ForgeConfigSpec.BooleanValue STARTER_KIT;
    public static final ForgeConfigSpec.BooleanValue STORM_FOG;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("cold");
        BASE_DRAIN = b.comment("Warmth lost per second in calm daytime weather in the open (0-100 scale).")
                .defineInRange("baseDrainPerSecond", 0.28D, 0.0D, 10.0D);
        DAYS_ESCALATION = b.comment("Cold gets harsher with every survived day (+2% per day, up to x2).")
                .define("daysEscalation", true);
        STORM_FOG = b.comment("Rain/snow/thunder reduces visibility (client side).")
                .define("stormFog", true);
        b.pop();
        b.push("hearth");
        HEARTH_HEAT = b.comment("Warmth gained per second right next to a level 0 hearth.")
                .defineInRange("hearthHeatPerSecond", 0.9D, 0.0D, 20.0D);
        FUEL_MULTIPLIER = b.comment("Multiplier applied to vanilla furnace burn time when fuelling a hearth.")
                .defineInRange("fuelMultiplier", 1.5D, 0.1D, 20.0D);
        b.pop();
        b.push("start");
        STARTER_KIT = b.comment("Give a small survival kit when a player joins for the first time.")
                .define("starterKit", true);
        b.pop();
        SPEC = b.build();
    }

    private PermafrostConfig() {}
}
