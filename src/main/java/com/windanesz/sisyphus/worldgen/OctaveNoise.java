package com.windanesz.sisyphus.worldgen;

public final class OctaveNoise {

    // The second noise of each octave runs at a slightly different frequency, as in NormalNoise of the latest Minecraft
    private static final double SECOND_FREQUENCY = 1.0181268882175227D;
    private static final double ROUND_OFF = 33554432.0D;
    private static final double HALF_ROUND_OFF = 16777216.0D;

    private final CavernNoise[] first;
    private final CavernNoise[] second;
    private final double[] frequencies;
    private final double[] factors;

    public OctaveNoise(long worldSeed, String name, int firstOctave, double... amplitudes) {
        int count = amplitudes.length;
        int lowest = -1;
        int highest = -1;
        int used = 0;
        for (int i = 0; i < count; i++) {
            if (amplitudes[i] != 0.0D) {
                if (lowest < 0) {
                    lowest = i;
                }
                highest = i;
                used++;
            }
        }
        double valueFactor = (1.0D / 6.0D) / (0.1D * (1.0D + 1.0D / (highest - lowest + 1)));
        this.first = new CavernNoise[used];
        this.second = new CavernNoise[used];
        this.frequencies = new double[used];
        this.factors = new double[used];
        int octave = 0;
        for (int i = 0; i < count; i++) {
            if (amplitudes[i] != 0.0D) {
                this.first[octave] = new CavernNoise(mix(worldSeed, name.hashCode(), 0, i));
                this.second[octave] = new CavernNoise(mix(worldSeed, name.hashCode(), 1, i));
                this.frequencies[octave] = Math.pow(2.0D, firstOctave + i);
                this.factors[octave] = amplitudes[i] * valueFactor * Math.pow(2.0D, count - 1 - i) / (Math.pow(2.0D, count) - 1.0D);
                octave++;
            }
        }
    }

    public static long mix(long seed, long... parts) {
        long hash = seed;
        for (long part : parts) {
            hash = hash * 6364136223846793005L + part;
        }
        return hash ^ hash >>> 31;
    }

    // The latest Minecraft wraps big coordinates so the noise never reaches the far lands
    static double wrap(double value) {
        return value >= -HALF_ROUND_OFF && value < HALF_ROUND_OFF ? value : value - Math.floor(value / ROUND_OFF + 0.5D) * ROUND_OFF;
    }

    double factor(int octave) {
        return this.factors[octave];
    }

    public double get(double x, double y, double z) {
        double value = 0.0D;
        for (int i = 0; i < this.factors.length; i++) {
            double f = this.frequencies[i];
            double g = f * SECOND_FREQUENCY;
            value += this.factors[i] * (this.first[i].get(wrap(x * f), wrap(y * f), wrap(z * f)) + this.second[i].get(wrap(x * g), wrap(y * g), wrap(z * g)));
        }
        return value;
    }

    public double get(double x, double z) {
        return this.get(x, 0.0D, z);
    }
}
