package com.windanesz.sisyphus.item;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.registry.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.BlockShulkerBox;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.EnumAction;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.stats.StatList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.math.Fraction;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public class ItemBundle extends Item {

    public static final int MAX_SHOWN_ITEMS = 12;
    public static final int USE_DURATION = 200;
    private static final Fraction BUNDLE_IN_BUNDLE_WEIGHT = Fraction.getFraction(1, 16);
    private static final int BAR_COLOR = 0x7087FF;
    private static final int FULL_BAR_COLOR = 0xFF5454;
    private static final String ITEMS = "Items";
    private static final String SELECTED = "SelectedItem";

    public ItemBundle() {
        this.setMaxStackSize(1);
        this.setCreativeTab(CreativeTabs.TOOLS);
        this.addPropertyOverride(new ResourceLocation(SisyphusBackport.MODID, "open"), new IItemPropertyGetter() {
            @SideOnly(Side.CLIENT)
            @Override
            public float apply(ItemStack stack, @Nullable World world, @Nullable EntityLivingBase entity) {
                return getSelectedIndex(stack) >= 0 ? 1.0F : 0.0F;
            }
        });
    }

    public static boolean isBundle(ItemStack stack) {
        return stack.getItem() instanceof ItemBundle;
    }

    /**
     * Newest first.
     */
    public static List<ItemStack> getContents(ItemStack bundle) {
        List<ItemStack> items = new ArrayList<>();
        NBTTagCompound tag = bundle.getTagCompound();
        if (tag != null) {
            NBTTagList list = tag.getTagList(ITEMS, Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < list.tagCount(); i++) {
                ItemStack stack = new ItemStack(list.getCompoundTagAt(i));
                if (!stack.isEmpty()) {
                    items.add(stack);
                }
            }
        }
        return items;
    }

    public static int getSelectedIndex(ItemStack bundle) {
        NBTTagCompound tag = bundle.getTagCompound();
        return tag != null && tag.hasKey(SELECTED) ? tag.getInteger(SELECTED) : -1;
    }

    // Selecting the selected index, or one out of range, clears the selection
    public static void toggleSelected(ItemStack bundle, int index) {
        int size = getContents(bundle).size();
        int selected = getSelectedIndex(bundle) != index && index >= 0 && index < size ? index : -1;
        write(bundle, null, selected);
    }

    // Removes the tag entirely when nothing is left, so an emptied bundle stacks and compares like a new one
    private static void write(ItemStack bundle, @Nullable List<ItemStack> items, int selected) {
        NBTTagCompound tag = bundle.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
        }
        if (items != null) {
            if (items.isEmpty()) {
                tag.removeTag(ITEMS);
            } else {
                NBTTagList list = new NBTTagList();
                for (ItemStack stack : items) {
                    list.appendTag(stack.writeToNBT(new NBTTagCompound()));
                }
                tag.setTag(ITEMS, list);
            }
        }
        if (selected >= 0) {
            tag.setInteger(SELECTED, selected);
        } else {
            tag.removeTag(SELECTED);
        }
        bundle.setTagCompound(tag.isEmpty() ? null : tag);
    }

    public static Fraction weightOf(ItemStack stack) {
        if (isBundle(stack)) {
            return BUNDLE_IN_BUNDLE_WEIGHT.add(contentsWeight(getContents(stack)));
        }
        return Fraction.getFraction(1, stack.getMaxStackSize());
    }

    public static Fraction contentsWeight(List<ItemStack> items) {
        Fraction weight = Fraction.ZERO;
        for (ItemStack stack : items) {
            weight = weight.add(weightOf(stack).multiplyBy(Fraction.getFraction(stack.getCount(), 1)));
        }
        return weight;
    }

    public static Fraction contentsWeight(ItemStack bundle) {
        return contentsWeight(getContents(bundle));
    }

    public static boolean canInsert(ItemStack stack) {
        return !stack.isEmpty() && !(Block.getBlockFromItem(stack.getItem()) instanceof BlockShulkerBox);
    }

    private static int maxToAdd(Fraction contents, Fraction weight) {
        Fraction remaining = Fraction.ONE.subtract(contents);
        return remaining.compareTo(Fraction.ZERO) <= 0 ? 0 : remaining.divideBy(weight).intValue();
    }

    public static int maxToAdd(ItemStack bundle, ItemStack stack) {
        return canInsert(stack) ? maxToAdd(contentsWeight(bundle), weightOf(stack)) : 0;
    }

    /**
     * Shrinks the given stack by what went in, and returns that amount.
     */
    public static int tryInsert(ItemStack bundle, ItemStack stack) {
        if (!canInsert(stack)) {
            return 0;
        }
        List<ItemStack> items = getContents(bundle);
        int amount = Math.min(stack.getCount(), maxToAdd(contentsWeight(items), weightOf(stack)));
        if (amount == 0) {
            return 0;
        }
        int index = stack.isStackable() ? indexOf(items, stack) : -1;
        ItemStack added;
        if (index >= 0) {
            added = items.remove(index);
            added.grow(amount);
            stack.shrink(amount);
        } else {
            added = stack.splitStack(amount);
        }
        items.add(0, added);
        write(bundle, items, getSelectedIndex(bundle));
        return amount;
    }

    private static int indexOf(List<ItemStack> items, ItemStack stack) {
        for (int i = 0; i < items.size(); i++) {
            ItemStack item = items.get(i);
            if (ItemStack.areItemsEqual(item, stack) && ItemStack.areItemStackTagsEqual(item, stack)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The selected stack, or the newest one. Empty when the bundle is.
     */
    public static ItemStack removeOne(ItemStack bundle) {
        List<ItemStack> items = getContents(bundle);
        if (items.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int selected = getSelectedIndex(bundle);
        ItemStack removed = items.remove(selected >= 0 && selected < items.size() ? selected : 0);
        write(bundle, items, -1);
        return removed;
    }

    public static int shownCount(int size) {
        int available = size > MAX_SHOWN_ITEMS ? MAX_SHOWN_ITEMS - 1 : MAX_SHOWN_ITEMS;
        int emptyOnLastRow = size % 4 == 0 ? 0 : 4 - size % 4;
        return Math.min(size, available - emptyOnLastRow);
    }

    /**
     * The vanilla clicks of a bundle in a container, or null to leave the click to vanilla. Returns what vanilla's
     * pickup would, so the server agrees with the client's prediction.
     */
    @Nullable
    public static ItemStack onSlotClick(Container container, int slotId, int dragType, ClickType type, EntityPlayer player) {
        if (slotId < 0 || slotId >= container.inventorySlots.size()) {
            return null;
        }
        Slot slot = container.inventorySlots.get(slotId);
        if (slot == null) {
            return null;
        }
        if (type == ClickType.QUICK_MOVE || type == ClickType.SWAP) {
            if (isBundle(slot.getStack())) {
                toggleSelected(slot.getStack(), -1);
            }
            return null;
        }
        if (type != ClickType.PICKUP || dragType != 0 && dragType != 1) {
            return null;
        }
        boolean left = dragType == 0;
        ItemStack carried = player.inventory.getItemStack();
        ItemStack inSlot = slot.getStack();
        ItemStack result = inSlot.copy();
        if (isBundle(carried)) {
            if (left && !inSlot.isEmpty()) {
                playSound(player, insertFromSlot(carried, slot, player) ? ModSounds.ITEM_BUNDLE_INSERT : ModSounds.ITEM_BUNDLE_INSERT_FAIL);
                return result;
            }
            if (!left && inSlot.isEmpty()) {
                ItemStack removed = removeOne(carried);
                if (!removed.isEmpty()) {
                    if (slot.isItemValid(removed)) {
                        slot.putStack(removed.splitStack(Math.min(removed.getCount(), slot.getItemStackLimit(removed))));
                        playSound(player, ModSounds.ITEM_BUNDLE_REMOVE_ONE);
                    }
                    if (!removed.isEmpty()) {
                        tryInsert(carried, removed);
                    }
                }
                return result;
            }
        }
        if (isBundle(inSlot)) {
            boolean modifiable = slot.canTakeStack(player) && slot.isItemValid(inSlot);
            if (left && !carried.isEmpty()) {
                playSound(player, modifiable && tryInsert(inSlot, carried) > 0 ? ModSounds.ITEM_BUNDLE_INSERT : ModSounds.ITEM_BUNDLE_INSERT_FAIL);
                if (carried.isEmpty()) {
                    player.inventory.setItemStack(ItemStack.EMPTY);
                }
                slot.onSlotChanged();
                return result;
            }
            if (!left && carried.isEmpty()) {
                if (modifiable) {
                    ItemStack removed = removeOne(inSlot);
                    if (!removed.isEmpty()) {
                        playSound(player, ModSounds.ITEM_BUNDLE_REMOVE_ONE);
                        player.inventory.setItemStack(removed);
                    }
                    slot.onSlotChanged();
                }
                return result;
            }
            toggleSelected(inSlot, -1);
        }
        return null;
    }

    // A result slot can't be taken from in part, as in vanilla's Slot.tryRemove
    private static boolean insertFromSlot(ItemStack bundle, Slot slot, EntityPlayer player) {
        ItemStack stack = slot.getStack();
        int amount = Math.min(stack.getCount(), maxToAdd(bundle, stack));
        if (amount <= 0 || !slot.canTakeStack(player) || !slot.isItemValid(stack) && amount < stack.getCount()) {
            return false;
        }
        ItemStack taken = slot.decrStackSize(amount);
        if (taken.isEmpty()) {
            return false;
        }
        slot.onTake(player, taken);
        tryInsert(bundle, taken);
        slot.onSlotChanged();
        return true;
    }

    // Played for the player on their own side and for everyone else from the server, as the click runs on both
    private static void playSound(EntityPlayer player, SoundEvent sound) {
        boolean fail = sound == ModSounds.ITEM_BUNDLE_INSERT_FAIL;
        player.world.playSound(player, player.posX, player.posY, player.posZ, sound, SoundCategory.PLAYERS,
                fail ? 1.0F : 0.8F, fail ? 1.0F : 0.8F + player.world.rand.nextFloat() * 0.4F);
    }

    public static void onItemEntityDestroyed(EntityItem entity) {
        ItemStack bundle = entity.getItem();
        if (!isBundle(bundle)) {
            return;
        }
        List<ItemStack> items = getContents(bundle);
        write(bundle, new ArrayList<>(), -1);
        for (ItemStack item : items) {
            entity.world.spawnEntity(new EntityItem(entity.world, entity.posX, entity.posY, entity.posZ, item));
        }
    }

    // A bundle keeps its selection only while the mouse is over it
    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        for (Slot slot : event.getContainer().inventorySlots) {
            if (isBundle(slot.getStack()) && getSelectedIndex(slot.getStack()) >= 0) {
                toggleSelected(slot.getStack(), -1);
            }
        }
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        player.setActiveHand(hand);
        return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return USE_DURATION;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.NONE;
    }

    // Throws the first stack at once, then one every two ticks after half a second
    @Override
    public void onUsingTick(ItemStack stack, EntityLivingBase entity, int count) {
        if (!(entity instanceof EntityPlayer) || count != USE_DURATION && (count >= USE_DURATION - 10 || count % 2 != 0)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) entity;
        if (player.world.isRemote) {
            if (!getContents(stack).isEmpty()) {
                player.swingArm(player.getActiveHand());
            }
            return;
        }
        ItemStack removed = removeOne(stack);
        if (!removed.isEmpty()) {
            player.dropItem(removed, false, true);
            player.world.playSound(null, player.posX, player.posY, player.posZ, ModSounds.ITEM_BUNDLE_DROP_CONTENTS, SoundCategory.PLAYERS,
                    0.8F, 0.8F + player.world.rand.nextFloat() * 0.4F);
            player.swingArm(player.getActiveHand());
            player.addStat(StatList.getObjectUseStats(this));
        }
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return contentsWeight(stack).compareTo(Fraction.ZERO) > 0;
    }

    // Vanilla's bar is 1 + weight * 12 pixels wide, up to 13; 1.12 draws 13 * (1 - this)
    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        int width = Math.min(1 + contentsWeight(stack).multiplyBy(Fraction.getFraction(12, 1)).intValue(), 13);
        return 1.0 - width / 13.0;
    }

    @Override
    public int getRGBDurabilityForDisplay(ItemStack stack) {
        return contentsWeight(stack).compareTo(Fraction.ONE) >= 0 ? FULL_BAR_COLOR : BAR_COLOR;
    }
}
