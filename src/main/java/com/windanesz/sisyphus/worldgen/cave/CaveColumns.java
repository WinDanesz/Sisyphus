package com.windanesz.sisyphus.worldgen.cave;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.api.CaveZone;
import com.windanesz.sisyphus.api.CavesAPI;
import com.windanesz.sisyphus.packet.ModPacketHandler;
import com.windanesz.sisyphus.packet.PacketCaveColumns;
import com.windanesz.sisyphus.worldgen.TerrainShiftManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public final class CaveColumns {

    public static final CaveColumns NONE = new CaveColumns(new Biome[0], new int[0], new int[0], new byte[256]);

    private static final String TAG = SisyphusBackport.MODID + ":cave_columns";

    private final Biome[] biomes;
    private final int[] minY;
    private final int[] maxY;
    // Index lz << 4 | lx: 0 for no zone, otherwise one more than the palette entry
    private final byte[] columns;

    CaveColumns(Biome[] biomes, int[] minY, int[] maxY, byte[] columns) {
        this.biomes = biomes;
        this.minY = new int[minY.length];
        // Vanilla population and other mods ask for the biome at y = 0 to get the biome of the column
        for (int i = 0; i < minY.length; i++) {
            this.minY[i] = Math.max(1, minY[i]);
        }
        this.maxY = maxY;
        this.columns = columns;
    }

    @Nullable
    public Biome biomeAt(int lx, int y, int lz) {
        int entry = (this.columns[lz << 4 | lx] & 255) - 1;
        return entry >= 0 && y >= this.minY[entry] && y <= this.maxY[entry] ? this.biomes[entry] : null;
    }

    // Decided once per chunk on the server and kept; the client only knows what the server sends it
    @Nonnull
    public static CaveColumns get(@Nonnull Chunk chunk) {
        if (!(chunk instanceof CaveColumnsHolder)) {
            return NONE;
        }
        CaveColumnsHolder holder = (CaveColumnsHolder) chunk;
        CaveColumns columns = holder.sisyphus$getCaveColumns();
        if (columns == null) {
            World world = chunk.getWorld();
            if (world.isRemote) {
                return NONE;
            }
            columns = compute(world, chunk.x, chunk.z);
            holder.sisyphus$setCaveColumns(columns);
            chunk.markDirty();
        }
        return columns;
    }

    @Nonnull
    public static CaveColumns compute(@Nonnull World world, int chunkX, int chunkZ) {
        List<CaveZone> zones = new ArrayList<>();
        byte[] columns = new byte[256];
        for (int i = 0; i < 256; i++) {
            CaveZone zone = CavesAPI.getColumnZone(world, chunkX << 4 | i & 15, chunkZ << 4 | i >> 4);
            if (zone == null) {
                continue;
            }
            int entry = zones.indexOf(zone);
            if (entry < 0) {
                zones.add(zone);
                entry = zones.size() - 1;
            }
            columns[i] = (byte) (entry + 1);
        }
        if (zones.isEmpty()) {
            return NONE;
        }
        Biome[] biomes = new Biome[zones.size()];
        int[] minY = new int[zones.size()];
        int[] maxY = new int[zones.size()];
        // Zone heights count from the old bottom of a raised world, as the rest of the config does
        int shift = TerrainShiftManager.of(world);
        for (int i = 0; i < zones.size(); i++) {
            biomes[i] = zones.get(i).getBiome();
            minY[i] = zones.get(i).getMinY(world) + shift;
            maxY[i] = zones.get(i).getMaxY(world) + shift;
        }
        return new CaveColumns(biomes, minY, maxY, columns);
    }

    // Drops the palette entries a biome lookup did not find, and the columns that had them
    @Nonnull
    private static CaveColumns fromStored(Biome[] found, int[] minY, int[] maxY, byte[] stored) {
        List<Integer> kept = new ArrayList<>();
        byte[] remap = new byte[found.length + 1];
        for (int i = 0; i < found.length; i++) {
            if (found[i] != null) {
                kept.add(i);
                remap[i + 1] = (byte) kept.size();
            }
        }
        if (kept.isEmpty()) {
            return NONE;
        }
        byte[] columns = new byte[256];
        for (int i = 0; i < 256; i++) {
            int entry = stored[i] & 255;
            columns[i] = entry < remap.length ? remap[entry] : 0;
        }
        Biome[] biomes = new Biome[kept.size()];
        int[] keptMinY = new int[kept.size()];
        int[] keptMaxY = new int[kept.size()];
        for (int i = 0; i < kept.size(); i++) {
            biomes[i] = found[kept.get(i)];
            keptMinY[i] = minY[kept.get(i)];
            keptMaxY[i] = maxY[kept.get(i)];
        }
        return new CaveColumns(biomes, keptMinY, keptMaxY, columns);
    }

    @Nonnull
    public NBTTagCompound writeToNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        if (this.biomes.length == 0) {
            return tag;
        }
        NBTTagList names = new NBTTagList();
        for (Biome biome : this.biomes) {
            names.appendTag(new NBTTagString(String.valueOf(biome.getRegistryName())));
        }
        tag.setTag("Biomes", names);
        tag.setIntArray("MinY", this.minY);
        tag.setIntArray("MaxY", this.maxY);
        tag.setByteArray("Columns", this.columns);
        return tag;
    }

    @Nonnull
    public static CaveColumns readFromNBT(@Nonnull NBTTagCompound tag) {
        NBTTagList names = tag.getTagList("Biomes", Constants.NBT.TAG_STRING);
        int[] minY = tag.getIntArray("MinY");
        int[] maxY = tag.getIntArray("MaxY");
        byte[] stored = tag.getByteArray("Columns");
        int count = names.tagCount();
        if (count == 0 || minY.length != count || maxY.length != count || stored.length != 256) {
            return NONE;
        }
        Biome[] found = new Biome[count];
        for (int i = 0; i < count; i++) {
            found[i] = ForgeRegistries.BIOMES.getValue(new ResourceLocation(names.getStringTagAt(i)));
        }
        return fromStored(found, minY, maxY, stored);
    }

    public void write(@Nonnull ByteBuf buf) {
        buf.writeByte(this.biomes.length);
        if (this.biomes.length == 0) {
            return;
        }
        for (int i = 0; i < this.biomes.length; i++) {
            ByteBufUtils.writeVarInt(buf, Biome.getIdForBiome(this.biomes[i]), 5);
            buf.writeInt(this.minY[i]);
            buf.writeInt(this.maxY[i]);
        }
        buf.writeBytes(this.columns);
    }

    @Nonnull
    public static CaveColumns read(@Nonnull ByteBuf buf) {
        int count = buf.readUnsignedByte();
        if (count == 0) {
            return NONE;
        }
        Biome[] found = new Biome[count];
        int[] minY = new int[count];
        int[] maxY = new int[count];
        for (int i = 0; i < count; i++) {
            found[i] = Biome.getBiome(ByteBufUtils.readVarInt(buf, 5));
            minY[i] = buf.readInt();
            maxY[i] = buf.readInt();
        }
        byte[] stored = new byte[256];
        buf.readBytes(stored);
        return fromStored(found, minY, maxY, stored);
    }

    // Always written once decided, NONE too, so that a later config change never moves the biomes of a chunk that is already there
    @SubscribeEvent
    public static void onChunkSave(ChunkDataEvent.Save event) {
        if (event.getChunk() instanceof CaveColumnsHolder) {
            event.getData().setTag(TAG, get(event.getChunk()).writeToNBT());
        }
    }

    // Chunks saved before there was a tag are decided on their first biome lookup
    @SubscribeEvent
    public static void onChunkLoad(ChunkDataEvent.Load event) {
        if (event.getChunk() instanceof CaveColumnsHolder && event.getData().hasKey(TAG, Constants.NBT.TAG_COMPOUND)) {
            ((CaveColumnsHolder) event.getChunk()).sisyphus$setCaveColumns(readFromNBT(event.getData().getCompoundTag(TAG)));
        }
    }

    // Fired after the chunk itself was sent, so the client has it by the time this arrives
    @SubscribeEvent
    public static void onChunkWatch(ChunkWatchEvent.Watch event) {
        Chunk chunk = event.getChunkInstance();
        if (chunk instanceof CaveColumnsHolder) {
            CaveColumns columns = get(chunk);
            if (columns != NONE) {
                ModPacketHandler.net.sendTo(new PacketCaveColumns.Message(chunk.x, chunk.z, columns), event.getPlayer());
            }
        }
    }
}
