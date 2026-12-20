package com.permafrost.net;

import com.permafrost.Permafrost;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Permafrost.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private ModNetwork() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, WarmthPacket.class,
                WarmthPacket::encode, WarmthPacket::decode, WarmthPacket::handle);
    }

    public static void sendWarmth(ServerPlayer player, float warmth) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new WarmthPacket(warmth));
    }
}
