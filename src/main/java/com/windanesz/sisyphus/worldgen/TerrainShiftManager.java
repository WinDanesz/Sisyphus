package com.windanesz.sisyphus.worldgen;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.integration.expandedheight.SBExpandedHeightIntegration;
import com.windanesz.sisyphus.packet.ServerSettings;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.ChunkGeneratorOverworld;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.Random;

@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public class TerrainShiftManager extends WorldSavedData {

    public static final int VANILLA_HEIGHT = 256;
    private static final String NAME = SisyphusBackport.MODID + "_terrain_shift";
    private static final int BEDROCK_LAYERS = 5;

    @Nullable
    private static World shiftedWorld;
    private static int currentShift;

    private int shift;

    public TerrainShiftManager(String name) {
        super(name);
    }

    public static int decide(boolean newWorld, boolean enabled, boolean overworldGenerator, int worldHeight, int configShift) {
        if (!newWorld || !enabled || !overworldGenerator) {
            return 0;
        }
        return Math.max(0, Math.min(configShift, worldHeight - VANILLA_HEIGHT));
    }

    /**
     * Called once the overworld exists and before its spawn is searched for, which generates the first chunks.
     */
    public static void load(WorldServer world) {
        MapStorage storage = world.getPerWorldStorage();
        TerrainShiftManager data = (TerrainShiftManager) storage.getOrLoadData(TerrainShiftManager.class, NAME);
        if (data == null) {
            data = new TerrainShiftManager(NAME);
            data.shift = decide(!world.getWorldInfo().isInitialized(), SBExpandedHeightIntegration.enabled(),
                    world.getChunkProvider().chunkGenerator instanceof ChunkGeneratorOverworld, world.getHeight(), Settings.compatibility.terrainShift);
            data.markDirty();
            storage.setData(NAME, data);
        }
        int shift = data.shift;
        if (shift > 0 && world.getHeight() < VANILLA_HEIGHT + shift) {
            SisyphusBackport.logger.error("This world was raised by {} blocks, but the Overworld is only {} tall now, so new chunks are not raised. Was Expanded World Height removed?",
                    shift, world.getHeight());
            shift = 0;
        }
        shiftedWorld = shift > 0 ? world : null;
        currentShift = shift;
        if (shift > 0) {
            // On top of the generator's own level, which a customized world may have changed
            world.setSeaLevel(world.getSeaLevel() + shift);
        }
    }

    public static int of(World world) {
        return world == shiftedWorld ? currentShift : 0;
    }

    // For code with no world at hand: the shift of the server's overworld, or on a client of another server the one that server sent
    public static int overworldShift() {
        return currentShift > 0 ? currentShift : ServerSettings.terrainShift();
    }

    public static void lowerSeaLevel(World world) {
        int shift = of(world);
        if (shift > 0) {
            world.setSeaLevel(world.getSeaLevel() - shift);
        }
    }

    public static void raiseSeaLevel(World world) {
        int shift = of(world);
        if (shift > 0) {
            world.setSeaLevel(world.getSeaLevel() + shift);
        }
    }

    public static void shiftPrimer(World world, ChunkPrimer primer, int chunkX, int chunkZ) {
        int shift = of(world);
        if (shift > 0) {
            shiftPrimer(primer, shift, new Random(world.getSeed() ^ chunkX * 341873128712L ^ chunkZ * 132897987541L));
        }
    }

    public static void shiftPrimer(ChunkPrimer primer, int shift, Random random) {
        IBlockState stone = Blocks.STONE.getDefaultState();
        IBlockState bedrock = Blocks.BEDROCK.getDefaultState();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = VANILLA_HEIGHT - 1; y >= 0; y--) {
                    primer.setBlockState(x, y + shift, z, primer.getBlockState(x, y, z));
                }
                for (int y = shift; y < shift + BEDROCK_LAYERS; y++) {
                    if (primer.getBlockState(x, y, z).getBlock() == Blocks.BEDROCK) {
                        primer.setBlockState(x, y, z, stone);
                    }
                }
                for (int y = 0; y < shift; y++) {
                    // As vanilla lays it: always at the bottom, thinning out over the next four layers
                    primer.setBlockState(x, y, z, y <= random.nextInt(BEDROCK_LAYERS) ? bedrock : stone);
                }
            }
        }
    }

    /**
     * For structures placed at a fixed height or by the ground of a primer that is not raised yet.
     */
    public static void raise(World world, StructureStart start) {
        int shift = of(world);
        // A mansion on ground too low has no box
        if (shift <= 0 || start.getBoundingBox() == null) {
            return;
        }
        start.getBoundingBox().offset(0, shift, 0);
        for (StructureComponent component : start.getComponents()) {
            component.offset(0, shift, 0);
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld() == shiftedWorld) {
            shiftedWorld = null;
            currentShift = 0;
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.shift = nbt.getInteger("Shift");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        nbt.setInteger("Shift", this.shift);
        return nbt;
    }
}
