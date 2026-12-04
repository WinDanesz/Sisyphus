package com.windanesz.sisyphus.integration.deeperdepths;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;

public final class SBDeeperDepthsIntegration {

    public static final String DEEPER_DEPTHS_MOD_ID = "deeperdepths";

    private static final ResourceLocation DEEPSLATE = new ResourceLocation(DEEPER_DEPTHS_MOD_ID, "deepslate");
    private static final ResourceLocation REINFORCED_DEEPSLATE = new ResourceLocation(DEEPER_DEPTHS_MOD_ID, "reinforced_deepslate");

    private static boolean loaded;

    @Nullable
    private static Block deepslate;
    @Nullable
    private static Block reinforcedDeepslate;

    private SBDeeperDepthsIntegration() {
    } // no instances

    public static void init() {
        loaded = Loader.isModLoaded(DEEPER_DEPTHS_MOD_ID);
    }

    // For tests
    static void setLoaded(boolean installed) {
        loaded = installed;
    }

    public static boolean enabled() {
        return Settings.compatibility.yieldToDeeperDepths && loaded;
    }

    /**
     * Whether this mod registers its own deepslate building blocks. Its deepslate ores and the deepslate layer stay either way.
     */
    public static boolean ownDeepslateBlocks() {
        return Settings.deepslate.enableDeepslate && !enabled();
    }

    @Nullable
    public static Block deepslate() {
        if (!enabled()) {
            return ModBlocks.deepslate;
        }
        if (deepslate == null) {
            deepslate = orNull(Block.REGISTRY.getObject(DEEPSLATE));
        }
        return deepslate;
    }

    @Nullable
    public static Block reinforcedDeepslate() {
        if (!enabled()) {
            return ModBlocks.reinforced_deepslate;
        }
        if (reinforcedDeepslate == null) {
            reinforcedDeepslate = orNull(Block.REGISTRY.getObject(REINFORCED_DEEPSLATE));
        }
        return reinforcedDeepslate;
    }

    @Nullable
    private static Block orNull(Block block) {
        return block == Blocks.AIR ? null : block;
    }
}
