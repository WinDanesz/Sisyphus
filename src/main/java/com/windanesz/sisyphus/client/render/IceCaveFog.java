package com.windanesz.sisyphus.client.render;

import com.windanesz.sisyphus.SisyphusBackport;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Fades the fog to the dark blue of the ice caves (#14559b), keeping how bright the fog of the game is down there.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = SisyphusBackport.MODID)
public final class IceCaveFog {

    private static final float RED = 0x14 / 255.0F;
    private static final float GREEN = 0x55 / 255.0F;
    private static final float BLUE = 0x9B / 255.0F;
    private static final int FADE_TICKS = 40;

    private static boolean inside;
    private static int fade;
    private static int previousFade;

    private IceCaveFog() {
    } // no instances

    public static void setInside(boolean value) {
        inside = value;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (Minecraft.getMinecraft().world == null) {
            inside = false;
            fade = 0;
        }
        previousFade = fade;
        fade = Math.max(0, Math.min(FADE_TICKS, fade + (inside ? 1 : -1)));
    }

    @SubscribeEvent
    public static void onFogColors(EntityViewRenderEvent.FogColors event) {
        float t = (previousFade + (fade - previousFade) * (float) event.getRenderPartialTicks()) / FADE_TICKS;
        if (t <= 0.0F) {
            return;
        }
        float brightness = Math.max(event.getRed(), Math.max(event.getGreen(), event.getBlue())) / BLUE;
        event.setRed(event.getRed() * (1.0F - t) + RED * brightness * t);
        event.setGreen(event.getGreen() * (1.0F - t) + GREEN * brightness * t);
        event.setBlue(event.getBlue() * (1.0F - t) + BLUE * brightness * t);
    }
}
