package com.windanesz.sisyphus.integration.jei;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.windanesz.sisyphus.entity.living.TradeTables;
import com.windanesz.sisyphus.item.ItemLeatherHorseArmor;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.StringJoiner;

final class TradingRecipe implements IRecipeWrapper {

    private final List<List<ItemStack>> inputs = new ArrayList<>();
    private final List<ItemStack> outputs = new ArrayList<>();
    // The price range of each output, for trades whose price depends on what they give
    private final List<int[]> prices = new ArrayList<>();
    private final int level;
    private final TradeTables.Trade trade;
    @Nullable
    private String enchantLevels;
    private boolean randomDye;

    private TradingRecipe(TradeTables.Trade trade, int level) {
        this.trade = trade;
        this.level = level;
    }

    // Null where the villager would never make the trade, such as when an item's toggle is off
    @Nullable
    static TradingRecipe of(TradeTables.Trade trade, int level) {
        ItemStack costA = trade.wants.create();
        ItemStack costB = trade.additionalWants == null ? ItemStack.EMPTY : trade.additionalWants.create();
        ItemStack result = trade.gives.create();
        if (costA == null || costB == null || result == null) {
            return null;
        }
        TradingRecipe recipe = new TradingRecipe(trade, level);
        int base = costA.getCount();
        List<ItemStack> firstCost = new ArrayList<>();
        JsonObject modifier = trade.modifier;
        if (modifier == null) {
            recipe.add(firstCost, costA, base, 0, 0, result);
        } else if (modifier.has("enchant_book")) {
            for (Enchantment enchantment : TradeTables.tradeableEnchantments()) {
                int factor = enchantment.isTreasureEnchantment() ? 2 : 1;
                for (int i = enchantment.getMinLevel(); i <= enchantment.getMaxLevel(); i++) {
                    recipe.add(firstCost, costA, base, TradeTables.bookCost(i, 0) * factor, TradeTables.bookCost(i, 4 + i * 10) * factor,
                            ItemEnchantedBook.getEnchantedItemStack(new EnchantmentData(enchantment, i)));
                }
            }
        } else if (modifier.has("enchant_with_levels")) {
            JsonArray range = modifier.getAsJsonArray("enchant_with_levels");
            int min = range.get(0).getAsInt();
            int max = range.get(1).getAsInt();
            recipe.enchantLevels = min + "-" + max;
            boolean addCost = modifier.has("add_cost") && modifier.get("add_cost").getAsBoolean();
            recipe.add(firstCost, costA, base, addCost ? min : 0, addCost ? max : 0, result);
        } else if (modifier.has("explorer_map")) {
            ItemStack map = new ItemStack(Items.FILLED_MAP);
            map.setTranslatableName(TradeTables.mapName(modifier.get("explorer_map").getAsString()));
            recipe.add(firstCost, costA, base, 0, 0, map);
        } else if (modifier.has("random_dyes") && result.getItem() instanceof ItemArmor) {
            recipe.randomDye = true;
            for (EnumDyeColor colour : EnumDyeColor.values()) {
                ItemStack dyed = result.copy();
                float[] rgb = colour.getColorComponentValues();
                ((ItemArmor) dyed.getItem()).setColor(dyed, ((int) (rgb[0] * 255.0F) << 16) + ((int) (rgb[1] * 255.0F) << 8) + (int) (rgb[2] * 255.0F));
                recipe.add(firstCost, costA, base, 0, 0, dyed);
            }
        } else if (modifier.has("random_dyes") && result.getItem() instanceof ItemLeatherHorseArmor) {
            recipe.randomDye = true;
            for (EnumDyeColor colour : EnumDyeColor.values()) {
                ItemStack dyed = result.copy();
                ItemLeatherHorseArmor.setDye(dyed, colour);
                recipe.add(firstCost, costA, base, 0, 0, dyed);
            }
        } else if (modifier.has("stew_effects")) {
            for (JsonElement effect : modifier.getAsJsonArray("stew_effects")) {
                ItemStack stew = TradeTables.withStewEffect(result.copy(), effect.getAsJsonArray());
                if (stew != null) {
                    recipe.add(firstCost, costA, base, 0, 0, stew);
                }
            }
        } else if (modifier.has("random_potion")) {
            for (PotionType potion : TradeTables.tradeablePotions()) {
                recipe.add(firstCost, costA, base, 0, 0, PotionUtils.addPotionToItemStack(result.copy(), potion));
            }
        }
        if (recipe.outputs.isEmpty()) {
            return null;
        }
        recipe.inputs.add(firstCost);
        if (!costB.isEmpty()) {
            recipe.inputs.add(Collections.singletonList(costB));
        }
        return recipe;
    }

    // As TradeTables does it: the extra cost is added to the first item, which never drops below one or above a stack
    private void add(List<ItemStack> firstCost, ItemStack costA, int base, int extraMin, int extraMax, ItemStack result) {
        int min = clamp(costA, base + extraMin);
        ItemStack cost = costA.copy();
        cost.setCount(min);
        firstCost.add(cost);
        this.outputs.add(result);
        this.prices.add(new int[]{min, clamp(costA, base + extraMax)});
    }

    private static int clamp(ItemStack stack, int count) {
        return Math.max(1, Math.min(stack.getMaxStackSize(), count));
    }

    boolean hasSecondCost() {
        return this.inputs.size() > 1;
    }

    void addTooltip(ItemStack shown, List<String> tooltip) {
        for (int i = 0; i < this.outputs.size(); i++) {
            int[] price = this.prices.get(i);
            if (price[0] != price[1] && ItemStack.areItemStacksEqual(this.outputs.get(i), shown)) {
                tooltip.add(I18n.format("jei.sisyphus.trade.price", price[0], price[1]));
                break;
            }
        }
        if (this.enchantLevels != null) {
            tooltip.add(I18n.format("jei.sisyphus.trade.enchanted", this.enchantLevels));
        }
        if (this.randomDye) {
            tooltip.add(I18n.format("jei.sisyphus.trade.random_dye"));
        }
        if (this.trade.types != null) {
            StringJoiner types = new StringJoiner(", ");
            for (String type : this.trade.types) {
                types.add(I18n.format("jei.sisyphus.villager_type." + type));
            }
            tooltip.add(I18n.format("jei.sisyphus.trade.types", types.toString()));
        }
        tooltip.add(I18n.format("jei.sisyphus.trade.max_uses", this.trade.maxUses));
        tooltip.add(I18n.format("jei.sisyphus.trade.xp", this.trade.xp));
    }

    @Override
    public void getIngredients(IIngredients ingredients) {
        ingredients.setInputLists(VanillaTypes.ITEM, this.inputs);
        ingredients.setOutputLists(VanillaTypes.ITEM, Collections.singletonList(this.outputs));
    }

    @Override
    public void drawInfo(Minecraft minecraft, int recipeWidth, int recipeHeight, int mouseX, int mouseY) {
        if (this.hasSecondCost()) {
            minecraft.fontRenderer.drawString("+", 20, 8, 0x808080);
        }
        String text = I18n.format("merchant.level." + this.level);
        minecraft.fontRenderer.drawString(text, (recipeWidth - minecraft.fontRenderer.getStringWidth(text)) / 2, recipeHeight - 10, 0x808080);
    }
}
