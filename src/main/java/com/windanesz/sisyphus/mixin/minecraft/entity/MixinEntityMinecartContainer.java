package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.entity.living.EntityPiglin;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityMinecartContainer.class)
public abstract class MixinEntityMinecartContainer extends EntityMinecart {

    private MixinEntityMinecartContainer(World world) {
        super(world);
    }

    @Inject(method = "killMinecart", at = @At("HEAD"))
    private void sisyphus$angerPiglins(DamageSource source, CallbackInfo ci) {
        if (Settings.mobs.enablePiglins && source.getImmediateSource() instanceof EntityPlayer && this.world.getGameRules().getBoolean("doEntityDrops")) {
            EntityPiglin.angerNearby((EntityPlayer) source.getImmediateSource(), true);
        }
    }
}
