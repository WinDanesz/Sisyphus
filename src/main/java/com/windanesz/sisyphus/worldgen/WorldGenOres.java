package com.windanesz.sisyphus.worldgen;

import com.google.common.base.Predicate;
import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.terraingen.OreGenEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class WorldGenOres implements IWorldGenerator {

    private static final Set<OreGenEvent.GenerateMinable.EventType> REPLACED = EnumSet.of(OreGenEvent.GenerateMinable.EventType.DIRT,
            OreGenEvent.GenerateMinable.EventType.GRAVEL, OreGenEvent.GenerateMinable.EventType.GRANITE, OreGenEvent.GenerateMinable.EventType.DIORITE,
            OreGenEvent.GenerateMinable.EventType.ANDESITE, OreGenEvent.GenerateMinable.EventType.COAL, OreGenEvent.GenerateMinable.EventType.IRON,
            OreGenEvent.GenerateMinable.EventType.GOLD, OreGenEvent.GenerateMinable.EventType.REDSTONE, OreGenEvent.GenerateMinable.EventType.DIAMOND,
            OreGenEvent.GenerateMinable.EventType.LAPIS, OreGenEvent.GenerateMinable.EventType.EMERALD, OreGenEvent.GenerateMinable.EventType.SILVERFISH);

    private static final Predicate<IBlockState> NATURAL_STONE = state -> state != null && state.getBlock() == Blocks.STONE
            && state.getValue(BlockStone.VARIANT).isNatural();

    @Nullable
    private static List<Band> bands;

    public static void clearBands() {
        bands = null;
    }

    private static List<Band> bands() {
        List<Band> parsed = bands;
        if (parsed == null) {
            parsed = new ArrayList<>();
            for (String line : Settings.worldGeneration.ores.bands) {
                try {
                    parsed.add(Band.parse(line));
                } catch (IllegalArgumentException e) {
                    SisyphusBackport.logger.error("Skipping the ore band '{}': {}", line, e.getMessage());
                }
            }
            bands = parsed = Collections.unmodifiableList(parsed);
        }
        return parsed;
    }

    private static boolean active(World world) {
        return Settings.worldGeneration.ores.enabled && TerrainShiftManager.of(world) > 0;
    }

    // The bands take the place of these in raised worlds, including the emeralds and silverfish of the hills and the gold of the mesas
    @SubscribeEvent
    public static void onGenerateMinable(OreGenEvent.GenerateMinable event) {
        if (REPLACED.contains(event.getType()) && active(event.getWorld())) {
            event.setResult(Event.Result.DENY);
        }
    }

    // Follows TrapezoidHeight of the latest Minecraft, without a plateau
    public static int sampleTrapezoid(Random random, int min, int max) {
        int range = max - min;
        int low = range / 2;
        int high = range - low;
        return min + random.nextInt(high + 1) + random.nextInt(low + 1);
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (!active(world)) {
            return;
        }
        int shift = TerrainShiftManager.of(world);
        int x0 = chunkX * 16;
        int z0 = chunkZ * 16;
        Biome biome = world.getBiome(new BlockPos(x0 + 16, 0, z0 + 16));
        for (Band band : bands()) {
            if (!band.allows(biome)) {
                continue;
            }
            int tries = band.tries(random);
            for (int i = 0; i < tries; i++) {
                int y = band.sampleY(random) + shift;
                BlockPos pos = new BlockPos(x0 + random.nextInt(16), y, z0 + random.nextInt(16));
                if (y >= 0 && y < world.getHeight()) {
                    band.vein(world, random, pos, x0, z0);
                }
            }
        }
    }

    public static final class Band {

        final IBlockState state;
        final int size;
        final boolean trapezoid;
        final int minY;
        final int maxY;
        final int minTries;
        final int maxTries;
        final int rarity;
        final float airDiscard;
        final BiomeDictionary.Type[] biomeTypes;

        private Band(IBlockState state, int size, boolean trapezoid, int minY, int maxY, int minTries, int maxTries, int rarity, float airDiscard,
                     BiomeDictionary.Type[] biomeTypes) {
            this.state = state;
            this.size = size;
            this.trapezoid = trapezoid;
            this.minY = minY;
            this.maxY = maxY;
            this.minTries = minTries;
            this.maxTries = maxTries;
            this.rarity = rarity;
            this.airDiscard = airDiscard;
            this.biomeTypes = biomeTypes;
        }

        public static Band parse(String line) {
            String[] parts = line.split(",");
            if (parts.length != 7 && parts.length != 8) {
                throw new IllegalArgumentException("expected 7 or 8 values separated by commas, found " + parts.length);
            }
            for (int i = 0; i < parts.length; i++) {
                parts[i] = parts[i].trim();
            }
            IBlockState state = parseState(parts[0]);
            int size = parseInt(parts[1], "vein size");
            if (size < 1) {
                throw new IllegalArgumentException("the vein size must be at least 1");
            }
            boolean trapezoid;
            if (parts[2].equalsIgnoreCase("trapezoid")) {
                trapezoid = true;
            } else if (parts[2].equalsIgnoreCase("uniform")) {
                trapezoid = false;
            } else {
                throw new IllegalArgumentException("the shape must be uniform or trapezoid, not '" + parts[2] + "'");
            }
            int minY = parseInt(parts[3], "lowest height");
            int maxY = parseInt(parts[4], "highest height");
            if (maxY < minY) {
                throw new IllegalArgumentException("the highest height is below the lowest");
            }
            int minTries;
            int maxTries;
            int rarity = 1;
            String tries = parts[5];
            if (tries.startsWith("1/")) {
                rarity = parseInt(tries.substring(2), "rarity");
                if (rarity < 1) {
                    throw new IllegalArgumentException("the rarity must be at least 1");
                }
                minTries = maxTries = 1;
            } else if (tries.indexOf('-') > 0) {
                minTries = parseInt(tries.substring(0, tries.indexOf('-')), "tries");
                maxTries = parseInt(tries.substring(tries.indexOf('-') + 1), "tries");
            } else {
                minTries = maxTries = parseInt(tries, "tries");
            }
            if (minTries < 0 || maxTries < minTries) {
                throw new IllegalArgumentException("the tries must be a number of 0 or more, or a range from low to high");
            }
            float airDiscard;
            try {
                airDiscard = Float.parseFloat(parts[6]);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("the air discard chance '" + parts[6] + "' is not a number");
            }
            if (airDiscard < 0.0F || airDiscard > 1.0F) {
                throw new IllegalArgumentException("the air discard chance must be from 0 to 1");
            }
            BiomeDictionary.Type[] types = new BiomeDictionary.Type[0];
            if (parts.length == 8 && !parts[7].isEmpty()) {
                String[] names = parts[7].split("\\|");
                types = new BiomeDictionary.Type[names.length];
                for (int i = 0; i < names.length; i++) {
                    String name = names[i].trim().toUpperCase(Locale.ROOT);
                    // getType would make a new type for a misspelled name
                    BiomeDictionary.Type type = BiomeDictionary.Type.getAll().stream().filter(t -> t.getName().equals(name)).findFirst().orElse(null);
                    if (type == null) {
                        throw new IllegalArgumentException("there is no biome type '" + names[i].trim() + "'");
                    }
                    types[i] = type;
                }
            }
            return new Band(state, size, trapezoid, minY, maxY, minTries, maxTries, rarity, airDiscard, types);
        }

        @SuppressWarnings("deprecation")
        private static IBlockState parseState(String spec) {
            String[] parts = spec.split(":");
            if (parts.length < 2 || parts.length > 3) {
                throw new IllegalArgumentException("the block must be written as modid:name or modid:name:metadata, not '" + spec + "'");
            }
            ResourceLocation name = new ResourceLocation(parts[0], parts[1]);
            Block block = ForgeRegistries.BLOCKS.getValue(name);
            if (block == null || !ForgeRegistries.BLOCKS.containsKey(name)) {
                throw new IllegalArgumentException("there is no block '" + name + "'");
            }
            return parts.length == 3 ? block.getStateFromMeta(parseInt(parts[2], "metadata")) : block.getDefaultState();
        }

        private static int parseInt(String text, String what) {
            try {
                return Integer.parseInt(text.trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("the " + what + " '" + text + "' is not a whole number");
            }
        }

        boolean allows(Biome biome) {
            if (this.biomeTypes.length == 0) {
                return true;
            }
            for (BiomeDictionary.Type type : this.biomeTypes) {
                if (BiomeDictionary.hasType(biome, type)) {
                    return true;
                }
            }
            return false;
        }

        int tries(Random random) {
            if (this.rarity > 1) {
                return random.nextInt(this.rarity) == 0 ? 1 : 0;
            }
            return this.minTries + random.nextInt(this.maxTries - this.minTries + 1);
        }

        int sampleY(Random random) {
            return this.trapezoid ? sampleTrapezoid(random, this.minY, this.maxY) : this.minY + random.nextInt(this.maxY - this.minY + 1);
        }

        /**
         * The vein of WorldGenMinable, kept inside the chunks that population may change ({@code x0} to {@code x0 + 31}), with the air
         * check of the latest Minecraft.
         */
        void vein(World world, Random random, BlockPos position, int x0, int z0) {
            float angle = random.nextFloat() * (float) Math.PI;
            double startX = position.getX() + 8 + MathHelper.sin(angle) * this.size / 8.0F;
            double endX = position.getX() + 8 - MathHelper.sin(angle) * this.size / 8.0F;
            double startZ = position.getZ() + 8 + MathHelper.cos(angle) * this.size / 8.0F;
            double endZ = position.getZ() + 8 - MathHelper.cos(angle) * this.size / 8.0F;
            double startY = position.getY() + random.nextInt(3) - 2;
            double endY = position.getY() + random.nextInt(3) - 2;
            int height = world.getHeight();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int i = 0; i < this.size; i++) {
                float progress = (float) i / this.size;
                double cx = startX + (endX - startX) * progress;
                double cy = startY + (endY - startY) * progress;
                double cz = startZ + (endZ - startZ) * progress;
                double spread = random.nextDouble() * this.size / 16.0D;
                double width = (MathHelper.sin((float) Math.PI * progress) + 1.0F) * spread + 1.0D;
                double tall = (MathHelper.sin((float) Math.PI * progress) + 1.0F) * spread + 1.0D;
                int fromX = Math.max(x0, MathHelper.floor(cx - width / 2.0D));
                int toX = Math.min(x0 + 31, MathHelper.floor(cx + width / 2.0D));
                int fromY = Math.max(0, MathHelper.floor(cy - tall / 2.0D));
                int toY = Math.min(height - 1, MathHelper.floor(cy + tall / 2.0D));
                int fromZ = Math.max(z0, MathHelper.floor(cz - width / 2.0D));
                int toZ = Math.min(z0 + 31, MathHelper.floor(cz + width / 2.0D));
                for (int x = fromX; x <= toX; x++) {
                    double dx = (x + 0.5D - cx) / (width / 2.0D);
                    if (dx * dx >= 1.0D) {
                        continue;
                    }
                    for (int y = fromY; y <= toY; y++) {
                        double dy = (y + 0.5D - cy) / (tall / 2.0D);
                        if (dx * dx + dy * dy >= 1.0D) {
                            continue;
                        }
                        for (int z = fromZ; z <= toZ; z++) {
                            double dz = (z + 0.5D - cz) / (width / 2.0D);
                            if (dx * dx + dy * dy + dz * dz >= 1.0D) {
                                continue;
                            }
                            pos.setPos(x, y, z);
                            IBlockState current = world.getBlockState(pos);
                            if (current.getBlock().isReplaceableOreGen(current, world, pos, NATURAL_STONE) && this.keepsAirCheck(world, random, pos, x0, z0)) {
                                world.setBlockState(pos.toImmutable(), this.state, WorldGenDeepslate.SET_FLAGS);
                            }
                        }
                    }
                }
            }
        }

        private boolean keepsAirCheck(World world, Random random, BlockPos pos, int x0, int z0) {
            if (this.airDiscard <= 0.0F || this.airDiscard < 1.0F && random.nextFloat() >= this.airDiscard) {
                return true;
            }
            for (EnumFacing facing : EnumFacing.values()) {
                BlockPos next = pos.offset(facing);
                // Outside the chunks being populated counts as not air, so that nothing new is loaded
                if (next.getX() >= x0 && next.getX() <= x0 + 31 && next.getZ() >= z0 && next.getZ() <= z0 + 31 && world.isAirBlock(next)) {
                    return false;
                }
            }
            return true;
        }
    }
}
