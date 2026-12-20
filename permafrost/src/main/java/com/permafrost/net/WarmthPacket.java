package com.permafrost.net;

import com.permafrost.client.ClientWarmth;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class WarmthPacket {
    private final float warmth;

    public WarmthPacket(float warmth) {
        this.warmth = warmth;
    }

    public static void encode(WarmthPacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.warmth);
    }

    public static WarmthPacket decode(FriendlyByteBuf buf) {
        return new WarmthPacket(buf.readFloat());
    }

    public static void handle(WarmthPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientWarmth.set(msg.warmth)));
        ctx.get().setPacketHandled(true);
    }
}
