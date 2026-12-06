package com.windanesz.sisyphus.mixin.minecraft.worldgen;

import com.windanesz.sisyphus.entity.living.VillagerLevels;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraftforge.fml.common.registry.VillagerRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Random;

@Mixin(StructureVillagePieces.Village.class)
public abstract class MixinVillage {

    @Redirect(method = "spawnVillagers", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/fml/common/registry/VillagerRegistry;setRandomProfession(Lnet/minecraft/entity/passive/EntityVillager;Ljava/util/Random;)V",
            remap = false))
    private void sisyphus$randomProfession(EntityVillager villager, Random rand) {
        if (VillagerLevels.enabled()) {
            villager.setProfession(VillagerLevels.randomProfession(rand));
        } else {
            VillagerRegistry.setRandomProfession(villager, rand);
        }
    }
}
