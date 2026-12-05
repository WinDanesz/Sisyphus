package com.windanesz.sisyphus.client;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.item.ItemBundle;
import com.windanesz.sisyphus.packet.ModPacketHandler;
import com.windanesz.sisyphus.packet.PacketBundleSelect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiContainerEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.math.Fraction;
import org.lwjgl.input.Mouse;

import javax.annotation.Nullable;
import java.util.List;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = SisyphusBackport.MODID)
public final class BundleEventHandler {

    private static final int WIDTH = 96;
    private static final int SLOT = 24;
    private static final int BAR_HEIGHT = 13;
    // Marks the line that reserves the tooltip's space; colour codes, so it draws nothing. JEI puts its own colour code in front
    private static final String MARKER = "§0§1§2§r";
    private static final String TEXTURES = SisyphusBackport.MODID + ":textures/gui/container/bundle/";
    private static final ResourceLocation BAR_BORDER = new ResourceLocation(TEXTURES + "bundle_progressbar_border.png");
    private static final ResourceLocation BAR_FILL = new ResourceLocation(TEXTURES + "bundle_progressbar_fill.png");
    private static final ResourceLocation BAR_FULL = new ResourceLocation(TEXTURES + "bundle_progressbar_full.png");
    private static final ResourceLocation SLOT_BACKGROUND = new ResourceLocation(TEXTURES + "slot_background.png");
    private static final ResourceLocation SLOT_HIGHLIGHT_BACK = new ResourceLocation(TEXTURES + "slot_highlight_back.png");
    private static final ResourceLocation SLOT_HIGHLIGHT_FRONT = new ResourceLocation(TEXTURES + "slot_highlight_front.png");

    @Nullable
    private static GuiContainer hoveredGui;
    @Nullable
    private static Slot hoveredSlot;

    private BundleEventHandler() {
    }

    private static String frontSprite(Item bundle) {
        ResourceLocation name = bundle.getRegistryName();
        return name.getNamespace() + ":items/" + name.getPath() + "_open_front";
    }

    @SubscribeEvent
    public static void onStitch(TextureStitchEvent.Pre event) {
        for (Item item : Item.REGISTRY) {
            if (item instanceof ItemBundle) {
                event.getMap().registerSprite(new ResourceLocation(frontSprite(item)));
            }
        }
    }

    private static List<String> description(FontRenderer font) {
        return font.listFormattedStringToWidth(I18n.format("item.sisyphus:bundle.empty.description"), WIDTH);
    }

    private static int contentHeight(List<ItemStack> items, FontRenderer font) {
        int top = items.isEmpty() ? description(font).size() * font.FONT_HEIGHT : rows(items.size()) * SLOT;
        return top + BAR_HEIGHT + 8;
    }

    private static int rows(int size) {
        return (Math.min(ItemBundle.MAX_SHOWN_ITEMS, size) + 3) / 4;
    }

    // Tooltips can't hold pictures in 1.12, so blank lines make the room and the contents are drawn over them
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(ItemTooltipEvent event) {
        if (!ItemBundle.isBundle(event.getItemStack())) {
            return;
        }
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        int lines = (contentHeight(ItemBundle.getContents(event.getItemStack()), font) + 2 + 9) / 10;
        StringBuilder padding = new StringBuilder(MARKER);
        while (font.getStringWidth(padding.toString()) < WIDTH) {
            padding.append(' ');
        }
        List<String> tooltip = event.getToolTip();
        tooltip.add(padding.toString());
        for (int i = 1; i < lines; i++) {
            tooltip.add("");
        }
    }

    @SubscribeEvent
    public static void onTooltipText(RenderTooltipEvent.PostText event) {
        ItemStack bundle = event.getStack();
        if (!ItemBundle.isBundle(bundle)) {
            return;
        }
        List<String> lines = event.getLines();
        int line = -1;
        for (int i = 0; i < lines.size() && line < 0; i++) {
            if (lines.get(i).contains(MARKER)) {
                line = i;
            }
        }
        if (line < 0) {
            return;
        }
        int x = event.getX() + (event.getWidth() - WIDTH) / 2;
        int y = event.getY() + line * 10 + (line > 0 ? 2 : 0);
        FontRenderer font = event.getFontRenderer();
        List<ItemStack> items = ItemBundle.getContents(bundle);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        if (items.isEmpty()) {
            List<String> description = description(font);
            for (int i = 0; i < description.size(); i++) {
                font.drawString(description.get(i), x, y + i * font.FONT_HEIGHT, 0xAAAAAA);
            }
            drawBar(x, y + description.size() * font.FONT_HEIGHT + 4, Fraction.ZERO, font);
        } else {
            drawGrid(bundle, items, x, y, font);
            drawSelectedName(bundle, items, event.getX() + event.getWidth() / 2 - 12, event.getY() - 15, font);
            drawBar(x, y + rows(items.size()) * SLOT + 4, ItemBundle.contentsWeight(items), font);
        }
    }

    // The newest item is top left; with more than twelve, the bottom right cell counts the rest
    private static void drawGrid(ItemStack bundle, List<ItemStack> items, int x, int y, FontRenderer font) {
        int rows = rows(items.size());
        boolean overflowing = items.size() > ItemBundle.MAX_SHOWN_ITEMS;
        List<ItemStack> shown = items.subList(0, Math.min(items.size(), ItemBundle.shownCount(items.size())));
        int selected = ItemBundle.getSelectedIndex(bundle);
        int slotNumber = 1;
        for (int row = 1; row <= rows; row++) {
            for (int column = 1; column <= 4; column++) {
                int drawX = x + WIDTH - column * SLOT;
                int drawY = y + rows * SLOT - row * SLOT;
                if (overflowing && column * row == 1) {
                    int hidden = 0;
                    for (ItemStack item : items.subList(shown.size(), items.size())) {
                        hidden += item.getCount();
                    }
                    String count = "+" + hidden;
                    font.drawStringWithShadow(count, drawX + 12 - font.getStringWidth(count) / 2, drawY + 10, 0xFFFFFF);
                } else if (shown.size() >= slotNumber) {
                    int index = shown.size() - slotNumber;
                    drawSlot(shown.get(index), index == selected, drawX, drawY, font);
                    slotNumber++;
                }
            }
        }
    }

    private static void drawSlot(ItemStack item, boolean highlighted, int x, int y, FontRenderer font) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.getTextureManager().bindTexture(highlighted ? SLOT_HIGHLIGHT_BACK : SLOT_BACKGROUND);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, SLOT, SLOT, SLOT, SLOT);
        RenderItem renderItem = mc.getRenderItem();
        float zLevel = renderItem.zLevel;
        // Over the tooltip's background, which is drawn at 300
        renderItem.zLevel = 300.0F;
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        renderItem.renderItemAndEffectIntoGUI(item, x + 4, y + 4);
        renderItem.renderItemOverlays(font, item, x + 4, y + 4);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableDepth();
        renderItem.zLevel = zLevel;
        if (highlighted) {
            GlStateManager.enableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            mc.getTextureManager().bindTexture(SLOT_HIGHLIGHT_FRONT);
            Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, SLOT, SLOT, SLOT, SLOT);
        }
    }

    private static void drawSelectedName(ItemStack bundle, List<ItemStack> items, int centre, int y, FontRenderer font) {
        int selected = ItemBundle.getSelectedIndex(bundle);
        if (selected < 0 || selected >= items.size()) {
            return;
        }
        ItemStack item = items.get(selected);
        String name = item.getRarity().color + item.getDisplayName();
        int width = font.getStringWidth(name);
        int x = centre - width / 2;
        int background = 0xF0100010;
        int borderStart = 0x505000FF;
        int borderEnd = (borderStart & 0xFEFEFE) >> 1 | borderStart & 0xFF000000;
        GuiUtils.drawGradientRect(300, x - 3, y - 4, x + width + 3, y - 3, background, background);
        GuiUtils.drawGradientRect(300, x - 3, y + 11, x + width + 3, y + 12, background, background);
        GuiUtils.drawGradientRect(300, x - 3, y - 3, x + width + 3, y + 11, background, background);
        GuiUtils.drawGradientRect(300, x - 4, y - 3, x - 3, y + 11, background, background);
        GuiUtils.drawGradientRect(300, x + width + 3, y - 3, x + width + 4, y + 11, background, background);
        GuiUtils.drawGradientRect(300, x - 3, y - 2, x - 2, y + 10, borderStart, borderEnd);
        GuiUtils.drawGradientRect(300, x + width + 2, y - 2, x + width + 3, y + 10, borderStart, borderEnd);
        GuiUtils.drawGradientRect(300, x - 3, y - 3, x + width + 3, y - 2, borderStart, borderStart);
        GuiUtils.drawGradientRect(300, x - 3, y + 10, x + width + 3, y + 11, borderEnd, borderEnd);
        font.drawStringWithShadow(name, x, y, 0xFFFFFF);
    }

    private static void drawBar(int x, int y, Fraction weight, FontRenderer font) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean full = weight.compareTo(Fraction.ONE) >= 0;
        int fill = Math.max(0, Math.min(weight.multiplyBy(Fraction.getFraction(WIDTH - 2, 1)).intValue(), WIDTH - 2));
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(full ? BAR_FULL : BAR_FILL);
        drawNineSlice(x + 1, y, fill, BAR_HEIGHT, 6, 2);
        mc.getTextureManager().bindTexture(BAR_BORDER);
        drawNineSlice(x, y, WIDTH, BAR_HEIGHT, 12, 2);
        String text = weight.compareTo(Fraction.ZERO) == 0 ? I18n.format("item.sisyphus:bundle.empty")
                : full ? I18n.format("item.sisyphus:bundle.full") : null;
        if (text != null) {
            font.drawStringWithShadow(text, x + WIDTH / 2 - font.getStringWidth(text) / 2, y + 3, 0xFFFFFF);
        }
    }

    // Vanilla's GUI sprites scale with nine-slice metadata, which 1.12 doesn't read
    private static void drawNineSlice(int x, int y, int width, int height, int size, int border) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int left = Math.min(border, width / 2);
        int right = Math.min(border, width - left);
        int top = Math.min(border, height / 2);
        int bottom = Math.min(border, height - top);
        int[] xs = {x, x + left, x + width - right};
        int[] widths = {left, width - left - right, right};
        int[] us = {0, border, size - right};
        int[] uWidths = {left, size - 2 * border, right};
        int[] ys = {y, y + top, y + height - bottom};
        int[] heights = {top, height - top - bottom, bottom};
        int[] vs = {0, border, size - bottom};
        int[] vHeights = {top, size - 2 * border, bottom};
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                if (widths[i] > 0 && heights[j] > 0) {
                    Gui.drawScaledCustomSizeModalRect(xs[i], ys[j], us[i], vs[j], uWidths[i], vHeights[j], widths[i], heights[j], size, size);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onMouseInput(GuiScreenEvent.MouseInputEvent.Pre event) {
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0 || !(event.getGui() instanceof GuiContainer)) {
            return;
        }
        GuiContainer gui = (GuiContainer) event.getGui();
        Slot slot = gui.getSlotUnderMouse();
        if (slot == null || !ItemBundle.isBundle(slot.getStack())) {
            return;
        }
        ItemStack bundle = slot.getStack();
        int shown = ItemBundle.shownCount(ItemBundle.getContents(bundle).size());
        if (shown == 0) {
            return;
        }
        int selected = ItemBundle.getSelectedIndex(bundle);
        int next = Math.max(-1, selected - Integer.signum(wheel));
        next = (next % shown + shown) % shown;
        if (next != selected) {
            select(gui, slot, next);
        }
        event.setCanceled(true);
    }

    // The creative screen's slots don't match the server's, and it sends whole stacks back anyway
    private static void select(GuiContainer gui, Slot slot, int index) {
        ItemBundle.toggleSelected(slot.getStack(), index);
        if (!(gui instanceof GuiContainerCreative)) {
            ModPacketHandler.net.sendToServer(new PacketBundleSelect.Message(gui.inventorySlots.windowId, slot.slotNumber, index));
        }
    }

    @SubscribeEvent
    public static void onDrawForeground(GuiContainerEvent.DrawForeground event) {
        GuiContainer gui = event.getGuiContainer();
        Slot slot = gui.getSlotUnderMouse();
        if (hoveredGui == gui && hoveredSlot != null && hoveredSlot != slot && ItemBundle.isBundle(hoveredSlot.getStack())
                && ItemBundle.getSelectedIndex(hoveredSlot.getStack()) >= 0) {
            select(gui, hoveredSlot, -1);
        }
        hoveredGui = gui;
        hoveredSlot = slot;
        if (slot != null && ItemBundle.isBundle(slot.getStack())) {
            drawSelectedInside(slot);
        }
    }

    // Between the open bundle's back, drawn as its model, and its front
    private static void drawSelectedInside(Slot slot) {
        ItemStack bundle = slot.getStack();
        List<ItemStack> items = ItemBundle.getContents(bundle);
        int selected = ItemBundle.getSelectedIndex(bundle);
        if (selected < 0 || selected >= items.size()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        RenderItem renderItem = mc.getRenderItem();
        float zLevel = renderItem.zLevel;
        renderItem.zLevel = 120.0F;
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        renderItem.renderItemAndEffectIntoGUI(items.get(selected), slot.xPos, slot.yPos);
        RenderHelper.disableStandardItemLighting();
        renderItem.zLevel = zLevel;

        TextureAtlasSprite front = mc.getTextureMapBlocks().getAtlasSprite(frontSprite(bundle.getItem()));
        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.enableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        double x = slot.xPos;
        double y = slot.yPos;
        double z = 300.0;
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(x, y + 16, z).tex(front.getMinU(), front.getMaxV()).endVertex();
        buffer.pos(x + 16, y + 16, z).tex(front.getMaxU(), front.getMaxV()).endVertex();
        buffer.pos(x + 16, y, z).tex(front.getMaxU(), front.getMinV()).endVertex();
        buffer.pos(x, y, z).tex(front.getMinU(), front.getMinV()).endVertex();
        Tessellator.getInstance().draw();
        GlStateManager.disableDepth();
    }
}
