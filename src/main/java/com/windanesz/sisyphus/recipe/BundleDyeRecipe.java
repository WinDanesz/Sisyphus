package com.windanesz.sisyphus.recipe;

import com.windanesz.sisyphus.item.ItemBundle;
import com.windanesz.sisyphus.item.ItemFlowerDye;
import com.windanesz.sisyphus.registry.ModItems;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.NonNullList;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistryEntry;

import javax.annotation.Nullable;

public class BundleDyeRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {

    @Nullable
    private static ItemStack craft(InventoryCrafting inv) {
        ItemStack bundle = ItemStack.EMPTY;
        EnumDyeColor dye = null;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (ItemBundle.isBundle(stack) && bundle.isEmpty()) {
                bundle = stack;
            } else if (dye == null && ItemFlowerDye.colorOf(stack) != null) {
                dye = ItemFlowerDye.colorOf(stack);
            } else {
                return null;
            }
        }
        if (bundle.isEmpty() || dye == null) {
            return null;
        }
        Item dyed = ModItems.getOrNull(ModItems.bundleNames()[dye.getMetadata() + 1]);
        // Like vanilla's transmute recipe, dyeing a bundle its own colour isn't a recipe
        if (dyed == null || dyed == bundle.getItem()) {
            return null;
        }
        ItemStack result = new ItemStack(dyed);
        if (bundle.getTagCompound() != null) {
            result.setTagCompound(bundle.getTagCompound().copy());
        }
        return result;
    }

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        return craft(inv) != null;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        ItemStack result = craft(inv);
        return result == null ? ItemStack.EMPTY : result;
    }

    @Override
    public boolean canFit(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return ItemStack.EMPTY;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(InventoryCrafting inv) {
        return NonNullList.withSize(inv.getSizeInventory(), ItemStack.EMPTY);
    }

    @Override
    public boolean isDynamic() {
        return true;
    }
}
