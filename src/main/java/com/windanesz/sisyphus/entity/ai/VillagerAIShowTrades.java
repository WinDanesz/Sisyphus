package com.windanesz.sisyphus.entity.ai;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class VillagerAIShowTrades extends EntityAIBase {

    private static final int MAX_LOOK_TIME = 900;
    private static final int STARTING_LOOK_TIME = 40;
    private static final int CYCLE_TIME = 40;
    // Vanilla's interaction range of 4 blocks, checked as 17 squared
    private static final double RANGE_SQ = 17.0D;

    private final EntityVillager villager;
    private final List<ItemStack> displayItems = new ArrayList<>();
    @Nullable
    private EntityPlayer player;
    @Nullable
    private ItemStack playerItem;
    private int cycleCounter;
    private int displayIndex;
    private int lookTime;

    public VillagerAIShowTrades(EntityVillager villager) {
        this.villager = villager;
        this.setMutexBits(2);
    }

    public static void addTo(EntityVillager villager) {
        for (EntityAITasks.EntityAITaskEntry entry : villager.tasks.taskEntries) {
            if (entry.action instanceof VillagerAIShowTrades) {
                return;
            }
        }
        villager.tasks.addTask(8, new VillagerAIShowTrades(villager));
    }

    @Override
    public boolean shouldExecute() {
        if (this.villager.isChild() || this.villager.isTrading() || !this.villager.isEntityAlive()) {
            return false;
        }
        EntityPlayer nearest = this.villager.world.getClosestPlayerToEntity(this.villager, 4.0D);
        if (nearest == null || nearest.isSpectator() || this.villager.getDistanceSq(nearest) > RANGE_SQ || !this.villager.canEntityBeSeen(nearest)) {
            return false;
        }
        this.player = nearest;
        return !this.matchingResults(nearest.getHeldItemMainhand()).isEmpty();
    }

    @Override
    public boolean shouldContinueExecuting() {
        return this.player != null && this.player.isEntityAlive() && !this.villager.isChild() && !this.villager.isTrading()
                && this.villager.getDistanceSq(this.player) <= RANGE_SQ && this.lookTime > 0;
    }

    @Override
    public void startExecuting() {
        this.cycleCounter = 0;
        this.displayIndex = 0;
        this.lookTime = STARTING_LOOK_TIME;
        this.playerItem = null;
        this.displayItems.clear();
    }

    @Override
    public void updateTask() {
        if (this.player == null) {
            return;
        }
        this.villager.getLookHelper().setLookPositionWithEntity(this.player, 10.0F, (float) this.villager.getVerticalFaceSpeed());
        ItemStack held = this.player.getHeldItemMainhand();
        if (this.playerItem == null || !ItemStack.areItemsEqual(this.playerItem, held)) {
            this.playerItem = held.copy();
            this.displayItems.clear();
            if (!held.isEmpty()) {
                this.displayItems.addAll(this.matchingResults(held));
                if (!this.displayItems.isEmpty()) {
                    this.lookTime = MAX_LOOK_TIME;
                    this.displayIndex = 0;
                    this.display(this.displayItems.get(0));
                }
            }
        }
        if (this.displayItems.isEmpty()) {
            this.clear();
            this.lookTime = Math.min(this.lookTime, STARTING_LOOK_TIME);
        } else if (this.displayItems.size() >= 2 && ++this.cycleCounter >= CYCLE_TIME) {
            this.cycleCounter = 0;
            this.displayIndex = (this.displayIndex + 1) % this.displayItems.size();
            this.display(this.displayItems.get(this.displayIndex));
        }
        this.lookTime--;
    }

    @Override
    public void resetTask() {
        this.clear();
        this.player = null;
        this.playerItem = null;
        this.displayItems.clear();
    }

    private List<ItemStack> matchingResults(ItemStack held) {
        List<ItemStack> results = new ArrayList<>();
        MerchantRecipeList offers = held.isEmpty() ? null : this.villager.getRecipes(this.player);
        if (offers != null) {
            for (MerchantRecipe offer : offers) {
                if (!offer.isRecipeDisabled() && (ItemStack.areItemsEqual(held, offer.getItemToBuy()) || ItemStack.areItemsEqual(held, offer.getSecondItemToBuy()))) {
                    results.add(offer.getItemToSell().copy());
                }
            }
        }
        return results;
    }

    private void display(ItemStack stack) {
        this.villager.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, stack);
        this.villager.setDropChance(EntityEquipmentSlot.MAINHAND, 0.0F);
    }

    private void clear() {
        if (!this.villager.getHeldItemMainhand().isEmpty()) {
            this.villager.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, ItemStack.EMPTY);
            this.villager.setDropChance(EntityEquipmentSlot.MAINHAND, 0.085F);
        }
    }
}
