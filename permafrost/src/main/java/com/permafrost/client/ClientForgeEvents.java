package com.permafrost.client;

import com.permafrost.Permafrost;
import com.permafrost.PermafrostConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Vanilla weather made to matter: rain/snow and thunderstorms cut visibility when you are outside. */
@Mod.EventBusSubscriber(modid = Permafrost.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private ClientForgeEvents() {}

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!PermafrostConfig.STORM_FOG.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN
                || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        float partial = (float) event.getPartialTick();
        float rain = mc.level.getRainLevel(partial);
        if (rain <= 0.01F) {
            return;
        }
        float thunder = mc.level.getThunderLevel(partial);

        BlockPos head = mc.player.blockPosition().above();
        float shelter = mc.level.canSeeSky(head) ? 1.0F : 0.2F;

        float target = Mth.lerp(thunder, 56.0F, 20.0F);
        float far = Mth.lerp(rain * shelter, event.getFarPlaneDistance(), target);
        if (far >= event.getFarPlaneDistance()) {
            return;
        }
        event.setFarPlaneDistance(far);
        event.setNearPlaneDistance(far * 0.1F);
        event.setCanceled(true);
    }
}
