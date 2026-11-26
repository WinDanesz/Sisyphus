package com.windanesz.sisyphus.integration.expandedheight;

import com.windanesz.sisyphus.Settings;
import net.minecraftforge.fml.common.Loader;

public final class SBExpandedHeightIntegration {

    public static final String EXPANDED_HEIGHT_MOD_ID = "expandedheight";

    private static boolean loaded;

    private SBExpandedHeightIntegration() {
    } // no instances

    public static void init() {
        loaded = Loader.isModLoaded(EXPANDED_HEIGHT_MOD_ID);
    }

    public static boolean enabled() {
        return Settings.compatibility.expandedWorldHeightIntegration && loaded;
    }
}
