package com.permafrost.block;

import net.minecraft.util.StringRepresentable;

public enum BucketContent implements StringRepresentable {
    NONE("none"),
    EMPTY("empty"),
    ICE("ice"),
    WATER("water"),
    HOT("hot");

    private final String name;

    BucketContent(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
