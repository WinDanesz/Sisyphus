package com.windanesz.sisyphus.client.render;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.capability.FreezeCapability;
import com.windanesz.sisyphus.client.particle.ParticleFreezing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.Random;

/**
 * What the freeze meter looks like: the frosted screen edges, frozen hearts, mobs shaking while fully frozen and the snowflakes of the
 * Freezing effect.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = SisyphusBackport.MODID)
public final class FreezeEffects {

    private static final ResourceLocation OUTLINE = new ResourceLocation(SisyphusBackport.MODID, "textures/misc/powder_snow_outline.png");
    private static final ResourceLocation[] HEARTS = {heart("frozen_full"), heart("frozen_half"), heart("frozen_hardcore_full"),
            heart("frozen_hardcore_half")};

    private static int healthTop;
    private static float shake;

    private FreezeEffects() {
    } // no instances

    private static ResourceLocation heart(String name) {
        return new ResourceLocation(SisyphusBackport.MODID, "textures/gui/hearts/" + name + ".png");
    }

    @SubscribeEvent
    public static void onOverlayPre(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.HEALTH) {
            healthTop = event.getResolution().getScaledHeight() - GuiIngameForge.left_height;
        }
    }

    @SubscribeEvent
    public static void onOverlayPost(RenderGameOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getMinecraft();
        FreezeCapability freeze = FreezeCapability.get(mc.getRenderViewEntity());
        if (freeze == null || freeze.getTicksFrozen() <= 0) {
            return;
        }
        if (event.getType() == RenderGameOverlayEvent.ElementType.HELMET) {
            drawOutline(mc, event.getResolution().getScaledWidth(), event.getResolution().getScaledHeight(), freeze.getPercentFrozen());
        } else if (event.getType() == RenderGameOverlayEvent.ElementType.HEALTH && freeze.isFullyFrozen() && mc.getRenderViewEntity() instanceof EntityPlayer) {
            drawFrozenHearts(mc, (EntityPlayer) mc.getRenderViewEntity(), event.getResolution().getScaledWidth());
        }
    }

    private static void drawOutline(Minecraft mc, int width, int height, float alpha) {
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        GlStateManager.disableAlpha();
        mc.getTextureManager().bindTexture(OUTLINE);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(0.0D, height, -90.0D).tex(0.0D, 1.0D).endVertex();
        buffer.pos(width, height, -90.0D).tex(1.0D, 1.0D).endVertex();
        buffer.pos(width, 0.0D, -90.0D).tex(1.0D, 0.0D).endVertex();
        buffer.pos(0.0D, 0.0D, -90.0D).tex(0.0D, 0.0D).endVertex();
        tessellator.draw();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableAlpha();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    // Lays frozen hearts over the ones Forge just drew, at the same places (GuiIngameForge.renderHealth)
    private static void drawFrozenHearts(Minecraft mc, EntityPlayer player, int width) {
        int updateCounter = mc.ingameGUI.getUpdateCounter();
        int health = MathHelper.ceil(player.getHealth());
        float healthMax = (float) player.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).getAttributeValue();
        float absorb = MathHelper.ceil(player.getAbsorptionAmount());
        int healthRows = MathHelper.ceil((healthMax + absorb) / 2.0F / 10.0F);
        int rowHeight = Math.max(10 - (healthRows - 2), 3);
        Random rand = new Random(updateCounter * 312871L);
        int left = width / 2 - 91;
        int regen = player.isPotionActive(MobEffects.REGENERATION) ? updateCounter % 25 : -1;
        int hardcore = mc.world.getWorldInfo().isHardcoreModeEnabled() ? 2 : 0;
        float absorbRemaining = absorb;
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        for (int i = MathHelper.ceil((healthMax + absorb) / 2.0F) - 1; i >= 0; --i) {
            int row = MathHelper.ceil((i + 1) / 10.0F) - 1;
            int x = left + i % 10 * 8;
            int y = healthTop - row * rowHeight;
            if (health <= 4) {
                y += rand.nextInt(2);
            }
            if (i == regen) {
                y -= 2;
            }
            if (absorbRemaining > 0.0F) {
                absorbRemaining -= absorbRemaining == absorb && absorb % 2.0F == 1.0F ? 1.0F : 2.0F;
            } else if (i * 2 + 1 <= health) {
                mc.getTextureManager().bindTexture(HEARTS[hardcore + (i * 2 + 1 < health ? 0 : 1)]);
                Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 9, 9, 9, 9);
            }
        }
        GlStateManager.disableBlend();
        mc.getTextureManager().bindTexture(Gui.ICONS);
    }

    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?> event) {
        EntityLivingBase entity = event.getEntity();
        FreezeCapability freeze = FreezeCapability.get(entity);
        shake = freeze != null && (freeze.isFullyFrozen() || freeze.isConverting()) ? (float) (Math.cos(entity.ticksExisted * 3.25D) * Math.PI * 0.4D) : 0.0F;
        turn(entity, shake);
    }

    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?> event) {
        turn(event.getEntity(), -shake);
        shake = 0.0F;
    }

    private static void turn(EntityLivingBase entity, float degrees) {
        if (degrees != 0.0F) {
            entity.renderYawOffset += degrees;
            entity.prevRenderYawOffset += degrees;
            entity.rotationYawHead += degrees;
            entity.prevRotationYawHead += degrees;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.world;
        if (event.phase != TickEvent.Phase.END || world == null || mc.isGamePaused()) {
            return;
        }
        for (Entity entity : new ArrayList<>(world.loadedEntityList)) {
            FreezeCapability freeze = FreezeCapability.get(entity);
            if (freeze != null && freeze.hasEffect() && world.rand.nextInt(entity.isInvisible() ? 15 : 4) == 0) {
                double x = entity.posX + (2.0D * world.rand.nextDouble() - 1.0D) * entity.width * 0.5D;
                double y = entity.posY + entity.height * world.rand.nextDouble();
                double z = entity.posZ + (2.0D * world.rand.nextDouble() - 1.0D) * entity.width * 0.5D;
                mc.effectRenderer.addEffect(new ParticleFreezing(world, x, y, z));
            }
        }
    }
}
