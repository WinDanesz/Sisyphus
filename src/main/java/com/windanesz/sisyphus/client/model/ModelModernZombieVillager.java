package com.windanesz.sisyphus.client.model;

import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelZombieVillager;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ModelModernZombieVillager extends ModelZombieVillager {

    private final boolean baby;

    public ModelModernZombieVillager(boolean baby) {
        super(0.0F, 0.0F, false);
        this.baby = baby;
        this.textureWidth = 64;
        this.textureHeight = 64;
        this.bipedHeadwear = new ModelRenderer(this);
        this.bipedHeadwear.showModel = false;
        if (baby) {
            this.bipedBody = new ModelRenderer(this);
            this.bipedBody.setTextureOffset(0, 15).addBox(-2.0F, -2.75F, -1.5F, 4, 5, 3);
            this.bipedBody.setTextureOffset(16, 22).addBox(-2.0F, -2.75F, -1.5F, 4, 6, 3, 0.1F);
            this.bipedHead = new ModelRenderer(this);
            this.bipedHead.setTextureOffset(0, 0).addBox(-4.0F, -8.0F, -3.5F, 8, 8, 7);
            ModelRenderer hat = new ModelRenderer(this);
            hat.setRotationPoint(0.0F, -4.0F, 0.0F);
            hat.setTextureOffset(0, 31).addBox(-4.0F, -4.0F, -3.5F, 8, 8, 7, 0.3F);
            this.bipedHead.addChild(hat);
            ModelRenderer rim = new ModelRenderer(this);
            rim.setRotationPoint(0.0F, -4.5F, 0.0F);
            rim.setTextureOffset(0, 46).addBox(-7.0F, -0.5F, -6.0F, 14, 1, 12);
            this.bipedHead.addChild(rim);
            ModelRenderer nose = new ModelRenderer(this);
            nose.setRotationPoint(0.0F, -1.0F, -4.0F);
            nose.setTextureOffset(23, 0).addBox(-1.0F, -1.0F, -0.5F, 2, 2, 1);
            this.bipedHead.addChild(nose);
            this.bipedRightArm = new ModelRenderer(this);
            this.bipedRightArm.setTextureOffset(24, 15).addBox(-1.0F, -0.5F, -1.0F, 2, 5, 2);
            this.bipedLeftArm = new ModelRenderer(this);
            this.bipedLeftArm.setTextureOffset(16, 15).addBox(-1.0F, -0.5F, -1.0F, 2, 5, 2);
            this.bipedRightLeg = new ModelRenderer(this);
            this.bipedRightLeg.setTextureOffset(8, 23).addBox(-1.0F, -0.5F, -1.0F, 2, 3, 2);
            this.bipedLeftLeg = new ModelRenderer(this);
            this.bipedLeftLeg.setTextureOffset(0, 23).addBox(-1.0F, -0.5F, -1.0F, 2, 3, 2);
            this.setBabyPivots();
        } else {
            this.bipedHead = new ModelRenderer(this);
            this.bipedHead.setTextureOffset(0, 0).addBox(-4.0F, -10.0F, -4.0F, 8, 10, 8);
            this.bipedHead.setTextureOffset(24, 0).addBox(-1.0F, -3.0F, -6.0F, 2, 4, 2);
            ModelRenderer hat = new ModelRenderer(this);
            hat.setTextureOffset(32, 0).addBox(-4.0F, -10.0F, -4.0F, 8, 10, 8, 0.5F);
            this.bipedHead.addChild(hat);
            ModelRenderer rim = new ModelRenderer(this);
            rim.rotateAngleX = (float) (-Math.PI / 2);
            rim.setTextureOffset(30, 47).addBox(-8.0F, -8.0F, -6.0F, 16, 16, 1);
            hat.addChild(rim);
            this.bipedBody = new ModelRenderer(this);
            this.bipedBody.setTextureOffset(16, 20).addBox(-4.0F, 0.0F, -3.0F, 8, 12, 6);
            this.bipedBody.setTextureOffset(0, 38).addBox(-4.0F, 0.0F, -3.0F, 8, 20, 6, 0.05F);
            this.bipedRightArm = new ModelRenderer(this);
            this.bipedRightArm.setRotationPoint(-5.0F, 2.0F, 0.0F);
            this.bipedRightArm.setTextureOffset(44, 22).addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4);
            this.bipedLeftArm = new ModelRenderer(this);
            this.bipedLeftArm.setRotationPoint(5.0F, 2.0F, 0.0F);
            this.bipedLeftArm.mirror = true;
            this.bipedLeftArm.setTextureOffset(44, 22).addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4);
            this.bipedRightLeg = new ModelRenderer(this);
            this.bipedRightLeg.setRotationPoint(-2.0F, 12.0F, 0.0F);
            this.bipedRightLeg.setTextureOffset(0, 22).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4);
            this.bipedLeftLeg = new ModelRenderer(this);
            this.bipedLeftLeg.setRotationPoint(2.0F, 12.0F, 0.0F);
            this.bipedLeftLeg.mirror = true;
            this.bipedLeftLeg.setTextureOffset(0, 22).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4);
        }
    }

    // ModelBiped moves the parts to the places of an adult as it animates them, so they are put back afterwards
    private void setBabyPivots() {
        this.bipedBody.setRotationPoint(0.0F, 18.75F, 0.0F);
        this.bipedHead.setRotationPoint(0.0F, 16.0F, 0.0F);
        this.bipedRightArm.setRotationPoint(-3.0F, 15.5F, 0.0F);
        this.bipedLeftArm.setRotationPoint(3.0F, 15.5F, 0.0F);
        this.bipedRightLeg.setRotationPoint(-1.0F, 21.5F, 0.0F);
        this.bipedLeftLeg.setRotationPoint(1.0F, 21.5F, 0.0F);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        if (this.baby) {
            this.setBabyPivots();
        }
    }

    // A baby is drawn at full size: its proportions are in the boxes, not in the shrinking ModelBiped does for children
    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        if (!this.baby) {
            super.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            return;
        }
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        this.bipedHead.render(scale);
        this.bipedBody.render(scale);
        this.bipedRightArm.render(scale);
        this.bipedLeftArm.render(scale);
        this.bipedRightLeg.render(scale);
        this.bipedLeftLeg.render(scale);
    }
}
