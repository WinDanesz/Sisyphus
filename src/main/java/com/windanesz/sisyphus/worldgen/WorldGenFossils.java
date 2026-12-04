package com.windanesz.sisyphus.worldgen;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.template.BlockRotationProcessor;
import net.minecraft.world.gen.structure.template.ITemplateProcessor;
import net.minecraft.world.gen.structure.template.PlacementSettings;
import net.minecraft.world.gen.structure.template.Template;
import net.minecraft.world.gen.structure.template.TemplateManager;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.Random;

public final class WorldGenFossils {

    // 1.12's own templates, the same block for block as those of the latest Minecraft
    private static final String[] NAMES = {"spine_01", "spine_02", "spine_03", "spine_04", "skull_01", "skull_02", "skull_03", "skull_04"};
    private static final int MAX_EMPTY_CORNERS = 4;

    private WorldGenFossils() {
    } // no instances

    @SubscribeEvent
    public static void onDecorate(DecorateBiomeEvent.Decorate event) {
        if (event.getType() != DecorateBiomeEvent.Decorate.EventType.FOSSIL || !Settings.worldGeneration.fossils.enabled) {
            return;
        }
        event.setResult(Event.Result.DENY);
        Settings.Fossils settings = Settings.worldGeneration.fossils;
        World world = event.getWorld();
        Random rand = event.getRand();
        ChunkPos chunk = event.getChunkPos();
        int shift = TerrainShiftManager.of(world);
        int x0 = chunk.x * 16 + 8;
        int z0 = chunk.z * 16 + 8;
        if (settings.rarity > 0 && rand.nextInt(settings.rarity) == 0) {
            place(world, rand, x0, z0, settings.minHeight + shift, world.getHeight() - 1, false);
        }
        if (settings.deepRarity > 0 && rand.nextInt(settings.deepRarity) == 0) {
            place(world, rand, x0, z0, settings.deepMinHeight + shift, settings.deepMaxHeight + shift, true);
        }
    }

    public static boolean place(World world, Random rand, int x0, int z0, int lowY, int highY, boolean diamonds) {
        int top = world.getHeight() - 1;
        lowY = Math.max(lowY, 0);
        highY = Math.min(highY, top);
        MinecraftServer server = world.getMinecraftServer();
        if (lowY > highY || server == null) {
            return false;
        }
        Rotation rotation = Rotation.values()[rand.nextInt(Rotation.values().length)];
        String name = NAMES[rand.nextInt(NAMES.length)];
        TemplateManager templates = world.getSaveHandler().getStructureTemplateManager();
        Template base = templates.getTemplate(server, new ResourceLocation("fossils/fossil_" + name));
        Template overlay = templates.getTemplate(server, new ResourceLocation("fossils/fossil_" + name + "_coal"));
        BlockPos size = base.transformedSize(rotation);
        int lowX = x0 + rand.nextInt(16 - size.getX() + 1);
        int lowZ = z0 + rand.nextInt(16 - size.getZ() + 1);
        int lowest = lowY + rand.nextInt(highY - lowY + 1);
        for (int x = lowX; x < lowX + size.getX(); x++) {
            for (int z = lowZ; z < lowZ + size.getZ(); z++) {
                lowest = Math.min(lowest, oceanFloor(world, x, z));
            }
        }
        int targetY = Math.max(lowest - 15 - rand.nextInt(10), 10);
        if (emptyCorners(world, lowX, targetY, lowZ, size) > MAX_EMPTY_CORNERS) {
            return false;
        }
        BlockPos targetPos = base.getZeroPositionWithTransform(new BlockPos(lowX, targetY, lowZ), Mirror.NONE, rotation);
        PlacementSettings placement = new PlacementSettings().setRotation(rotation).setRandom(rand)
                .setBoundingBox(new StructureBoundingBox(x0, 0, z0, x0 + 15, top, z0 + 15));
        placement.setIntegrity(0.9F);
        base.addBlocksToWorld(world, targetPos, new Processor(targetPos, placement, false), placement, WorldGenDeepslate.SET_FLAGS);
        placement.setIntegrity(0.1F);
        overlay.addBlocksToWorld(world, targetPos, new Processor(targetPos, placement, diamonds), placement, WorldGenDeepslate.SET_FLAGS);
        return true;
    }

    // The highest block that blocks movement, so water doesn't count, as OCEAN_FLOOR_WG of the latest Minecraft
    private static int oceanFloor(World world, int x, int z) {
        int y = world.getHeight(x, z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        while (y > 0 && !world.getBlockState(pos.setPos(x, y - 1, z)).getMaterial().blocksMovement()) {
            y--;
        }
        return y;
    }

    private static int emptyCorners(World world, int x, int y, int z, BlockPos size) {
        int empty = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx : new int[]{0, size.getX() - 1}) {
            for (int dy : new int[]{0, size.getY() - 1}) {
                for (int dz : new int[]{0, size.getZ() - 1}) {
                    Material material = world.getBlockState(pos.setPos(x + dx, y + dy, z + dz)).getMaterial();
                    if (material == Material.AIR || material == Material.WATER || material == Material.LAVA) {
                        empty++;
                    }
                }
            }
        }
        return empty;
    }

    private static boolean isProtected(Block block) {
        Block reinforced = ModBlocks.get("reinforced_deepslate");
        return block == Blocks.BEDROCK || block == Blocks.MOB_SPAWNER || block == Blocks.CHEST || block == Blocks.END_PORTAL_FRAME
                || (reinforced != Blocks.AIR && block == reinforced);
    }

    private static class Processor implements ITemplateProcessor {

        private final BlockRotationProcessor integrity;
        private final boolean diamonds;

        Processor(BlockPos pos, PlacementSettings settings, boolean diamonds) {
            this.integrity = new BlockRotationProcessor(pos, settings);
            this.diamonds = diamonds;
        }

        @Nullable
        @Override
        public Template.BlockInfo processBlock(World world, BlockPos pos, Template.BlockInfo info) {
            if (isProtected(world.getBlockState(pos).getBlock())) {
                return null;
            }
            Template.BlockInfo kept = integrity.processBlock(world, pos, info);
            if (kept != null && diamonds && kept.blockState.getBlock() == Blocks.COAL_ORE) {
                // WorldGenDeepslate turns it into deepslate diamond ore after the decoration, as it does every other ore
                return new Template.BlockInfo(kept.pos, Blocks.DIAMOND_ORE.getDefaultState(), null);
            }
            return kept;
        }
    }
}
