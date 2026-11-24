package com.windanesz.sisyphus.util;

import net.minecraft.entity.EntityLiving;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;

/**
 * Turns one mob into another, as the game converts zombies and skeletons: the new mob keeps the place, equipment with its drop chances,
 * age, name, persistence, AI and invulnerability of the old one.
 */
public final class MobConversion {

    private static final String[] KEPT = {"HandItems", "ArmorItems", "HandDropChances", "ArmorDropChances", "CustomName", "CustomNameVisible",
            "PersistenceRequired", "NoAI", "Invulnerable", "IsBaby", "LeftHanded"};

    private MobConversion() {
    } // no instances

    public static void convert(EntityLiving from, EntityLiving into, SoundEvent sound, float pitch) {
        into.copyLocationAndAnglesFrom(from);
        NBTTagCompound old = from.writeToNBT(new NBTTagCompound());
        NBTTagCompound tag = into.writeToNBT(new NBTTagCompound());
        for (String key : KEPT) {
            if (old.hasKey(key)) {
                tag.setTag(key, old.getTag(key).copy());
            }
        }
        into.readFromNBT(tag);
        from.world.removeEntity(from);
        from.world.spawnEntity(into);
        from.world.playSound(null, into.posX, into.posY, into.posZ, sound, SoundCategory.HOSTILE, 2.0F, pitch);
    }
}
