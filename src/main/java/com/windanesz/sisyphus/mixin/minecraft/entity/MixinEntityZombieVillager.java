package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.entity.living.VillagerLevels;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.passive.EntityVillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.util.UUID;

@Mixin(EntityZombieVillager.class)
public abstract class MixinEntityZombieVillager {

    @Shadow
    private UUID converstionStarter;

    @Inject(method = "finishConversion", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;spawnEntity(Lnet/minecraft/entity/Entity;)Z"),
            locals = LocalCapture.CAPTURE_FAILHARD)
    private void sisyphus$cure(CallbackInfo ci, EntityVillager villager) {
        VillagerLevels.cure((EntityZombieVillager) (Object) this, villager, this.converstionStarter);
    }
}
