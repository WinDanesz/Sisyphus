package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.entity.living.VillagerLevels;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.passive.EntityVillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(EntityZombie.class)
public abstract class MixinEntityZombie {

    @Inject(method = "onKillEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;spawnEntity(Lnet/minecraft/entity/Entity;)Z"),
            locals = LocalCapture.CAPTURE_FAILHARD)
    private void sisyphus$infect(EntityLivingBase killed, CallbackInfo ci, EntityVillager villager, EntityZombieVillager zombie) {
        VillagerLevels.infect(villager, zombie);
    }
}
