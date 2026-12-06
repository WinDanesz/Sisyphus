package com.windanesz.sisyphus.integration.jei;

import com.windanesz.sisyphus.SisyphusBackport;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IDrawableStatic;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

final class TradingCategory implements IRecipeCategory<TradingRecipe> {

    private static final ResourceLocation FURNACE = new ResourceLocation("textures/gui/container/furnace.png");

    private final String id;
    private final IDrawable background;
    private final IDrawableStatic slot;
    private final IDrawableStatic arrow;

    TradingCategory(IGuiHelper helper, String job) {
        this.id = uid(job);
        this.background = helper.createBlankDrawable(104, 36);
        this.slot = helper.getSlotDrawable();
        this.arrow = helper.createDrawable(FURNACE, 79, 34, 24, 17);
    }

    static String uid(String job) {
        return SisyphusBackport.MODID + ":trading_" + job;
    }

    @Override
    public String getUid() {
        return this.id;
    }

    @Override
    public String getTitle() {
        return I18n.format("jei.sisyphus.category." + this.id.substring(this.id.indexOf(':') + 1));
    }

    @Override
    public String getModName() {
        return SisyphusBackport.NAME;
    }

    @Override
    public IDrawable getBackground() {
        return this.background;
    }

    @Override
    public void drawExtras(Minecraft minecraft) {
        this.arrow.draw(minecraft, 54, 5);
    }

    @Override
    public void setRecipe(IRecipeLayout layout, TradingRecipe recipe, IIngredients ingredients) {
        IGuiItemStackGroup stacks = layout.getItemStacks();
        stacks.init(0, true, 0, 4);
        stacks.setBackground(0, this.slot);
        int output = 1;
        if (recipe.hasSecondCost()) {
            stacks.init(1, true, 26, 4);
            stacks.setBackground(1, this.slot);
            output = 2;
        }
        stacks.init(output, false, 86, 4);
        stacks.setBackground(output, this.slot);
        stacks.set(ingredients);
        stacks.addTooltipCallback((index, input, stack, tooltip) -> {
            if (!input) {
                recipe.addTooltip(stack, tooltip);
            }
        });
    }
}
