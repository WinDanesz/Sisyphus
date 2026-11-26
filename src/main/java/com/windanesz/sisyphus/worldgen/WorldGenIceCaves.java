package com.windanesz.sisyphus.worldgen;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.api.BigCaves;
import com.windanesz.sisyphus.api.CaveZone;
import com.windanesz.sisyphus.api.CavesAPI;
import com.windanesz.sisyphus.api.DecorateCaveEvent;
import com.windanesz.sisyphus.packet.ModPacketHandler;
import com.windanesz.sisyphus.packet.PacketIceCaveFog;
import com.windanesz.sisyphus.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockOre;
import net.minecraft.block.BlockRedstoneOre;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * The ice caves of Deep Freeze are zones here rather than a biome: under snowy biomes, the rock of a zone turns to bands of packed ice and
 * calcite, with every ore kept in a shell of stone, and is then decorated with large icicles, snow, ice crystals, icicle clusters and
 * crevasses. The big caves are carved by {@link MapGenLushCaverns}.
 */
@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public class WorldGenIceCaves implements IWorldGenerator {

    private static final long SALT = 0x1CEC4E5L;
    // The game normalises its noise to a spread of a third of its octave amplitudes (0.675 + 0.169 for ice_cave_gradient), which leaves
    // about 2% stone, 15% calcite and 83% packed ice
    private static final double BAND_SPREAD = (0.675D + 0.169D) / 3.0D;
    private static final double SMALL_OCTAVE = 0.25D;
    static final int ROCK_ABOVE = 10;
    // Per chunk at a Decoration of 1, as many as Deep Freeze tries over the height of a zone
    private static final double LARGE_ICICLES = 14.0D;
    private static final double ICE_CRYSTALS = 14.0D;
    private static final double ICICLE_CLUSTERS = 11.0D;
    private static final double CREVASSES = 3.0D;
    private static final double SNOW_PATCHES = 5.0D;
    private static final Map<IBlockState, Boolean> ORES = new HashMap<>();
    private static final Map<IBlockState, Boolean> STONES = new HashMap<>();
    private static final Pattern STONE_NAME = Pattern.compile("stone([A-Z][a-z]+)?");
    private static final Map<Biome, Boolean> BIOMES = new HashMap<>();
    private static String[] biomesRead;
    private static String[] excludedBiomesRead;
    private static final Map<EntityPlayer, Boolean> IN_CAVE = new WeakHashMap<>();

    private static CavernNoise bandLarge;
    private static CavernNoise bandSmall;
    private static long bandSeed;
    private static double bandScale;

    private static Settings.IceCaves settings() {
        return Settings.worldGeneration.iceCaves;
    }

    static double threshold() {
        return WorldGenLushCaves.threshold(settings().zoneCoverage / 100.0D);
    }

    static double strength(long seed, int x, int z) {
        return WorldGenLushCaves.strength(seed ^ SALT, x, z, settings().zoneSize);
    }

    public static final CaveZone ZONE = new CaveZone() {
        private final ResourceLocation name = new ResourceLocation(SisyphusBackport.MODID, "ice_caves");

        @Override
        public ResourceLocation getName() {
            return this.name;
        }

        @Override
        public boolean claims(World world, int x, int z) {
            return claimsColumn(world, x, z);
        }

        @Override
        public boolean contains(World world, BlockPos pos) {
            return pos.getY() >= settings().minHeight && pos.getY() <= settings().maxHeight && !world.canSeeSky(pos);
        }

        // The halls of the lush caves, kept inside the height of the ice zone and clear of the lava below 11
        @Override
        public BigCaves getBigCaves(World world) {
            Settings.IceCaves settings = settings();
            if (!settings.enabled || !settings.enableBigCaves || !Settings.allowsDimension(settings.dimensions, world)) {
                return null;
            }
            return new BigCaves(45.0D, 1.2D, Math.max(14, settings.minHeight + 6), settings.maxHeight - 2, ROCK_ABOVE);
        }
    };

    // Lush zones, and those of other mods, take the place of ice ones where they meet
    public static boolean isIce(World world, int x, int z) {
        return CavesAPI.getColumnZone(world, x, z) == ZONE;
    }

    private static boolean claimsColumn(World world, int x, int z) {
        Settings.IceCaves settings = settings();
        if (!settings.enabled || !Settings.allowsDimension(settings.dimensions, world)) {
            return false;
        }
        long seed = world.getSeed();
        if (strength(seed, x, z) < threshold()) {
            return false;
        }
        return isIceBiome(world.getBiomeProvider().getBiome(new BlockPos(x, 0, z), Biomes.PLAINS));
    }

    // The lists are read again whenever the config gives new ones
    static boolean isIceBiome(Biome biome) {
        Settings.IceCaves settings = settings();
        if (settings.biomes != biomesRead || settings.excludedBiomes != excludedBiomesRead) {
            BIOMES.clear();
            biomesRead = settings.biomes;
            excludedBiomesRead = settings.excludedBiomes;
            warnUnknownTypes(settings.biomes);
            warnUnknownTypes(settings.excludedBiomes);
        }
        return BIOMES.computeIfAbsent(biome, b -> matches(b, settings.biomes) && !matches(b, settings.excludedBiomes));
    }

    // A biome type in capitals, a biome by name, or every biome of a mod as "modid:*"
    static boolean matches(Biome biome, String[] entries) {
        ResourceLocation name = biome.getRegistryName();
        for (String entry : entries) {
            String value = entry.trim();
            if (value.isEmpty()) {
                continue;
            }
            if (!value.contains(":")) {
                BiomeDictionary.Type type = biomeType(value);
                if (type != null && BiomeDictionary.hasType(biome, type)) {
                    return true;
                }
            } else if (name != null && (value.endsWith(":*") ? name.getNamespace().equals(value.substring(0, value.length() - 2))
                    : name.toString().equals(value))) {
                return true;
            }
        }
        return false;
    }

    // Forge's own look-up would make up a new type for a misspelt one, which no biome has
    @Nullable
    private static BiomeDictionary.Type biomeType(String name) {
        String upper = name.toUpperCase(Locale.ROOT);
        for (BiomeDictionary.Type type : BiomeDictionary.Type.getAll()) {
            if (type.getName().equals(upper)) {
                return type;
            }
        }
        return null;
    }

    private static void warnUnknownTypes(String[] entries) {
        for (String entry : entries) {
            String value = entry.trim();
            if (!value.isEmpty() && !value.contains(":") && biomeType(value) == null && SisyphusBackport.logger != null) {
                SisyphusBackport.logger.warn("Ice caves: '{}' is not a biome type", value);
            }
        }
    }

    private static int attempts(Random random, double perChunk) {
        double count = perChunk * settings().decoration;
        return (int) count + (random.nextDouble() < count - (int) count ? 1 : 0);
    }

    @Nullable
    private static IBlockState state(String name) {
        Block block = ModBlocks.getOrNull(name);
        return block == null ? null : block.getDefaultState();
    }

    private static int triangle(Random random, int spread) {
        return random.nextInt(spread + 1) + random.nextInt(spread + 1) - spread;
    }

    private static double gradient(long seed, int x, int y, int z) {
        if (bandLarge == null || bandSeed != seed) {
            bandLarge = new CavernNoise(seed ^ 0x49636542616E6473L);
            bandSmall = new CavernNoise(seed * 17L + 0x5DEECE66DL);
            bandSeed = seed;
        }
        if (bandScale == 0.0D) {
            CavernNoise large = new CavernNoise(7L);
            CavernNoise small = new CavernNoise(8L);
            double sum = 0.0D;
            int count = 0;
            for (int i = 0; i < 40000; i++) {
                double sx = (i % 200) * 0.73D;
                double sz = (i / 200) * 0.61D;
                double value = large.get(sx, i % 7 * 0.9D, sz) + SMALL_OCTAVE * small.get(sx * 4.0D, i % 7 * 3.6D, sz * 4.0D);
                sum += value * value;
                count++;
            }
            bandScale = BAND_SPREAD / Math.sqrt(sum / count);
        }
        // An octave of 16 blocks and one of 4 at a quarter of its weight, as in the ice_cave_gradient noise of the game
        return (bandLarge.get(x / 16.0D, y / 16.0D, z / 16.0D) + SMALL_OCTAVE * bandSmall.get(x / 4.0D, y / 4.0D, z / 4.0D)) * bandScale;
    }

    // From the ice_cave_bands surface rule of the game; outside of the bands the stone stays
    @Nullable
    private static IBlockState band(double g, IBlockState calcite, IBlockState packedIce) {
        if (g >= -0.6D && g < -0.5D || g >= 0.2D && g < 0.3D || g >= 0.5D && g < 0.7D) {
            return calcite;
        }
        if (g >= -0.5D && g < 0.2D || g >= 0.3D && g < 0.5D) {
            return packedIce;
        }
        return null;
    }

    // The andesite, diorite and gravel of 1.12 go too: ice caves have fewer blobs of their own, added afterwards
    private static boolean turnsToIce(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.STONE) {
            BlockStone.EnumType type = state.getValue(BlockStone.VARIANT);
            return type == BlockStone.EnumType.STONE || type == BlockStone.EnumType.GRANITE || type == BlockStone.EnumType.DIORITE
                    || type == BlockStone.EnumType.ANDESITE;
        }
        return block == Blocks.DIRT || block == Blocks.GRAVEL || isOreDictStone(state);
    }

    private static boolean isIceOrCalcite(@Nullable IBlockState state) {
        return state != null && (state.getBlock() == Blocks.PACKED_ICE || state.getBlock() == ModBlocks.getOrNull("calcite"));
    }

    static boolean isOre(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.STONE || block == Blocks.AIR) {
            return false;
        }
        return ORES.computeIfAbsent(state, s -> {
            if (block instanceof BlockOre || block instanceof BlockRedstoneOre) {
                return true;
            }
            String path = block.getRegistryName() == null ? "" : block.getRegistryName().getPath();
            return path.endsWith("_ore") || path.startsWith("ore_") || path.contains("_ore_") || path.equals("ore")
                    || hasOreName(s, name -> name.startsWith("ore"));
        });
    }

    // Rock from other mods, by the ore dictionary's "stone" plus at most one word, which leaves out the likes of "stoneGranitePolished"
    static boolean isOreDictStone(IBlockState state) {
        return state.getBlock() != Blocks.AIR && STONES.computeIfAbsent(state, s -> hasOreName(s, name -> STONE_NAME.matcher(name).matches()));
    }

    // Ores and stone keep their item damage equal to their meta, unlike what damageDropped gives for lapis ore
    private static boolean hasOreName(IBlockState state, Predicate<String> test) {
        Block block = state.getBlock();
        Item item = Item.getItemFromBlock(block);
        if (item == Items.AIR) {
            return false;
        }
        for (int id : OreDictionary.getOreIDs(new ItemStack(item, 1, block.getMetaFromState(state)))) {
            if (test.test(OreDictionary.getOreName(id))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        Settings.IceCaves settings = settings();
        if (!settings.enabled || !Settings.allowsDimension(settings.dimensions, world)) {
            return;
        }
        IBlockState packedIce = Blocks.PACKED_ICE.getDefaultState();
        IBlockState calcite = state("calcite");
        int x0 = chunkX * 16 + 8;
        int z0 = chunkZ * 16 + 8;
        // The zones are big, so if none of the corners, the middles of the sides and the middle is in one, the chunk is not
        boolean inZone = false;
        for (int i = 0; i < 9 && !inZone; i++) {
            inZone = isIce(world, x0 + (i % 3) * 8 - (i % 3 == 2 ? 1 : 0), z0 + (i / 3) * 8 - (i / 3 == 2 ? 1 : 0));
        }
        if (!inZone) {
            return;
        }
        boolean[] ice = new boolean[256];
        int[] tops = new int[256];
        int bottom = Math.max(1, settings.minHeight);
        int top = 0;
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15);
            int z = z0 + (i >> 4);
            ice[i] = isIce(world, x, z);
            tops[i] = Math.min(settings.maxHeight, world.getHeight(x, z) - ROCK_ABOVE);
            if (ice[i]) {
                top = Math.max(top, tops[i]);
            }
        }
        if (top < bottom) {
            return;
        }
        this.replaceRock(world, ice, tops, x0, z0, bottom, top, calcite == null ? packedIce : calcite, packedIce);
        this.decorate(world, random, ice, x0, z0, bottom, top);
        MinecraftForge.EVENT_BUS.post(new DecorateCaveEvent(world, random, new ChunkPos(chunkX, chunkZ), ZONE));
    }

    private void replaceRock(World world, boolean[] ice, int[] tops, int x0, int z0, int bottom, int top, IBlockState calcite, IBlockState packedIce) {
        int height = top - bottom + 3;
        boolean[] shell = new boolean[18 * 18 * height];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // Every ore keeps the stone on its six sides, so it stays in a pocket of rock inside the ice, about as big as the stone blob the game
        // wraps each ore of an ice cave in
        for (int lx = -1; lx <= 16; lx++) {
            for (int lz = -1; lz <= 16; lz++) {
                for (int y = bottom - 1; y <= top + 1; y++) {
                    if (isOre(world.getBlockState(pos.setPos(x0 + lx, y, z0 + lz)))) {
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dz = -1; dz <= 1; dz++) {
                                for (int dy = -1; dy <= 1; dy++) {
                                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 1) {
                                        continue;
                                    }
                                    int ax = lx + dx + 1;
                                    int az = lz + dz + 1;
                                    int ay = y + dy - bottom + 1;
                                    if (ax >= 0 && ax < 18 && az >= 0 && az < 18 && ay >= 0 && ay < height) {
                                        shell[(ax * 18 + az) * height + ay] = true;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        long seed = world.getSeed();
        for (int i = 0; i < 256; i++) {
            if (!ice[i]) {
                continue;
            }
            int lx = i & 15;
            int lz = i >> 4;
            for (int y = bottom; y <= tops[i]; y++) {
                if (shell[((lx + 1) * 18 + lz + 1) * height + y - bottom + 1]) {
                    continue;
                }
                pos.setPos(x0 + lx, y, z0 + lz);
                if (!turnsToIce(world.getBlockState(pos))) {
                    continue;
                }
                IBlockState state = band(gradient(seed, pos.getX(), y, pos.getZ()), calcite, packedIce);
                if (state != null) {
                    world.setBlockState(pos, state, 2 | 16);
                }
            }
        }
    }

    private boolean inZone(boolean[] ice, int x0, int z0, int x, int z) {
        int lx = x - x0;
        int lz = z - z0;
        return lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && ice[lz * 16 + lx];
    }

    private BlockPos randomPos(Random random, int x0, int z0, int bottom, int top) {
        return new BlockPos(x0 + random.nextInt(16), bottom + random.nextInt(top - bottom + 1), z0 + random.nextInt(16));
    }

    private void decorate(World world, Random random, boolean[] ice, int x0, int z0, int bottom, int top) {
        Settings.IceCaves settings = settings();
        // The ice_cave_ore_andesite, _diorite and _gravel features: 2 andesite and 2 diorite blobs per chunk low down and gravel all through,
        // only in ice and calcite. Size 33, not the game's 64, so they stay in the loaded chunks
        IBlockState[] blobs = {Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.ANDESITE),
                Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.DIORITE), Blocks.GRAVEL.getDefaultState()};
        for (IBlockState blob : blobs) {
            WorldGenMinable minable = new WorldGenMinable(blob, 33, WorldGenIceCaves::isIceOrCalcite);
            for (int i = 0; i < 2; i++) {
                BlockPos pos = new BlockPos(x0 - 8 + random.nextInt(16), bottom + random.nextInt(top - bottom + 1), z0 - 8 + random.nextInt(16));
                if (inZone(ice, x0, z0, pos.getX() + 8, pos.getZ() + 8)) {
                    minable.generate(world, random, pos);
                }
            }
        }
        for (int i = attempts(random, LARGE_ICICLES); i > 0; i--) {
            BlockPos pos = randomPos(random, x0, z0, bottom, top);
            if (inZone(ice, x0, z0, pos.getX(), pos.getZ())) {
                IceCaveFeatures.largeIcicle(world, random, pos);
            }
        }
        for (int i = attempts(random, SNOW_PATCHES); i > 0; i--) {
            BlockPos center = randomPos(random, x0, z0, bottom, top);
            for (int j = 0; j < 32; j++) {
                BlockPos start = center.add(triangle(random, 4), 0, triangle(random, 4));
                if (!inZone(ice, x0, z0, start.getX(), start.getZ())) {
                    continue;
                }
                BlockPos floor = scanDown(world, start, false);
                if (floor != null && Blocks.SNOW_LAYER.canPlaceBlockAt(world, floor.up())) {
                    world.setBlockState(floor.up(), Blocks.SNOW_LAYER.getDefaultState(), 2);
                }
            }
        }
        IBlockState crystal = state("ice_crystal");
        for (int i = attempts(random, ICE_CRYSTALS); crystal != null && i > 0; i--) {
            BlockPos center = randomPos(random, x0, z0, bottom, top);
            for (int j = 0; j < 2; j++) {
                BlockPos start = center.add(triangle(random, 2), 0, triangle(random, 2));
                if (!inZone(ice, x0, z0, start.getX(), start.getZ())) {
                    continue;
                }
                BlockPos floor = scanDown(world, start, true);
                if (floor != null && world.isAirBlock(floor.up())) {
                    world.setBlockState(floor.up(), crystal, 2);
                }
            }
        }
        IBlockState icicle = state("icicle");
        for (int i = attempts(random, ICICLE_CLUSTERS); icicle != null && i > 0; i--) {
            BlockPos pos = randomPos(random, x0, z0, bottom, top);
            if (inZone(ice, x0, z0, pos.getX(), pos.getZ())) {
                IceCaveFeatures.icicleCluster(world, random, pos, icicle.getBlock());
            }
        }
        IBlockState brittleIce = state("brittle_ice");
        for (int i = attempts(random, CREVASSES); brittleIce != null && i > 0; i--) {
            BlockPos pos = randomPos(random, x0, z0, bottom, top);
            if (!inZone(ice, x0, z0, pos.getX(), pos.getZ()) || !world.isAirBlock(pos)) {
                continue;
            }
            for (int down = 1; down <= 8; down++) {
                BlockPos at = pos.down(down);
                IBlockState state = world.getBlockState(at);
                if (IceCaveFeatures.isCarvable(state)) {
                    IceCaveFeatures.crevasse(world, random, at, brittleIce);
                    break;
                }
                if (!world.isAirBlock(at)) {
                    break;
                }
            }
        }
    }

    // Down through air to packed ice, or to any solid block
    @Nullable
    private static BlockPos scanDown(World world, BlockPos start, boolean packedIceOnly) {
        if (!world.isAirBlock(start)) {
            return null;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(start);
        for (int i = 0; i < 32; i++) {
            pos.move(EnumFacing.DOWN);
            IBlockState state = world.getBlockState(pos);
            if (packedIceOnly ? state.getBlock() == Blocks.PACKED_ICE : state.getMaterial().blocksMovement()) {
                return pos.toImmutable();
            }
            if (!world.isAirBlock(pos)) {
                return null;
            }
        }
        return null;
    }

    // The client does not know the seed, so the server tells it when the fog turns blue
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.world.isRemote || player.ticksExisted % 20 != 0 || !(player instanceof EntityPlayerMP)) {
            return;
        }
        boolean inside = settings().enabled && settings().fog && CavesAPI.getZone(player.world, new BlockPos(player.posX, player.posY + player.getEyeHeight(), player.posZ)) == ZONE;
        Boolean before = IN_CAVE.put(player, inside);
        if (before == null ? inside : before != inside) {
            ModPacketHandler.net.sendTo(new PacketIceCaveFog.Message(inside), (EntityPlayerMP) player);
        }
    }
}
