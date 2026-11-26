package com.windanesz.sisyphus.api;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.Event;

import java.util.Random;

public class DecorateCaveEvent extends Event {

    private final World world;
    private final Random random;
    private final ChunkPos chunkPos;
    private final CaveZone zone;

    // Writes belong in the usual population window, x/z from chunk * 16 + 8 to chunk * 16 + 23, as with Forge's populate events
    public DecorateCaveEvent(World world, Random random, ChunkPos chunkPos, CaveZone zone) {
        this.world = world;
        this.random = random;
        this.chunkPos = chunkPos;
        this.zone = zone;
    }

    public World getWorld() {
        return world;
    }

    public Random getRandom() {
        return random;
    }

    public ChunkPos getChunkPos() {
        return chunkPos;
    }

    public CaveZone getZone() {
        return zone;
    }
}
