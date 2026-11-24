package com.windanesz.sisyphus.block;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Jukebox playlists of Deep Freeze: a single chest or trapped chest on a jukebox feeds it its discs in turn. The jukebox of the game
 * knows nothing of how long a song is, so the lengths come from a table for the discs of the game and of this mod, and from the .ogg file
 * of any other disc.
 */
public final class JukeboxPlaylists {

    private static final Map<String, Integer> KNOWN = new HashMap<>();
    private static final Map<Item, Integer> LENGTHS = new HashMap<>();

    static {
        String[] names = {"13", "cat", "blocks", "chirp", "far", "mall", "mellohi", "stal", "strad", "ward", "11", "wait"};
        int[] seconds = {178, 185, 345, 185, 174, 197, 96, 150, 188, 251, 71, 238};
        for (int i = 0; i < names.length; i++) {
            KNOWN.put("minecraft:record_" + names[i], seconds[i]);
        }
        KNOWN.put(SisyphusBackport.MODID + ":music_disc_pigstep", 149);
        KNOWN.put(SisyphusBackport.MODID + ":music_disc_otherside", 195);
        KNOWN.put(SisyphusBackport.MODID + ":music_disc_flurry", 154);
    }

    private JukeboxPlaylists() {
    } // no instances

    public static boolean isEnabled() {
        return Settings.gameplay.enableJukeboxPlaylists;
    }

    public static boolean isDisc(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ItemRecord;
    }

    // Double chests do not count, as in the game
    @Nullable
    public static IInventory playlistChest(World world, BlockPos jukebox) {
        BlockPos above = jukebox.up();
        Block block = world.getBlockState(above).getBlock();
        if (block != Blocks.CHEST && block != Blocks.TRAPPED_CHEST) {
            return null;
        }
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            if (world.getBlockState(above.offset(facing)).getBlock() == block) {
                return null;
            }
        }
        TileEntity tile = world.getTileEntity(above);
        return tile instanceof TileEntityChest ? (IInventory) tile : null;
    }

    public static int nextSlot(List<ItemStack> stacks, int position) {
        int size = stacks.size();
        int start = Math.max(-1, Math.min(position, size));
        for (int offset = 1; offset <= size; offset++) {
            int slot = (start + offset) % size;
            if (isDisc(stacks.get(slot))) {
                return slot;
            }
        }
        return -1;
    }

    public static int nextSlot(IInventory inventory, int position) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            stacks.add(inventory.getStackInSlot(i));
        }
        return nextSlot(stacks, position);
    }

    public static int lengthTicks(ItemStack disc) {
        return LENGTHS.computeIfAbsent(disc.getItem(), JukeboxPlaylists::seconds) * 20;
    }

    private static int seconds(Item item) {
        String name = String.valueOf(item.getRegistryName());
        for (String entry : Settings.gameplay.jukeboxSongLengths) {
            int split = entry.lastIndexOf('=');
            if (split > 0 && entry.substring(0, split).trim().equals(name)) {
                try {
                    return Math.max(1, Integer.parseInt(entry.substring(split + 1).trim()));
                } catch (NumberFormatException e) {
                    SisyphusBackport.logger.warn("Song length '{}' is not a number of seconds", entry);
                }
            }
        }
        Integer known = KNOWN.get(name);
        if (known != null) {
            return known;
        }
        if (item instanceof ItemRecord) {
            int fromFile = secondsFromFile((ItemRecord) item);
            if (fromFile > 0) {
                return fromFile;
            }
        }
        return Settings.gameplay.jukeboxDefaultSongLength;
    }

    // Every mod jar holds its sounds on the server too: the sound event leads through sounds.json to the .ogg file, whose length is read
    private static int secondsFromFile(ItemRecord record) {
        try {
            SoundEvent sound = ReflectionHelper.getPrivateValue(ItemRecord.class, record, "sound", "field_185076_b");
            ResourceLocation event = sound == null ? null : sound.getRegistryName();
            if (event == null) {
                return 0;
            }
            JsonObject sounds;
            try (InputStream in = resource("assets/" + event.getNamespace() + "/sounds.json")) {
                if (in == null) {
                    return 0;
                }
                sounds = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            }
            JsonObject entry = sounds.getAsJsonObject(event.getPath());
            JsonArray files = entry == null ? null : entry.getAsJsonArray("sounds");
            if (files == null || files.size() == 0) {
                return 0;
            }
            JsonElement first = files.get(0);
            String file = first.isJsonObject() ? first.getAsJsonObject().get("name").getAsString() : first.getAsString();
            if (first.isJsonObject() && first.getAsJsonObject().has("type") && "event".equals(first.getAsJsonObject().get("type").getAsString())) {
                return 0;
            }
            ResourceLocation location = file.contains(":") ? new ResourceLocation(file) : new ResourceLocation(event.getNamespace(), file);
            try (InputStream in = resource("assets/" + location.getNamespace() + "/sounds/" + location.getPath() + ".ogg")) {
                return in == null ? 0 : (int) Math.ceil(oggSeconds(readAll(in)));
            }
        } catch (RuntimeException | IOException e) {
            SisyphusBackport.logger.warn("Could not read how long the song of {} is", record.getRegistryName(), e);
            return 0;
        }
    }

    @Nullable
    private static InputStream resource(String path) {
        return JukeboxPlaylists.class.getClassLoader().getResourceAsStream(path);
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[65536];
        int read;
        while ((read = in.read(buffer)) > 0) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    // The sample rate is in the Vorbis identification header; the last page's granule position counts the samples
    static double oggSeconds(byte[] data) {
        int rate = 0;
        for (int i = 0; i + 16 < data.length && i < 4096; i++) {
            if (data[i] == 1 && data[i + 1] == 'v' && data[i + 2] == 'o' && data[i + 3] == 'r' && data[i + 4] == 'b' && data[i + 5] == 'i' && data[i + 6] == 's') {
                rate = (int) littleEndian(data, i + 12, 4);
                break;
            }
        }
        if (rate <= 0) {
            return 0.0D;
        }
        for (int i = data.length - 14; i >= 0; i--) {
            if (data[i] == 'O' && data[i + 1] == 'g' && data[i + 2] == 'g' && data[i + 3] == 'S') {
                return littleEndian(data, i + 6, 8) / (double) rate;
            }
        }
        return 0.0D;
    }

    private static long littleEndian(byte[] data, int offset, int length) {
        long value = 0L;
        for (int i = length - 1; i >= 0; i--) {
            value = value << 8 | data[offset + i] & 0xFFL;
        }
        return value;
    }

    public interface Playlist {

        int sisyphus$getPlaylistPosition();
    }

    @SideOnly(Side.CLIENT)
    @Mod.EventBusSubscriber(value = Side.CLIENT, modid = SisyphusBackport.MODID)
    public static class ClientEvents {

        // The chest open on a jukebox marks the disc that plays next
        @SubscribeEvent
        public static void onTooltip(ItemTooltipEvent event) {
            Minecraft mc = Minecraft.getMinecraft();
            if (!isEnabled() || !(mc.currentScreen instanceof GuiChest) || mc.world == null || mc.objectMouseOver == null
                    || mc.objectMouseOver.typeOfHit != RayTraceResult.Type.BLOCK) {
                return;
            }
            Slot hovered = ((GuiChest) mc.currentScreen).getSlotUnderMouse();
            if (hovered == null || hovered.inventory == mc.player.inventory || hovered.getStack() != event.getItemStack()) {
                return;
            }
            BlockPos chest = mc.objectMouseOver.getBlockPos();
            TileEntity below = mc.world.getTileEntity(chest.down());
            if (!(below instanceof Playlist) || playlistChest(mc.world, chest.down()) == null) {
                return;
            }
            List<ItemStack> stacks = new ArrayList<>();
            for (Slot slot : ((GuiChest) mc.currentScreen).inventorySlots.inventorySlots) {
                if (slot.inventory == hovered.inventory) {
                    stacks.add(slot.getStack());
                }
            }
            if (nextSlot(stacks, ((Playlist) below).sisyphus$getPlaylistPosition()) == hovered.getSlotIndex()) {
                event.getToolTip().add(I18n.format("sisyphus.record.playing_next"));
            }
        }
    }
}
