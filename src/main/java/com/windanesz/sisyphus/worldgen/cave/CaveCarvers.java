package com.windanesz.sisyphus.worldgen.cave;

import net.minecraft.util.math.MathHelper;

import java.util.BitSet;
import java.util.Random;

public final class CaveCarvers {

    private static final int RANGE = 8;
    // (getRange() * 2 - 1) * 16 of the latest Minecraft's carvers
    private static final int MAX_DISTANCE = 112;
    private static final int PROTECTED_BLOCKS_ON_TOP = 7;
    private static final int CAVE = 0;
    private static final int DEEP_CAVE = 1;
    private static final int CANYON = 2;

    private CaveCarvers() {} // no instances

    static Mask mask(long seed, int chunkX, int chunkZ, int floor, int depth, double tunnelChance, double deepTunnelChance, double canyonChance) {
        Mask mask = new Mask(floor, depth);
        float[] chances = {(float) (tunnelChance / 100.0D), (float) (deepTunnelChance / 100.0D), (float) (canyonChance / 100.0D)};
        Random random = new Random();
        for (int dx = -RANGE; dx <= RANGE; dx++) {
            for (int dz = -RANGE; dz <= RANGE; dz++) {
                int sourceX = chunkX + dx;
                int sourceZ = chunkZ + dz;
                for (int carver = CAVE; carver <= CANYON; carver++) {
                    if (chances[carver] <= 0.0F) {
                        continue;
                    }
                    setLargeFeatureSeed(random, seed + carver, sourceX, sourceZ);
                    if (random.nextFloat() <= chances[carver]) {
                        if (carver == CANYON) {
                            canyon(random, chunkX, chunkZ, sourceX, sourceZ, mask);
                        } else {
                            cave(random, chunkX, chunkZ, sourceX, sourceZ, carver == CAVE ? 180 : 47, mask);
                        }
                    }
                }
            }
        }
        return mask;
    }

    private static void setLargeFeatureSeed(Random random, long seed, int chunkX, int chunkZ) {
        random.setSeed(seed);
        long xScale = random.nextLong();
        long zScale = random.nextLong();
        random.setSeed(chunkX * xScale ^ chunkZ * zScale ^ seed);
    }

    static int veryBiasedToBottom(Random random, int min, int max) {
        return min + random.nextInt(random.nextInt(random.nextInt(max - min + 1) + 1) + 1);
    }

    static float trapezoid(Random random, float min, float max, float plateau) {
        float range = max - min;
        float plateauStart = (range - plateau) / 2.0F;
        float plateauEnd = range - plateauStart;
        return min + random.nextFloat() * plateauEnd + random.nextFloat() * plateauStart;
    }

    static float uniform(Random random, float min, float max) {
        return random.nextFloat() * (max - min) + min;
    }

    private static int uniformInt(Random random, int min, int max) {
        return random.nextInt(max - min + 1) + min;
    }

    private static void cave(Random random, int chunkX, int chunkZ, int sourceX, int sourceZ, int maxY, Mask mask) {
        int count = veryBiasedToBottom(random, 0, 14);
        for (int i = 0; i < count; i++) {
            double x = sourceX * 16 + random.nextInt(16);
            double y = uniformInt(random, mask.floor + 8, maxY);
            double z = sourceZ * 16 + random.nextInt(16);
            double horizontalRadiusMultiplier = uniform(random, 0.7F, 1.4F);
            double verticalRadiusMultiplier = uniform(random, 0.8F, 1.3F);
            double floorLevel = uniform(random, -1.0F, -0.4F);
            Skip skip = (xd, yd, zd, worldY) -> yd <= floorLevel || xd * xd + yd * yd + zd * zd >= 1.0D;
            int tunnels = 1;
            if (random.nextInt(4) == 0) {
                double yScale = uniform(random, 0.1F, 0.9F);
                float thickness = 1.0F + random.nextFloat() * 6.0F;
                double horizontalRadius = 1.5D + MathHelper.sin((float) (Math.PI / 2.0D)) * thickness;
                carveEllipsoid(chunkX, chunkZ, x + 1.0D, y, z, horizontalRadius, horizontalRadius * yScale, mask, skip);
                tunnels += random.nextInt(4);
            }
            for (int j = 0; j < tunnels; j++) {
                float horizontalRotation = random.nextFloat() * (float) (Math.PI * 2.0D);
                float verticalRotation = (random.nextFloat() - 0.5F) / 4.0F;
                float thickness = trapezoid(random, 0.0F, 3.0F, 1.0F);
                if (random.nextInt(10) == 0) {
                    thickness *= random.nextFloat() * random.nextFloat() * 3.0F + 1.0F;
                }
                int distance = MAX_DISTANCE - random.nextInt(MAX_DISTANCE / 4);
                tunnel(chunkX, chunkZ, random.nextLong(), x, y, z, horizontalRadiusMultiplier, verticalRadiusMultiplier, thickness, horizontalRotation,
                        verticalRotation, 0, distance, 1.0D, mask, skip);
            }
        }
    }

    private static void tunnel(int chunkX, int chunkZ, long seed, double x, double y, double z, double horizontalRadiusMultiplier, double verticalRadiusMultiplier,
                               float thickness, float horizontalRotation, float verticalRotation, int step, int distance, double yScale, Mask mask, Skip skip) {
        Random random = new Random(seed);
        int splitPoint = random.nextInt(distance / 2) + distance / 4;
        boolean steep = random.nextInt(6) == 0;
        float yRota = 0.0F;
        float xRota = 0.0F;
        for (int currentStep = step; currentStep < distance; currentStep++) {
            double horizontalRadius = 1.5D + MathHelper.sin((float) Math.PI * currentStep / distance) * thickness;
            double verticalRadius = horizontalRadius * yScale;
            float cosX = MathHelper.cos(verticalRotation);
            x += MathHelper.cos(horizontalRotation) * cosX;
            y += MathHelper.sin(verticalRotation);
            z += MathHelper.sin(horizontalRotation) * cosX;
            verticalRotation *= steep ? 0.92F : 0.7F;
            verticalRotation += xRota * 0.1F;
            horizontalRotation += yRota * 0.1F;
            xRota *= 0.9F;
            yRota *= 0.75F;
            xRota += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
            yRota += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
            if (currentStep == splitPoint && thickness > 1.0F) {
                tunnel(chunkX, chunkZ, random.nextLong(), x, y, z, horizontalRadiusMultiplier, verticalRadiusMultiplier, random.nextFloat() * 0.5F + 0.5F,
                        horizontalRotation - (float) (Math.PI / 2.0D), verticalRotation / 3.0F, currentStep, distance, 1.0D, mask, skip);
                tunnel(chunkX, chunkZ, random.nextLong(), x, y, z, horizontalRadiusMultiplier, verticalRadiusMultiplier, random.nextFloat() * 0.5F + 0.5F,
                        horizontalRotation + (float) (Math.PI / 2.0D), verticalRotation / 3.0F, currentStep, distance, 1.0D, mask, skip);
                return;
            }
            if (random.nextInt(4) != 0) {
                if (!canReach(chunkX, chunkZ, x, z, currentStep, distance, thickness)) {
                    return;
                }
                carveEllipsoid(chunkX, chunkZ, x, y, z, horizontalRadius * horizontalRadiusMultiplier, verticalRadius * verticalRadiusMultiplier, mask, skip);
            }
        }
    }

    private static void canyon(Random random, int chunkX, int chunkZ, int sourceX, int sourceZ, Mask mask) {
        double x = sourceX * 16 + random.nextInt(16);
        int y = uniformInt(random, 10, 67);
        double z = sourceZ * 16 + random.nextInt(16);
        float horizontalRotation = random.nextFloat() * (float) (Math.PI * 2.0D);
        float verticalRotation = uniform(random, -0.125F, 0.125F);
        double yScale = 3.0D;
        float thickness = trapezoid(random, 0.0F, 6.0F, 2.0F);
        int distance = (int) (MAX_DISTANCE * uniform(random, 0.75F, 1.0F));
        canyonTunnel(chunkX, chunkZ, random.nextLong(), x, y, z, thickness, horizontalRotation, verticalRotation, distance, yScale, mask);
    }

    private static void canyonTunnel(int chunkX, int chunkZ, long seed, double x, double y, double z, float thickness, float horizontalRotation, float verticalRotation,
                                     int distance, double yScale, Mask mask) {
        Random random = new Random(seed);
        // One width per block of the world's height, counted from the floor
        float[] widths = new float[mask.depth];
        float width = 1.0F;
        for (int i = 0; i < mask.depth; i++) {
            if (i == 0 || random.nextInt(3) == 0) {
                width = 1.0F + random.nextFloat() * random.nextFloat();
            }
            widths[i] = width * width;
        }
        Skip skip = (xd, yd, zd, worldY) -> (xd * xd + zd * zd) * widths[worldY - mask.floor - 1] + yd * yd / 6.0D >= 1.0D;
        float yRota = 0.0F;
        float xRota = 0.0F;
        for (int currentStep = 0; currentStep < distance; currentStep++) {
            double horizontalRadius = 1.5D + MathHelper.sin(currentStep * (float) Math.PI / distance) * thickness;
            double verticalRadius = horizontalRadius * yScale;
            horizontalRadius *= uniform(random, 0.75F, 1.0F);
            float verticalMultiplier = 1.0F - Math.abs(0.5F - (float) currentStep / (float) distance) * 2.0F;
            float factor = 1.0F + 0.0F * verticalMultiplier;
            verticalRadius = factor * verticalRadius * uniform(random, 0.75F, 1.0F);
            float xc = MathHelper.cos(verticalRotation);
            float xs = MathHelper.sin(verticalRotation);
            x += MathHelper.cos(horizontalRotation) * xc;
            y += xs;
            z += MathHelper.sin(horizontalRotation) * xc;
            verticalRotation *= 0.7F;
            verticalRotation += xRota * 0.05F;
            horizontalRotation += yRota * 0.05F;
            xRota *= 0.8F;
            yRota *= 0.5F;
            xRota += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
            yRota += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
            if (random.nextInt(4) != 0) {
                if (!canReach(chunkX, chunkZ, x, z, currentStep, distance, thickness)) {
                    return;
                }
                carveEllipsoid(chunkX, chunkZ, x, y, z, horizontalRadius, verticalRadius, mask, skip);
            }
        }
    }

    private static boolean canReach(int chunkX, int chunkZ, double x, double z, int currentStep, int totalSteps, float thickness) {
        double xd = x - (chunkX * 16 + 8);
        double zd = z - (chunkZ * 16 + 8);
        double remaining = totalSteps - currentStep;
        double reach = thickness + 2.0F + 16.0F;
        return xd * xd + zd * zd - remaining * remaining <= reach * reach;
    }

    private static void carveEllipsoid(int chunkX, int chunkZ, double x, double y, double z, double horizontalRadius, double verticalRadius, Mask mask, Skip skip) {
        double maxDelta = 16.0D + horizontalRadius * 2.0D;
        if (Math.abs(x - (chunkX * 16 + 8)) > maxDelta || Math.abs(z - (chunkZ * 16 + 8)) > maxDelta) {
            return;
        }
        int minX = chunkX * 16;
        int minZ = chunkZ * 16;
        int minXIndex = Math.max(MathHelper.floor(x - horizontalRadius) - minX - 1, 0);
        int maxXIndex = Math.min(MathHelper.floor(x + horizontalRadius) - minX, 15);
        int minY = Math.max(MathHelper.floor(y - verticalRadius) - 1, mask.minY);
        int maxY = Math.min(MathHelper.floor(y + verticalRadius) + 1, mask.maxY);
        int minZIndex = Math.max(MathHelper.floor(z - horizontalRadius) - minZ - 1, 0);
        int maxZIndex = Math.min(MathHelper.floor(z + horizontalRadius) - minZ, 15);
        for (int xIndex = minXIndex; xIndex <= maxXIndex; xIndex++) {
            double xd = (minX + xIndex + 0.5D - x) / horizontalRadius;
            for (int zIndex = minZIndex; zIndex <= maxZIndex; zIndex++) {
                double zd = (minZ + zIndex + 0.5D - z) / horizontalRadius;
                if (xd * xd + zd * zd >= 1.0D) {
                    continue;
                }
                for (int worldY = maxY; worldY > minY; worldY--) {
                    double yd = (worldY - 0.5D - y) / verticalRadius;
                    if (!skip.shouldSkip(xd, yd, zd, worldY)) {
                        mask.carve(xIndex, worldY, zIndex);
                    }
                }
            }
        }
    }

    private interface Skip {

        boolean shouldSkip(double xd, double yd, double zd, int y);
    }

    static final class Mask {

        final int floor;
        final int depth;
        final int minY;
        final int maxY;
        final BitSet bits = new BitSet();

        Mask(int floor, int depth) {
            this.floor = floor;
            this.depth = depth;
            this.minY = floor + 1;
            this.maxY = floor + depth - 1 - PROTECTED_BLOCKS_ON_TOP;
        }

        void carve(int lx, int y, int lz) {
            this.bits.set((lx * 16 + lz) * this.depth + y - this.floor);
        }
    }
}
