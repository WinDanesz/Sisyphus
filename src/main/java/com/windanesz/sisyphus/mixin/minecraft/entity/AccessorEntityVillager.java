package com.windanesz.sisyphus.mixin.minecraft.entity;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.village.MerchantRecipeList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EntityVillager.class)
public interface AccessorEntityVillager {

    @Accessor("careerId")
    int sisyphus$getCareerId();

    @Accessor("careerId")
    void sisyphus$setCareerId(int careerId);

    @Accessor("careerLevel")
    int sisyphus$getCareerLevel();

    @Accessor("careerLevel")
    void sisyphus$setCareerLevel(int careerLevel);

    @Accessor("buyingList")
    MerchantRecipeList sisyphus$getBuyingList();

    @Accessor("buyingList")
    void sisyphus$setBuyingList(MerchantRecipeList list);
}
