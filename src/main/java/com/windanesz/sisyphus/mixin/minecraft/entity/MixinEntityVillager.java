package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.capability.VillagerCapability;
import com.windanesz.sisyphus.entity.living.VillagerLevels;
import com.windanesz.sisyphus.entity.living.VillagerReputation;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.EnumHand;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.VillagerRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

@Mixin(EntityVillager.class)
public abstract class MixinEntityVillager extends EntityAgeable {

    @Shadow
    private MerchantRecipeList buyingList;
    @Shadow
    private EntityPlayer buyingPlayer;
    @Shadow
    private int wealth;
    @Shadow
    private int careerId;
    @Shadow
    private int careerLevel;

    protected MixinEntityVillager(World world) {
        super(world);
    }

    @Shadow(remap = false)
    public abstract VillagerRegistry.VillagerProfession getProfessionForge();

    @Shadow
    public abstract boolean isTrading();

    @Shadow
    private void populateBuyingList() {
    }

    // Experience and levels take the place of 1.12's random unlocks
    @Inject(method = "useRecipe", at = @At("HEAD"), cancellable = true)
    private void sisyphus$useRecipe(MerchantRecipe recipe, CallbackInfo ci) {
        if (!VillagerLevels.enabled()) {
            return;
        }
        ci.cancel();
        recipe.incrementToolUses();
        this.livingSoundTime = -this.getTalkInterval();
        this.playSound(SoundEvents.ENTITY_VILLAGER_YES, this.getSoundVolume(), this.getSoundPitch());
        if (recipe.getItemToBuy().getItem() == Items.EMERALD) {
            this.wealth += recipe.getItemToBuy().getCount();
        }
        VillagerLevels.rewardTradeXp((EntityVillager) (Object) this, recipe, this.buyingPlayer);
        if (this.buyingPlayer instanceof EntityPlayerMP) {
            CriteriaTriggers.VILLAGER_TRADE.trigger((EntityPlayerMP) this.buyingPlayer, (EntityVillager) (Object) this, recipe.getItemToSell());
        }
    }

    // Picks the career and gives the trades of the levels reached, instead of unlocking the next career tier
    @Inject(method = "populateBuyingList", at = @At("HEAD"), cancellable = true)
    private void sisyphus$populateBuyingList(CallbackInfo ci) {
        if (!VillagerLevels.enabled()) {
            return;
        }
        ci.cancel();
        if (this.careerId == 0 || this.careerLevel == 0) {
            this.careerId = this.getProfessionForge().getRandomCareer(this.rand) + 1;
            this.careerLevel = 1;
        }
        if (this.buyingList == null) {
            this.buyingList = new MerchantRecipeList();
            VillagerCapability data = VillagerCapability.get(this);
            int level = data == null ? 1 : data.getLevel();
            for (int i = 1; i <= level; i++) {
                VillagerLevels.addTrades((EntityVillager) (Object) this, i);
            }
            if (data != null) {
                data.setConverted(true);
            }
        }
    }

    // Babies, unemployed villagers and nitwits shake their heads
    @Inject(method = "processInteract", at = @At("HEAD"), cancellable = true)
    private void sisyphus$refuseWithoutOffers(EntityPlayer player, EnumHand hand, CallbackInfoReturnable<Boolean> cir) {
        if (!VillagerLevels.enabled() || this.world.isRemote) {
            return;
        }
        ItemStack stack = player.getHeldItem(hand);
        if (stack.getItem() == Items.NAME_TAG || this.holdingSpawnEggOfClass(stack, this.getClass()) || !this.isEntityAlive() || this.isTrading()
                || player.isSneaking()) {
            return;
        }
        if (this.isChild()) {
            this.playSound(SoundEvents.ENTITY_VILLAGER_NO, this.getSoundVolume(), this.getSoundPitch());
            cir.setReturnValue(true);
            return;
        }
        if (this.buyingList == null) {
            this.populateBuyingList();
        }
        if (this.buyingList.isEmpty()) {
            if (hand == EnumHand.MAIN_HAND) {
                this.playSound(SoundEvents.ENTITY_VILLAGER_NO, this.getSoundVolume(), this.getSoundPitch());
                player.addStat(StatList.TALKED_TO_VILLAGER);
            }
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "processInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;displayVillagerTradeGui(Lnet/minecraft/entity/IMerchant;)V",
            shift = At.Shift.AFTER))
    private void sisyphus$sendMerchantInfo(EntityPlayer player, EnumHand hand, CallbackInfoReturnable<Boolean> cir) {
        if (player instanceof EntityPlayerMP) {
            VillagerLevels.sendInfo((EntityPlayerMP) player, (EntityVillager) (Object) this);
        }
    }

    // Before the trade screen opens, so the offers it gets already carry this player's prices
    @Inject(method = "setCustomer", at = @At("HEAD"))
    private void sisyphus$setCustomer(EntityPlayer player, CallbackInfo ci) {
        if (VillagerLevels.enabled() && !this.world.isRemote) {
            VillagerReputation.updatePrices((EntityVillager) (Object) this, player);
        }
    }

    // Spawn eggs and breeding make unemployed villagers
    @Redirect(method = "finalizeMobSpawn", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/fml/common/registry/VillagerRegistry;setRandomProfession(Lnet/minecraft/entity/passive/EntityVillager;Ljava/util/Random;)V",
            remap = false))
    private void sisyphus$spawnUnemployed(EntityVillager villager, Random rand) {
        if (VillagerLevels.enabled() && VillagerLevels.UNEMPLOYED != null) {
            villager.setProfession(VillagerLevels.UNEMPLOYED);
        } else {
            VillagerRegistry.setRandomProfession(villager, rand);
        }
    }
}
