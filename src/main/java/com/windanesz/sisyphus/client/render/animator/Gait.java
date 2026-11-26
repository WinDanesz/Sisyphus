package com.windanesz.sisyphus.client.render.animator;

import net.minecraft.entity.Entity;

public final class Gait {

    private Gait() {
    }

    public static double speed(Entity entity) {
        double dx = entity.posX - entity.prevPosX;
        double dz = entity.posZ - entity.prevPosZ;
        double speed = Math.sqrt(dx * dx + dz * dz) * 20.0D;
        // Position jitter on an idle mob would otherwise twitch its legs
        return speed < 0.4D ? 0.0D : speed;
    }
}
