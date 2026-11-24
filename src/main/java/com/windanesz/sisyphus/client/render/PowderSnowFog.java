package com.windanesz.sisyphus.client.render;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.block.BlockPowderSnow;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Inside powder snow you see only a pale fog two blocks deep, as in 1.17.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = SisyphusBackport.MODID)
public final class PowderSnowFog {

    private PowderSnowFog() {
    } // no instances

    @SubscribeEvent
    public static void onFogColors(EntityViewRenderEvent.FogColors event) {
        if (event.getState().getBlock() instanceof BlockPowderSnow) {
            event.setRed(159 / 255.0F);
            event.setGreen(186 / 255.0F);
            event.setBlue(204 / 255.0F);
        }
    }

    @SubscribeEvent
    public static void onFog(EntityViewRenderEvent.RenderFogEvent event) {
        if (!(event.getState().getBlock() instanceof BlockPowderSnow)) {
            return;
        }
        boolean spectator = event.getEntity() instanceof EntityPlayer && ((EntityPlayer) event.getEntity()).isSpectator();
        GlStateManager.setFog(GlStateManager.FogMode.LINEAR);
        GlStateManager.setFogStart(spectator ? -8.0F : 0.0F);
        GlStateManager.setFogEnd(spectator ? event.getFarPlaneDistance() * 0.5F : 2.0F);
    }
}
