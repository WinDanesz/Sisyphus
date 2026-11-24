package com.windanesz.sisyphus.client.model;

import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The baby zombie of the newer versions, which has its own proportions and texture instead of a shrunk adult. Ported from
 * BabyZombieModel.createBodyLayer.
 */
@SideOnly(Side.CLIENT)
public class ModelBabyFrostbite extends ModelZombie {

    public ModelBabyFrostbite() {
        super(0.0F, false);
        this.bipedBody = new ModelRenderer(this, 16, 16);
        this.bipedBody.addBox(-2.0F, -2.5F, -1.0F, 4, 5, 2);
        this.bipedHead = new ModelRenderer(this, 3, 3);
        this.bipedHead.addBox(-3.0F, -6.25F, -3.0F, 6, 6, 6);
        this.bipedHead.setTextureOffset(35, 3).addBox(-3.0F, -6.15F, -3.0F, 6, 6, 6, 0.25F);
        this.bipedHeadwear = new ModelRenderer(this, 0, 0);
        this.bipedHeadwear.showModel = false;
        this.bipedRightArm = new ModelRenderer(this, 36, 16);
        this.bipedRightArm.addBox(-1.0F, -0.5F, -1.0F, 2, 5, 2);
        this.bipedLeftArm = new ModelRenderer(this, 28, 16);
        this.bipedLeftArm.addBox(-1.0F, -0.5F, -1.0F, 2, 5, 2);
        this.bipedRightLeg = new ModelRenderer(this, 8, 16);
        this.bipedRightLeg.addBox(-1.0F, 0.0F, -1.0F, 2, 4, 2);
        this.bipedLeftLeg = new ModelRenderer(this, 0, 16);
        this.bipedLeftLeg.addBox(-1.0F, 0.0F, -1.0F, 2, 4, 2);
        this.setPivots();
    }

    // ModelBiped moves the parts to the places of an adult as it animates them, so they are put back afterwards
    private void setPivots() {
        this.bipedBody.setRotationPoint(0.0F, 17.5F, 0.0F);
        this.bipedHead.setRotationPoint(0.0F, 15.25F, 0.0F);
        this.bipedRightArm.setRotationPoint(-3.0F, 15.5F, 0.0F);
        this.bipedLeftArm.setRotationPoint(3.0F, 15.5F, 0.0F);
        this.bipedRightLeg.setRotationPoint(-1.0F, 20.0F, 0.0F);
        this.bipedLeftLeg.setRotationPoint(1.0F, 20.0F, 0.0F);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        this.setPivots();
    }

    // Drawn at full size: the proportions are in the boxes, not in the shrinking ModelBiped does for children
    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        GlStateManager.pushMatrix();
        this.bipedHead.render(scale);
        this.bipedBody.render(scale);
        this.bipedRightArm.render(scale);
        this.bipedLeftArm.render(scale);
        this.bipedRightLeg.render(scale);
        this.bipedLeftLeg.render(scale);
        GlStateManager.popMatrix();
    }
}
