package com.windanesz.sisyphus.client.render;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.registry.ModBiomes;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = SisyphusBackport.MODID)
public final class IceCaveFog {

    // #14559b, at the brightness the fog of the game already has down there
    private static final float RED = 0x14 / 255.0F;
    private static final float GREEN = 0x55 / 255.0F;
    private static final float BLUE = 0x9B / 255.0F;
    private static final int FADE_TICKS = 40;

    private static int fade;
    private static int previousFade;

    private IceCaveFog() {
    } // no instances

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        Entity camera = mc.getRenderViewEntity();
        if (mc.world == null || camera == null) {
            fade = 0;
            previousFade = 0;
            return;
        }
        boolean inside = Settings.worldGeneration.iceCaves.fog
                && mc.world.getBiome(new BlockPos(camera.posX, camera.posY + camera.getEyeHeight(), camera.posZ)) == ModBiomes.ice_caves;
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
