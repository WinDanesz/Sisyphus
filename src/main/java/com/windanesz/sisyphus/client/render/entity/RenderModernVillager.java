package com.windanesz.sisyphus.client.render.entity;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.capability.VillagerCapability;
import com.windanesz.sisyphus.client.model.ModelModernVillager;
import com.windanesz.sisyphus.client.render.layer.LayerVillagerOutfit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelVillager;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RenderModernVillager extends RenderLiving<EntityVillager> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(SisyphusBackport.MODID, "textures/entity/villager/villager.png");
    private static final ResourceLocation BABY_TEXTURE = new ResourceLocation(SisyphusBackport.MODID, "textures/entity/villager/villager_baby.png");

    private final ModelBase adult;
    private final ModelBase baby = new ModelModernVillager(true);
    private final ModelBase legacy = new ModelVillager(0.0F);

    public RenderModernVillager(RenderManager manager) {
        super(manager, new ModelModernVillager(false), 0.5F);
        this.adult = this.mainModel;
        this.addLayer(new LayerVillagerOutfit<>(this, "villager"));
        this.addLayer(new LayerCrossedArmsItem(this));
    }

    private static boolean isModded(EntityVillager villager) {
        VillagerCapability data = VillagerCapability.get(villager);
        return data != null && "".equals(data.getJob());
    }

    @Override
    public void doRender(EntityVillager entity, double x, double y, double z, float entityYaw, float partialTicks) {
        this.mainModel = isModded(entity) ? this.legacy : entity.isChild() ? this.baby : this.adult;
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityVillager entity) {
        if (isModded(entity)) {
            return entity.getProfessionForge().getSkin();
        }
        return entity.isChild() ? BABY_TEXTURE : TEXTURE;
    }

    // The baby model has its own proportions, so only the 1.12 model is shrunk for babies
    @Override
    protected void preRenderCallback(EntityVillager entity, float partialTicks) {
        float scale = 0.9375F;
        if (entity.isChild()) {
            scale = this.mainModel == this.legacy ? scale * 0.5F : 1.0F;
            this.shadowSize = 0.25F;
        } else {
            this.shadowSize = 0.5F;
        }
        GlStateManager.scale(scale, scale, scale);
    }

    private static final class LayerCrossedArmsItem implements LayerRenderer<EntityVillager> {

        private final RenderModernVillager renderer;

        private LayerCrossedArmsItem(RenderModernVillager renderer) {
            this.renderer = renderer;
        }

        @Override
        public void doRenderLayer(EntityVillager entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
                                  float headPitch, float scale) {
            ItemStack stack = entity.getHeldItemMainhand();
            if (stack.isEmpty() || !(this.renderer.getMainModel() instanceof ModelModernVillager)) {
                return;
            }
            GlStateManager.pushMatrix();
            ((ModelModernVillager) this.renderer.getMainModel()).arms.postRender(scale);
            GlStateManager.rotate((float) Math.toDegrees(0.75D), 1.0F, 0.0F, 0.0F);
            GlStateManager.scale(1.07F, 1.07F, 1.07F);
            GlStateManager.translate(0.0F, 0.13F, -0.34F);
            GlStateManager.rotate(180.0F, 1.0F, 0.0F, 0.0F);
            Minecraft.getMinecraft().getItemRenderer().renderItem(entity, stack, ItemCameraTransforms.TransformType.GROUND);
            GlStateManager.popMatrix();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
