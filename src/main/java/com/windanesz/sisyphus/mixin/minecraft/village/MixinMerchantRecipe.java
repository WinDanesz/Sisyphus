package com.windanesz.sisyphus.mixin.minecraft.village;

import com.windanesz.sisyphus.entity.living.TradeOffer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.village.MerchantRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MerchantRecipe.class)
public abstract class MixinMerchantRecipe implements TradeOffer {

    @Shadow
    private int toolUses;

    @Unique
    private int sisyphus$xp = 1;
    @Unique
    private float sisyphus$priceMultiplier;
    @Unique
    private int sisyphus$demand;
    @Unique
    private int sisyphus$specialPriceDiff;
    @Unique
    private int sisyphus$baseCount;

    @Inject(method = "readFromTags", at = @At("TAIL"))
    private void sisyphus$readTradeData(NBTTagCompound compound, CallbackInfo ci) {
        this.sisyphus$xp = compound.hasKey("xp", 99) ? compound.getInteger("xp") : 1;
        this.sisyphus$priceMultiplier = compound.getFloat("priceMultiplier");
        this.sisyphus$demand = compound.getInteger("demand");
        this.sisyphus$baseCount = compound.getInteger("baseCount");
    }

    @Inject(method = "writeToTags", at = @At("RETURN"))
    private void sisyphus$writeTradeData(CallbackInfoReturnable<NBTTagCompound> cir) {
        NBTTagCompound compound = cir.getReturnValue();
        compound.setInteger("xp", this.sisyphus$xp);
        compound.setFloat("priceMultiplier", this.sisyphus$priceMultiplier);
        compound.setInteger("demand", this.sisyphus$demand);
        compound.setInteger("baseCount", this.sisyphus$baseCount);
    }

    @Override
    public void sisyphus$resetUses() {
        this.toolUses = 0;
    }

    @Override
    public int sisyphus$getXp() {
        return this.sisyphus$xp;
    }

    @Override
    public void sisyphus$setXp(int xp) {
        this.sisyphus$xp = xp;
    }

    @Override
    public float sisyphus$getPriceMultiplier() {
        return this.sisyphus$priceMultiplier;
    }

    @Override
    public void sisyphus$setPriceMultiplier(float multiplier) {
        this.sisyphus$priceMultiplier = multiplier;
    }

    @Override
    public int sisyphus$getDemand() {
        return this.sisyphus$demand;
    }

    @Override
    public void sisyphus$setDemand(int demand) {
        this.sisyphus$demand = demand;
    }

    @Override
    public int sisyphus$getSpecialPriceDiff() {
        return this.sisyphus$specialPriceDiff;
    }

    @Override
    public void sisyphus$setSpecialPriceDiff(int diff) {
        this.sisyphus$specialPriceDiff = diff;
    }

    @Override
    public int sisyphus$getBaseCount() {
        return this.sisyphus$baseCount;
    }

    @Override
    public void sisyphus$setBaseCount(int count) {
        this.sisyphus$baseCount = count;
    }
}
