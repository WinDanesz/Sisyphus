package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.entity.living.VillagerLevels;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraftforge.fml.common.registry.VillagerRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.util.Random;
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

    @Redirect(method = "onInitialSpawn", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/fml/common/registry/VillagerRegistry;setRandomProfession(Lnet/minecraft/entity/monster/EntityZombieVillager;Ljava/util/Random;)V",
            remap = false))
    private void sisyphus$randomProfession(EntityZombieVillager zombie, Random rand) {
        if (VillagerLevels.enabled()) {
            zombie.setForgeProfession(VillagerLevels.randomProfession(rand));
        } else {
            VillagerRegistry.setRandomProfession(zombie, rand);
        }
    }
}
