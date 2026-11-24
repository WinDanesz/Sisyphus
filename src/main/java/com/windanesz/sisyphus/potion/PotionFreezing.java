package com.windanesz.sisyphus.potion;

import com.windanesz.sisyphus.SisyphusBackport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The effect itself does nothing each tick: it fills the freeze meter of {@link com.windanesz.sisyphus.capability.FreezeCapability}.
 */
public class PotionFreezing extends Potion {

    private static final ResourceLocation ICON = new ResourceLocation(SisyphusBackport.MODID, "textures/mob_effect/freezing.png");

    public PotionFreezing() {
        super(true, 10415854);
        this.setRegistryName(SisyphusBackport.MODID, "freezing");
        this.setPotionName("effect." + SisyphusBackport.MODID + ":freezing");
    }

    // 1.12 only knows the icons of its own sprite sheet, so the icon is drawn separately below
    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        mc.getTextureManager().bindTexture(ICON);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Gui.drawModalRectWithCustomSizedTexture(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(int x, int y, PotionEffect effect, Minecraft mc, float alpha) {
        mc.getTextureManager().bindTexture(ICON);
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        Gui.drawModalRectWithCustomSizedTexture(x + 3, y + 3, 0, 0, 18, 18, 18, 18);
    }
}
