package com.windanesz.sisyphus.client.particle;

import com.windanesz.sisyphus.SisyphusBackport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The snowflakes of the Freezing effect, ported from Deep Freeze.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = SisyphusBackport.MODID)
public class ParticleFreezing extends Particle {

    private static final int SPRITES = 6;
    private final float spin;
    private boolean landed;

    public ParticleFreezing(World world, double x, double y, double z) {
        super(world, x, y, z);
        this.setParticleTexture(sprite(this.rand.nextInt(SPRITES)));
        this.motionX = (this.rand.nextFloat() * 2.0F - 1.0F) * 0.01F;
        this.motionY = (this.rand.nextFloat() * 2.0F - 1.0F) * 0.01F * 0.25F;
        this.motionZ = (this.rand.nextFloat() * 2.0F - 1.0F) * 0.01F;
        this.particleScale *= 0.81F;
        int lifetime = (int) (32.0D / (this.rand.nextFloat() * 0.8D + 0.2D));
        this.particleMaxAge = (int) Math.max(lifetime * 0.9F, 10.0F);
        this.spin = (this.rand.nextFloat() - 0.5F) * 0.1F;
        this.particleAngle = this.spin * 5.0F;
    }

    private static ResourceLocation location(int index) {
        return new ResourceLocation(SisyphusBackport.MODID, "particle/freezing_" + index);
    }

    private static TextureAtlasSprite sprite(int index) {
        return Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(location(index).toString());
    }

    @SubscribeEvent
    public static void onStitch(TextureStitchEvent.Pre event) {
        for (int i = 0; i < SPRITES; i++) {
            event.getMap().registerSprite(location(i));
        }
    }

    @Override
    public int getFXLayer() {
        return 1;
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setExpired();
            return;
        }
        this.prevParticleAngle = this.particleAngle;
        this.particleAngle += (float) Math.PI * this.spin * 2.0F * (float) Math.exp(this.particleAge / -8.0F);
        if (this.onGround && !this.landed) {
            this.particleMaxAge = this.particleAge + 20;
            this.landed = true;
        }
        this.move(this.motionX, this.motionY, this.motionZ);
        this.motionY = Math.max(this.motionY - 0.003D, -0.14D);
    }
}
