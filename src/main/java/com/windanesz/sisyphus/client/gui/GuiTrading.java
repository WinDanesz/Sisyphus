package com.windanesz.sisyphus.client.gui;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.entity.living.VillagerLevels;
import com.windanesz.sisyphus.mixin.minecraft.client.AccessorGuiMerchant;
import com.windanesz.sisyphus.packet.ModPacketHandler;
import com.windanesz.sisyphus.packet.PacketSelectTrade;
import com.windanesz.sisyphus.packet.PacketTradeWildcards;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMerchant;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.World;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(value = Side.CLIENT, modid = SisyphusBackport.MODID)
public class GuiTrading extends GuiMerchant {

    public static final KeyBinding REPEAT_TRADE = new KeyBinding("key.sisyphus.repeat_trade", KeyConflictContext.GUI, Keyboard.KEY_R, "key.categories.inventory");

    private static final ResourceLocation BACKGROUND = texture("villager");
    private static final ResourceLocation TRADE_ARROW = texture("villager/trade_arrow");
    private static final ResourceLocation TRADE_ARROW_OUT_OF_STOCK = texture("villager/trade_arrow_out_of_stock");
    private static final ResourceLocation OUT_OF_STOCK = texture("villager/out_of_stock");
    private static final ResourceLocation SCROLLER = texture("villager/scroller");
    private static final ResourceLocation SCROLLER_DISABLED = texture("villager/scroller_disabled");
    private static final ResourceLocation DISCOUNT_STRIKETHROUGH = texture("villager/discount_strikethrough");
    private static final ResourceLocation EXPERIENCE_BAR_BACKGROUND = texture("villager/experience_bar_background");
    private static final ResourceLocation EXPERIENCE_BAR_CURRENT = texture("villager/experience_bar_current");
    private static final ResourceLocation EXPERIENCE_BAR_RESULT = texture("villager/experience_bar_result");

    // Clear of GuiMerchant's next and previous button ids, which other mods may listen for
    private static final int FIRST_ROW_ID = 100;
    private static final int VISIBLE_ROWS = 7;
    private static final int ROW_X = 5;
    private static final int ROW_Y = 18;
    private static final int ROW_WIDTH = 88;
    private static final int ROW_HEIGHT = 20;
    private static final int ROW_RESULT_X = 68;
    private static final int SCROLLER_X = 94;
    private static final int SCROLLER_HEIGHT = 27;
    private static final int SCROLL_BAR_HEIGHT = 139;
    private static final int LABEL_COLOR = 0x404040;

    // Arrives before the screen opens
    private static int wildcardWindowId = -1;
    private static byte[] wildcards = new byte[0];

    private final Map<Item, List<ItemStack>> variants = new HashMap<>();
    private int selectedIndex;
    private boolean hasSelectedTrade;
    private int scrollOff;
    private boolean draggingScroller;

    private int level;
    private int xp;
    private boolean showProgressBar;
    private boolean canRestock;
    private int[] baseCounts = new int[0];
    private int[] offerXp = new int[0];

    public GuiTrading(InventoryPlayer playerInventory, IMerchant merchant, World world) {
        super(playerInventory, merchant, world);
        this.xSize = 276;
        this.ySize = 166;
        moveSlot(0, 136, 37);
        moveSlot(1, 162, 37);
        moveSlot(2, 220, 37);
        for (int i = 3; i < this.inventorySlots.inventorySlots.size(); i++) {
            int index = i - 3;
            moveSlot(i, 108 + (index % 9) * 18, index < 27 ? 84 + (index / 9) * 18 : 142);
        }
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(SisyphusBackport.MODID, "textures/gui/container/" + name + ".png");
    }

    private void moveSlot(int index, int x, int y) {
        Slot slot = this.inventorySlots.inventorySlots.get(index);
        slot.xPos = x;
        slot.yPos = y;
    }

    public static void setWildcards(int windowId, byte[] flags) {
        wildcardWindowId = windowId;
        wildcards = flags;
    }

    // A price that takes any metadata cycles through the item's variants, as JEI shows them
    private ItemStack shownCost(ItemStack cost, int index, int flag) {
        if (this.inventorySlots.windowId != wildcardWindowId || index >= wildcards.length || (wildcards[index] & flag) == 0) {
            return cost;
        }
        List<ItemStack> list = this.variants.computeIfAbsent(cost.getItem(), PacketTradeWildcards::variants);
        if (list.size() < 2) {
            return cost;
        }
        ItemStack shown = list.get((int) (Minecraft.getSystemTime() / 1000L % list.size())).copy();
        shown.setCount(cost.getCount());
        return shown;
    }

    public void setMerchantInfo(int level, int xp, boolean showProgressBar, boolean canRestock, int[] baseCounts, int[] offerXp) {
        this.level = level;
        this.xp = xp;
        this.showProgressBar = showProgressBar;
        this.canRestock = canRestock;
        this.baseCounts = baseCounts;
        this.offerXp = offerXp;
    }

    @Nullable
    private MerchantRecipeList recipes() {
        return this.getMerchant().getRecipes(this.mc.player);
    }

    private int offerCount() {
        MerchantRecipeList recipes = this.recipes();
        return recipes == null ? 0 : recipes.size();
    }

    @Override
    public void initGui() {
        super.initGui();
        this.buttonList.clear();
        for (int i = 0; i < VISIBLE_ROWS; i++) {
            this.addButton(new GuiButton(FIRST_ROW_ID + i, this.guiLeft + ROW_X, this.guiTop + ROW_Y + i * ROW_HEIGHT, ROW_WIDTH, ROW_HEIGHT, ""));
        }
        this.updateRows();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.updateRows();
    }

    private void updateRows() {
        int count = this.offerCount();
        this.scrollOff = MathHelper.clamp(this.scrollOff, 0, Math.max(0, count - VISIBLE_ROWS));
        if (this.selectedIndex >= count) {
            this.selectedIndex = 0;
        }
        for (GuiButton button : this.buttonList) {
            if (isRow(button)) {
                button.visible = this.rowIndex(button) < count;
            }
        }
    }

    private static boolean isRow(GuiButton button) {
        return button.id >= FIRST_ROW_ID && button.id < FIRST_ROW_ID + VISIBLE_ROWS;
    }

    private int rowIndex(GuiButton button) {
        return this.scrollOff + button.id - FIRST_ROW_ID;
    }

    private void selectTrade(int index) {
        this.selectedIndex = index;
        ((AccessorGuiMerchant) this).sisyphus$setSelectedMerchantRecipe(index);
        this.hasSelectedTrade = true;
        ContainerMerchant container = (ContainerMerchant) this.inventorySlots;
        container.setCurrentRecipeIndex(index);
        PacketSelectTrade.moveItems(container, this.mc.player, index);
        ModPacketHandler.net.sendToServer(new PacketSelectTrade.Message(index));
    }

    private boolean tryRepeatTrade() {
        if (!this.hasSelectedTrade) {
            return false;
        }
        this.mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        this.selectTrade(this.selectedIndex);
        return true;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (isRow(button) && this.rowIndex(button) < this.offerCount()) {
            this.selectTrade(this.rowIndex(button));
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (REPEAT_TRADE.isActiveAndMatches(keyCode) && this.tryRepeatTrade()) {
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        // A key binding on a mouse button stores the button as a negative key code
        if (REPEAT_TRADE.isActiveAndMatches(mouseButton - 100) && this.tryRepeatTrade()) {
            return;
        }
        int scrollerLeft = this.guiLeft + SCROLLER_X;
        int barTop = this.guiTop + ROW_Y;
        if (mouseButton == 0 && this.offerCount() > VISIBLE_ROWS && mouseX >= scrollerLeft && mouseX < scrollerLeft + 6
                && mouseY >= barTop && mouseY < barTop + SCROLL_BAR_HEIGHT) {
            this.draggingScroller = true;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (this.draggingScroller) {
            int maxOff = this.offerCount() - VISIBLE_ROWS;
            float position = (mouseY - this.guiTop - ROW_Y - SCROLLER_HEIGHT / 2.0F) / (SCROLL_BAR_HEIGHT - SCROLLER_HEIGHT);
            this.scrollOff = MathHelper.clamp((int) (position * maxOff + 0.5F), 0, Math.max(0, maxOff));
            this.updateRows();
            return;
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        this.draggingScroller = false;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        int maxOff = this.offerCount() - VISIBLE_ROWS;
        if (wheel != 0 && maxOff > 0) {
            this.scrollOff = MathHelper.clamp(this.scrollOff - Integer.signum(wheel), 0, maxOff);
            this.updateRows();
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = this.getMerchant().getDisplayName().getUnformattedText();
        if (this.showProgressBar && this.level > 0 && this.level <= 5) {
            title = I18n.format("merchant.title", title, I18n.format("merchant.level." + this.level));
        }
        this.fontRenderer.drawString(title, 49 + this.xSize / 2 - this.fontRenderer.getStringWidth(title) / 2, 6, LABEL_COLOR);
        this.fontRenderer.drawString(I18n.format("container.inventory"), 107, this.ySize - 94, LABEL_COLOR);
        String trades = I18n.format("merchant.trades");
        this.fontRenderer.drawString(trades, 5 - this.fontRenderer.getStringWidth(trades) / 2 + 48, 6, LABEL_COLOR);

        MerchantRecipeList recipes = this.recipes();
        if (recipes == null) {
            return;
        }
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableDepth();
        for (GuiButton button : this.buttonList) {
            int index = this.rowIndex(button);
            if (isRow(button) && button.visible && index < recipes.size()) {
                this.drawRowItems(recipes.get(index), index, button.x - this.guiLeft, button.y - this.guiTop + 1);
            }
        }
        RenderHelper.disableStandardItemLighting();
    }

    // Public for other mods to find by name (Wizardry marks undiscovered spells): where the offer's result is drawn, in the same
    // coordinates as slot positions, or null while the offer is scrolled out of view
    @Nullable
    public int[] getOfferResultPosition(int index) {
        for (GuiButton button : this.buttonList) {
            if (isRow(button) && button.visible && this.rowIndex(button) == index) {
                return new int[]{button.x - this.guiLeft + ROW_RESULT_X, button.y - this.guiTop + 1};
            }
        }
        return null;
    }

    private void drawRowItems(MerchantRecipe recipe, int index, int x, int y) {
        ItemStack costA = this.shownCost(recipe.getItemToBuy(), index, PacketTradeWildcards.FIRST_COST);
        int baseCount = index < this.baseCounts.length ? this.baseCounts[index] : 0;
        this.itemRender.renderItemAndEffectIntoGUI(costA, x + 5, y);
        if (baseCount <= 0 || baseCount == costA.getCount()) {
            this.itemRender.renderItemOverlays(this.fontRenderer, costA, x + 5, y);
        } else {
            ItemStack base = costA.copy();
            base.setCount(baseCount);
            this.itemRender.renderItemOverlayIntoGUI(this.fontRenderer, base, x + 5, y, baseCount == 1 ? "1" : null);
            this.itemRender.renderItemOverlayIntoGUI(this.fontRenderer, costA, x + 5 + 14, y, costA.getCount() == 1 ? "1" : null);
            this.drawSprite(DISCOUNT_STRIKETHROUGH, x + 5 + 7, y + 12, 9, 2, 300);
        }
        if (recipe.hasSecondItemToBuy()) {
            ItemStack costB = this.shownCost(recipe.getSecondItemToBuy(), index, PacketTradeWildcards.SECOND_COST);
            this.itemRender.renderItemAndEffectIntoGUI(costB, x + 35, y);
            this.itemRender.renderItemOverlays(this.fontRenderer, costB, x + 35, y);
        }
        this.drawSprite(recipe.isRecipeDisabled() ? TRADE_ARROW_OUT_OF_STOCK : TRADE_ARROW, x + 55, y + 3, 10, 9, 0);
        this.itemRender.renderItemAndEffectIntoGUI(recipe.getItemToSell(), x + ROW_RESULT_X, y);
        this.itemRender.renderItemOverlays(this.fontRenderer, recipe.getItemToSell(), x + ROW_RESULT_X, y);
    }

    private void drawSprite(ResourceLocation sprite, int x, int y, int width, int height, float z) {
        GlStateManager.disableLighting();
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, 0.0F, z);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(sprite);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, width, height, width, height);
        GlStateManager.popMatrix();
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(BACKGROUND);
        drawModalRectWithCustomSizedTexture(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize, 512, 256);

        int count = this.offerCount();
        int maxOff = count - VISIBLE_ROWS;
        if (maxOff > 0) {
            int offset = Math.min(SCROLL_BAR_HEIGHT - SCROLLER_HEIGHT, (SCROLL_BAR_HEIGHT - SCROLLER_HEIGHT) * this.scrollOff / maxOff);
            this.drawSprite(SCROLLER, this.guiLeft + SCROLLER_X, this.guiTop + ROW_Y + offset, 6, SCROLLER_HEIGHT, 0);
        } else {
            this.drawSprite(SCROLLER_DISABLED, this.guiLeft + SCROLLER_X, this.guiTop + ROW_Y, 6, SCROLLER_HEIGHT, 0);
        }

        MerchantRecipeList recipes = this.recipes();
        if (recipes != null && this.selectedIndex < recipes.size() && recipes.get(this.selectedIndex).isRecipeDisabled()) {
            this.drawSprite(OUT_OF_STOCK, this.guiLeft + 83 + 99, this.guiTop + 35, 28, 21, 0);
        }
        if (this.showProgressBar && this.level < 5 && count > 0) {
            this.drawProgressBar();
        }
    }

    private void drawProgressBar() {
        int left = this.guiLeft + 136;
        int top = this.guiTop + 16;
        this.drawSprite(EXPERIENCE_BAR_BACKGROUND, left, top, 102, 5, 0);
        int minXp = VillagerLevels.LEVEL_XP[this.level - 1];
        if (this.xp < minXp) {
            return;
        }
        float multiplier = 102.0F / (VillagerLevels.LEVEL_XP[this.level] - minXp);
        int width = Math.min(MathHelper.floor(multiplier * (this.xp - minXp)), 102);
        this.drawBarPart(EXPERIENCE_BAR_CURRENT, left, top, 0, width);
        int futureXp = this.futureXp();
        if (futureXp > 0) {
            this.drawBarPart(EXPERIENCE_BAR_RESULT, left, top, width, Math.min(MathHelper.floor(futureXp * multiplier), 102 - width));
        }
    }

    private void drawBarPart(ResourceLocation sprite, int left, int top, int from, int width) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(sprite);
        drawModalRectWithCustomSizedTexture(left + from, top, from, 0, width, 5, 102, 5);
    }

    private int futureXp() {
        MerchantRecipe current = ((ContainerMerchant) this.inventorySlots).getMerchantInventory().getCurrentRecipe();
        MerchantRecipeList recipes = this.recipes();
        if (current == null || recipes == null) {
            return 0;
        }
        int index = recipes.indexOf(current);
        return index >= 0 && index < this.offerXp.length ? this.offerXp[index] : 0;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        MerchantRecipeList recipes = this.recipes();
        if (recipes == null || recipes.isEmpty()) {
            return;
        }
        if (this.selectedIndex < recipes.size() && recipes.get(this.selectedIndex).isRecipeDisabled()
                && this.isPointInRegion(186, 35, 22, 21, mouseX, mouseY)) {
            this.drawHoveringText(this.canRestock ? I18n.format("merchant.sisyphus.restock") : I18n.format("merchant.deprecated"), mouseX, mouseY);
            return;
        }
        for (GuiButton button : this.buttonList) {
            int index = this.rowIndex(button);
            if (isRow(button) && button.visible && button.isMouseOver() && index < recipes.size()) {
                MerchantRecipe recipe = recipes.get(index);
                if (mouseX < button.x + 20) {
                    this.renderToolTip(this.shownCost(recipe.getItemToBuy(), index, PacketTradeWildcards.FIRST_COST), mouseX, mouseY);
                } else if (mouseX < button.x + 50 && mouseX > button.x + 30) {
                    if (recipe.hasSecondItemToBuy()) {
                        this.renderToolTip(this.shownCost(recipe.getSecondItemToBuy(), index, PacketTradeWildcards.SECOND_COST), mouseX, mouseY);
                    }
                } else if (mouseX > button.x + 65) {
                    this.renderToolTip(recipe.getItemToSell(), mouseX, mouseY);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onGuiOpen(GuiOpenEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (Settings.gameplay.villagers.enableTradingScreen && event.getGui() != null && event.getGui().getClass() == GuiMerchant.class
                && mc.player != null) {
            event.setGui(new GuiTrading(mc.player.inventory, ((GuiMerchant) event.getGui()).getMerchant(), mc.world));
        }
    }
}
