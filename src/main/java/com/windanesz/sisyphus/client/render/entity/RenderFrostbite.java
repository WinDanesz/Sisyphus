package com.windanesz.sisyphus.client.render.entity;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.client.model.ModelBabyFrostbite;
import com.windanesz.sisyphus.client.model.ModelFrostbite;
import com.windanesz.sisyphus.entity.living.EntityFrostbite;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RenderFrostbite extends RenderBiped<EntityFrostbite> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(SisyphusBackport.MODID, "textures/entity/zombie/frostbite.png");
    private static final ResourceLocation BABY_TEXTURE = new ResourceLocation(SisyphusBackport.MODID, "textures/entity/zombie/frostbite_baby.png");
    private static final ResourceLocation OUTER_TEXTURE = new ResourceLocation(SisyphusBackport.MODID, "textures/entity/zombie/frostbite_outer_layer.png");

    private final ModelBiped adult;
    private final ModelBiped baby = new ModelBabyFrostbite();

    public RenderFrostbite(RenderManager manager) {
        super(manager, new ModelFrostbite(0.0F), 0.5F);
        // The layers RenderBiped adds hold on to this model, so it stays the adult one
        this.adult = (ModelBiped) this.mainModel;
        this.addLayer(new LayerBipedArmor(this) {
            @Override
            protected void initArmor() {
                this.modelLeggings = new ModelZombie(0.5F, true);
                this.modelArmor = new ModelZombie(1.0F, true);
            }
        });
        this.addLayer(new LayerOuter(this));
    }

    @Override
    public void doRender(EntityFrostbite entity, double x, double y, double z, float entityYaw, float partialTicks) {
        this.mainModel = entity.isChild() ? this.baby : this.adult;
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected void applyRotations(EntityFrostbite entity, float ageInTicks, float rotationYaw, float partialTicks) {
        if (entity.isConverting()) {
            rotationYaw += (float) (Math.cos(entity.ticksExisted * 3.25D) * Math.PI * 0.4D);
        }
        super.applyRotations(entity, ageInTicks, rotationYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityFrostbite entity) {
        return entity.isChild() ? BABY_TEXTURE : TEXTURE;
    }

    // The icy coat over an adult, a little bigger than its body
    private static final class LayerOuter implements LayerRenderer<EntityFrostbite> {

        private final RenderFrostbite renderer;
        private final ModelBiped model = new ModelFrostbite(0.25F);

        LayerOuter(RenderFrostbite renderer) {
            this.renderer = renderer;
        }

        @Override
        public void doRenderLayer(EntityFrostbite entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
                                  float headPitch, float scale) {
            if (entity.isChild() || entity.isInvisible()) {
                return;
            }
            this.model.setModelAttributes(this.renderer.getMainModel());
            this.model.setLivingAnimations(entity, limbSwing, limbSwingAmount, partialTicks);
            this.renderer.bindTexture(OUTER_TEXTURE);
            this.model.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        }

        @Override
        public boolean shouldCombineTextures() {
            return true;
        }
    }
}
