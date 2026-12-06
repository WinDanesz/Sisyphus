package com.windanesz.sisyphus.client.render.layer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.capability.VillagerCapability;
import com.windanesz.sisyphus.client.model.ModelModernVillager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@SideOnly(Side.CLIENT)
public class LayerVillagerOutfit<T extends EntityLiving> implements LayerRenderer<T> {

    private static final String[] BADGES = {"stone", "iron", "gold", "emerald", "diamond"};

    private final RenderLiving<T> renderer;
    private final String path;
    private final Map<ResourceLocation, String> hats = new HashMap<>();

    public LayerVillagerOutfit(RenderLiving<T> renderer, String path) {
        this.renderer = renderer;
        this.path = path;
        ((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager()).registerReloadListener(manager -> this.hats.clear());
    }

    @Override
    public void doRenderLayer(T entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch,
                              float scale) {
        VillagerCapability data = VillagerCapability.get(entity);
        ModelRenderer head = this.head(this.renderer.getMainModel());
        // An empty job is a profession from another mod, drawn with its own skin
        if (entity.isInvisible() || data == null || head == null || "".equals(data.getJob())) {
            return;
        }
        String type = data.getType() == null ? "plains" : data.getType();
        String job = data.getJob();
        String typeHat = this.hat(this.texture("type", type));
        String professionHat = job == null ? "none" : this.hat(this.texture("profession", job));
        boolean typeHatVisible = "none".equals(professionHat) || "partial".equals(professionHat) && !"full".equals(typeHat);
        head.showModel = typeHatVisible;
        this.renderPass(1, entity, this.texture(entity.isChild() ? "baby" : "type", type), limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        head.showModel = true;
        if (job == null || "unemployed".equals(job) || entity.isChild()) {
            return;
        }
        this.renderPass(2, entity, this.texture("profession", job), limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        if (!"nitwit".equals(job)) {
            String badge = BADGES[MathHelper.clamp(data.getLevel(), 1, BADGES.length) - 1];
            this.renderPass(3, entity, this.texture("profession_level", badge), limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        }
    }

    @Nullable
    private ModelRenderer head(ModelBase model) {
        if (model instanceof ModelModernVillager) {
            return ((ModelModernVillager) model).head;
        }
        return model instanceof ModelBiped ? ((ModelBiped) model).bipedHead : null;
    }

    private void renderPass(int pass, T entity, ResourceLocation texture, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                            float headPitch, float scale) {
        this.renderer.bindTexture(texture);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        // Each pass redraws the same faces, and some drivers don't give them the exact same depth, so the rotated arms z-fight without this
        GlStateManager.enablePolygonOffset();
        GlStateManager.doPolygonOffset(-pass, -pass);
        this.renderer.getMainModel().render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        GlStateManager.doPolygonOffset(0.0F, 0.0F);
        GlStateManager.disablePolygonOffset();
    }

    private ResourceLocation texture(String kind, String name) {
        return new ResourceLocation(SisyphusBackport.MODID, "textures/entity/" + this.path + "/" + kind + "/" + name + ".png");
    }

    // The "villager" section of the texture's .mcmeta: "full", "partial", or "none" when there is none
    private String hat(ResourceLocation texture) {
        return this.hats.computeIfAbsent(texture, location -> {
            ResourceLocation meta = new ResourceLocation(location.getNamespace(), location.getPath() + ".mcmeta");
            try (IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(meta);
                 Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
                JsonObject section = new JsonParser().parse(reader).getAsJsonObject().getAsJsonObject("villager");
                JsonElement hat = section == null ? null : section.get("hat");
                return hat == null ? "none" : hat.getAsString();
            } catch (IOException | RuntimeException e) {
                return "none";
            }
        });
    }

    @Override
    public boolean shouldCombineTextures() {
        return true;
    }
}
