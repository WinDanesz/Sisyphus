package com.windanesz.sisyphus.api;

import com.google.common.base.Preconditions;

public final class BigCaves {

    private final double openness;
    private final double size;
    private final int minY;
    private final int maxY;
    private final int roof;

    // The same ranges as the big cave settings of the lush caves: openness in percent of the rock, size 1 for halls forty to sixty blocks
    // across, and roof as the least rock left under the ground or sea floor. Heights that leave no room carve nothing
    public BigCaves(double openness, double size, int minY, int maxY, int roof) {
        Preconditions.checkArgument(openness >= 0.0D && openness <= 90.0D && size >= 0.5D && size <= 3.0D && roof >= 3 && roof <= 64,
                "Big caves out of range: openness %s (0-90), size %s (0.5-3), roof %s (3-64)", openness, size, roof);
        this.openness = openness;
        this.size = size;
        this.minY = minY;
        this.maxY = maxY;
        this.roof = roof;
    }

    public double getOpenness() {
        return this.openness;
    }

    public double getSize() {
        return this.size;
    }

    public int getMinY() {
        return this.minY;
    }

    public int getMaxY() {
        return this.maxY;
    }

    public int getRoof() {
        return this.roof;
    }
}
