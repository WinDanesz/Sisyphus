package com.windanesz.sisyphus.client.render.entity;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.capability.VillagerCapability;
import com.windanesz.sisyphus.client.model.ModelModernZombieVillager;
import com.windanesz.sisyphus.client.render.layer.LayerVillagerOutfit;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelZombieVillager;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerVillagerArmor;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RenderModernZombieVillager extends RenderBiped<EntityZombieVillager> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(SisyphusBackport.MODID, "textures/entity/zombie_villager/zombie_villager.png");
    private static final ResourceLocation BABY_TEXTURE = new ResourceLocation(SisyphusBackport.MODID,
            "textures/entity/zombie_villager/zombie_villager_baby.png");

    private final ModelBase adult;
    private final ModelBase baby = new ModelModernZombieVillager(true);
    private final ModelBase legacy = new ModelZombieVillager();

    public RenderModernZombieVillager(RenderManager manager) {
        super(manager, new ModelModernZombieVillager(false), 0.5F);
        // The layers RenderBiped adds hold on to this model, so it stays the adult one
        this.adult = this.mainModel;
        this.addLayer(new LayerVillagerOutfit<>(this, "zombie_villager"));
        this.addLayer(new LayerVillagerArmor(this));
    }

    private static boolean isModded(EntityZombieVillager zombie) {
        VillagerCapability data = VillagerCapability.get(zombie);
        return data != null && "".equals(data.getJob());
    }

    @Override
    public void doRender(EntityZombieVillager entity, double x, double y, double z, float entityYaw, float partialTicks) {
        this.mainModel = isModded(entity) ? this.legacy : entity.isChild() ? this.baby : this.adult;
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityZombieVillager entity) {
        if (isModded(entity)) {
            return entity.getForgeProfession().getZombieSkin();
        }
        return entity.isChild() ? BABY_TEXTURE : TEXTURE;
    }

    @Override
    protected void applyRotations(EntityZombieVillager entity, float ageInTicks, float rotationYaw, float partialTicks) {
        if (entity.isConverting()) {
            rotationYaw += (float) (Math.cos(entity.ticksExisted * 3.25D) * Math.PI * 0.25D);
        }
        super.applyRotations(entity, ageInTicks, rotationYaw, partialTicks);
    }
}
