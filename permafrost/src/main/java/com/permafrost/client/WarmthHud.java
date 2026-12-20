package com.permafrost.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class WarmthHud {
    private WarmthHud() {}

    public static final IGuiOverlay OVERLAY = (gui, poseStack, partialTick, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.player.isCreative() || mc.player.isSpectator()) {
            return;
        }
        float w = ClientWarmth.warmth();
        int barWidth = 81;
        int x = width / 2 - 91;
        int y = height - 64;

        int color;
        if (w >= 70.0F) {
            color = 0xFFFFA726;
        } else if (w >= 40.0F) {
            color = 0xFF81D4FA;
        } else if (w >= 20.0F) {
            color = 0xFF42A5F5;
        } else {
            boolean blink = (System.currentTimeMillis() / 400L) % 2L == 0L;
            color = blink ? 0xFF1E88E5 : 0xFF90CAF9;
        }

        GuiComponent.fill(poseStack, x - 1, y - 1, x + barWidth + 1, y + 6, 0xAA000000);
        int filled = Math.round(barWidth * Math.max(0.0F, Math.min(100.0F, w)) / 100.0F);
        GuiComponent.fill(poseStack, x, y, x + filled, y + 5, color);

        float rate = ClientWarmth.rate();
        String rateText = Math.abs(rate) < 0.05F ? "0.0" : String.format("%+.1f", rate);
        mc.font.drawShadow(poseStack, Component.translatable("hud.permafrost.warmth", Math.round(w)), x, y - 10, color);
        mc.font.drawShadow(poseStack, Component.translatable("hud.permafrost.rate", rateText), x + 58, y - 10, 0xFFCCCCCC);
    };
}
