package com.windanesz.sisyphus.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ModelModernVillager extends ModelBase {

    public final ModelRenderer head;
    public final ModelRenderer arms;
    private final ModelRenderer body;
    private final ModelRenderer rightLeg;
    private final ModelRenderer leftLeg;
    private final ModelRenderer bbMain;

    public ModelModernVillager(boolean baby) {
        this.textureWidth = 64;
        this.textureHeight = 64;
        if (baby) {
            this.arms = part(0.0F, 17.5F, 0.0F);
            ModelRenderer hands = new ModelRenderer(this);
            hands.setRotationPoint(-3.0F, 1.4025F, -0.9599F);
            hands.rotateAngleX = -1.0472F;
            hands.setTextureOffset(36, 15).addBox(-1.0F, -2.4925F, -1.8401F, 2, 4, 2);
            hands.setTextureOffset(16, 15).addBox(5.0F, -2.4925F, -1.8401F, 2, 4, 2);
            this.arms.addChild(hands);
            ModelRenderer middle = new ModelRenderer(this);
            middle.setRotationPoint(0.0F, 0.9024F, -1.8175F);
            middle.rotateAngleX = -1.0472F;
            middle.setTextureOffset(24, 17).addBox(-2.0F, -0.9924F, -0.9825F, 4, 2, 2);
            this.arms.addChild(middle);
            this.rightLeg = part(-1.0F, 21.5F, 0.0F);
            this.rightLeg.setTextureOffset(8, 23).addBox(-1.0F, -0.5F, -1.0F, 2, 3, 2);
            this.leftLeg = part(1.0F, 21.5F, 0.0F);
            this.leftLeg.setTextureOffset(0, 23).addBox(-1.0F, -0.5F, -1.0F, 2, 3, 2);
            this.head = part(0.0F, 16.0F, 0.0F);
            this.head.setTextureOffset(0, 0).addBox(-4.0F, -8.0F, -3.5F, 8, 8, 7);
            ModelRenderer hat = new ModelRenderer(this);
            hat.setRotationPoint(0.0F, -4.0F, 0.0F);
            hat.setTextureOffset(0, 30).addBox(-4.0F, -4.0F, -3.5F, 8, 8, 7, 0.3F);
            this.head.addChild(hat);
            ModelRenderer rim = new ModelRenderer(this);
            rim.setRotationPoint(0.0F, -4.5F, 0.0F);
            rim.setTextureOffset(0, 45).addBox(-7.0F, -0.5F, -6.0F, 14, 1, 12);
            this.head.addChild(rim);
            ModelRenderer nose = new ModelRenderer(this);
            nose.setRotationPoint(0.0F, -2.0F, -4.0F);
            nose.setTextureOffset(23, 0).addBox(-1.0F, 0.0F, -0.5F, 2, 2, 1);
            this.head.addChild(nose);
            this.body = part(0.0F, 18.75F, 0.0F);
            this.body.setTextureOffset(0, 15).addBox(-2.0F, -2.75F, -1.5F, 4, 5, 3);
            this.bbMain = part(0.5F, 24.0F, 0.0F);
            this.bbMain.setTextureOffset(16, 21).addBox(-2.5F, -8.0F, -1.5F, 4, 6, 3, 0.2F);
        } else {
            this.head = part(0.0F, 0.0F, 0.0F);
            this.head.setTextureOffset(0, 0).addBox(-4.0F, -10.0F, -4.0F, 8, 10, 8);
            ModelRenderer hat = new ModelRenderer(this);
            hat.setTextureOffset(32, 0).addBox(-4.0F, -10.0F, -4.0F, 8, 10, 8, 0.51F);
            this.head.addChild(hat);
            ModelRenderer rim = new ModelRenderer(this);
            rim.rotateAngleX = (float) (-Math.PI / 2);
            rim.setTextureOffset(30, 47).addBox(-8.0F, -8.0F, -6.0F, 16, 16, 1);
            hat.addChild(rim);
            ModelRenderer nose = new ModelRenderer(this);
            nose.setRotationPoint(0.0F, -2.0F, 0.0F);
            nose.setTextureOffset(24, 0).addBox(-1.0F, -1.0F, -6.0F, 2, 4, 2);
            this.head.addChild(nose);
            this.body = part(0.0F, 0.0F, 0.0F);
            this.body.setTextureOffset(16, 20).addBox(-4.0F, 0.0F, -3.0F, 8, 12, 6);
            ModelRenderer jacket = new ModelRenderer(this);
            jacket.setTextureOffset(0, 38).addBox(-4.0F, 0.0F, -3.0F, 8, 20, 6, 0.5F);
            this.body.addChild(jacket);
            this.arms = part(0.0F, 3.0F, -1.0F);
            this.arms.rotateAngleX = -0.75F;
            this.arms.setTextureOffset(44, 22).addBox(-8.0F, -2.0F, -2.0F, 4, 8, 4);
            this.arms.setTextureOffset(44, 22).addBox(4.0F, -2.0F, -2.0F, 4, 8, 4, true);
            this.arms.setTextureOffset(40, 38).addBox(-4.0F, 2.0F, -2.0F, 8, 4, 4);
            this.rightLeg = part(-2.0F, 12.0F, 0.0F);
            this.rightLeg.setTextureOffset(0, 22).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4);
            this.leftLeg = part(2.0F, 12.0F, 0.0F);
            this.leftLeg.mirror = true;
            this.leftLeg.setTextureOffset(0, 22).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4);
            this.bbMain = null;
        }
    }

    private ModelRenderer part(float x, float y, float z) {
        ModelRenderer part = new ModelRenderer(this);
        part.setRotationPoint(x, y, z);
        return part;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        this.head.render(scale);
        this.body.render(scale);
        if (this.bbMain != null) {
            this.bbMain.render(scale);
        }
        this.arms.render(scale);
        this.rightLeg.render(scale);
        this.leftLeg.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        this.head.rotateAngleY = netHeadYaw * 0.017453292F;
        this.head.rotateAngleX = headPitch * 0.017453292F;
        this.rightLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount * 0.5F;
        this.leftLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount * 0.5F;
    }
}
