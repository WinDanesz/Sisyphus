package com.windanesz.sisyphus.capability;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.entity.living.EntityFrostbite;
import com.windanesz.sisyphus.entity.living.EntityStrider;
import com.windanesz.sisyphus.packet.ModPacketHandler;
import com.windanesz.sisyphus.packet.PacketFreezeSync;
import com.windanesz.sisyphus.registry.ModPotions;
import com.windanesz.sisyphus.registry.ModSounds;
import com.windanesz.sisyphus.util.MobConversion;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityHusk;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityPolarBear;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityStray;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.PotionColorCalculationEvent;
import net.minecraftforge.event.entity.living.PotionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The freeze meter of Deep Freeze, which 1.12 does not have: the Freezing effect fills it by a tick each tick, up to seven seconds, and it
 * drains by two a tick otherwise. A mob slows down as it fills and takes damage every two seconds while it is full.
 */
@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public class FreezeCapability implements INBTSerializable<NBTTagCompound> {

    @CapabilityInject(FreezeCapability.class)
    public static Capability<FreezeCapability> FREEZE = null;

    public static final int TICKS_TO_FREEZE = 140;
    public static final DamageSource FREEZE_DAMAGE = new DamageSource("sisyphus.freeze").setDamageBypassesArmor();
    private static final ResourceLocation KEY = new ResourceLocation(SisyphusBackport.MODID, "freeze");
    private static final UUID SLOWDOWN = UUID.fromString("1eaf83ff-7207-4596-b37a-d7a07b3ec4ce");
    private static final int HURT_INTERVAL = 40;
    private static final float DAMAGE = 1.5F;
    private static final float EXTRA_DAMAGE = 5.0F;
    private static final double MAX_SLOWDOWN = 0.05D;
    private static final int TIME_TO_START_CONVERTING = 140;
    private static final int CONVERSION_TIME = 300;

    private static boolean hurtingNow;

    private int ticksFrozen;
    // On the client: whether the mob shows the effect, for its particles
    private boolean hasEffect;
    // Set by powder snow while the mob is in it, and read on its next tick
    private boolean inPowderSnow;
    // Zombies, husks and skeletons left in powder snow turn into frostbites, zombies and strays
    private int freezingTime = -1;
    private int conversionTime = -1;
    // On the client: whether the mob shakes as it converts
    private boolean converting;
    private boolean sentConverting;
    private int sentTicks = -1;
    private boolean sentFull;
    private boolean sentEffect;

    public FreezeCapability() {
    }

    public static void register() {
        CapabilityManager.INSTANCE.register(FreezeCapability.class, new Capability.IStorage<FreezeCapability>() {
            @Nullable
            @Override
            public NBTBase writeNBT(Capability<FreezeCapability> capability, FreezeCapability instance, EnumFacing side) {
                return null;
            }

            @Override
            public void readNBT(Capability<FreezeCapability> capability, FreezeCapability instance, EnumFacing side, NBTBase nbt) {
            }
        }, FreezeCapability::new);
    }

    @Nullable
    public static FreezeCapability get(@Nullable Entity entity) {
        return FREEZE != null && entity != null && entity.hasCapability(FREEZE, null) ? entity.getCapability(FREEZE, null) : null;
    }

    public int getTicksFrozen() {
        return this.ticksFrozen;
    }

    public float getPercentFrozen() {
        return Math.min(this.ticksFrozen, TICKS_TO_FREEZE) / (float) TICKS_TO_FREEZE;
    }

    public boolean isFullyFrozen() {
        return this.ticksFrozen >= TICKS_TO_FREEZE;
    }

    public boolean hasEffect() {
        return this.hasEffect;
    }

    public void markInPowderSnow() {
        this.inPowderSnow = true;
    }

    public boolean isConverting() {
        return this.converting;
    }

    public void setFromServer(int ticksFrozen, boolean hasEffect, boolean converting) {
        this.ticksFrozen = ticksFrozen;
        this.hasEffect = hasEffect;
        this.converting = converting;
    }

    @Override
    public NBTTagCompound serializeNBT() {
        NBTTagCompound compound = new NBTTagCompound();
        if (this.ticksFrozen > 0) {
            compound.setInteger("TicksFrozen", this.ticksFrozen);
        }
        compound.setInteger("FreezingTime", this.freezingTime);
        compound.setInteger("ConversionTime", this.conversionTime);
        return compound;
    }

    @Override
    public void deserializeNBT(NBTTagCompound compound) {
        this.ticksFrozen = compound.getInteger("TicksFrozen");
        this.freezingTime = compound.hasKey("FreezingTime") ? compound.getInteger("FreezingTime") : -1;
        this.conversionTime = compound.hasKey("ConversionTime") ? compound.getInteger("ConversionTime") : -1;
    }

    public static boolean isImmune(EntityLivingBase entity) {
        return entity.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD || entity instanceof EntityPolarBear || entity instanceof EntitySnowman;
    }

    private static boolean canFreeze(EntityLivingBase entity) {
        return !isImmune(entity) && !entity.isBurning() && !(entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator()) && !wearsLeather(entity);
    }

    // Any piece of leather armor keeps the cold out, as with powder snow
    private static boolean wearsLeather(EntityLivingBase entity) {
        for (ItemStack stack : entity.getArmorInventoryList()) {
            if (stack.getItem() instanceof ItemArmor && ((ItemArmor) stack.getItem()).getArmorMaterial() == ItemArmor.ArmorMaterial.LEATHER) {
                return true;
            }
        }
        return false;
    }

    // Only these exact mobs, not zombie villagers, pigmen, strays or wither skeletons
    @Nullable
    private static EntityLiving convertsInto(EntityLivingBase entity) {
        if (!Settings.buildingBlocks.enablePowderSnow) {
            return null;
        }
        if (entity.getClass() == EntityZombie.class) {
            return Settings.mobs.enableFrostbite ? new EntityFrostbite(entity.world) : null;
        }
        if (entity.getClass() == EntityHusk.class) {
            return new EntityZombie(entity.world);
        }
        return entity.getClass() == EntitySkeleton.class ? new EntityStray(entity.world) : null;
    }

    private static void convertInPowderSnow(EntityLivingBase entity, FreezeCapability freeze, boolean snow) {
        if (!(entity instanceof EntityLiving) || ((EntityLiving) entity).isAIDisabled()) {
            return;
        }
        if (!snow || wearsLeather(entity)) {
            freeze.freezingTime = -1;
            freeze.conversionTime = -1;
            return;
        }
        if (freeze.conversionTime >= 0) {
            if (--freeze.conversionTime < 0) {
                EntityLiving into = convertsInto(entity);
                if (into != null) {
                    float pitch = entity instanceof EntityZombie && !(entity instanceof EntityHusk) ? entity.getRNG().nextFloat() * 0.1F + 0.9F
                            : (entity.getRNG().nextFloat() - entity.getRNG().nextFloat()) * 0.2F + 1.0F;
                    MobConversion.convert((EntityLiving) entity, into, ModSounds.event(conversionSound(entity)), pitch);
                }
            }
        } else if (++freeze.freezingTime >= TIME_TO_START_CONVERTING && convertsInto(entity) != null) {
            freeze.conversionTime = CONVERSION_TIME;
        }
    }

    private static String conversionSound(EntityLivingBase entity) {
        if (entity instanceof EntityHusk) {
            return "entity.husk.converted_to_zombie";
        }
        return entity instanceof EntitySkeleton ? "entity.skeleton.converted_to_stray" : "entity.zombie.converted_to_frostbite";
    }

    private static boolean takesExtraDamage(EntityLivingBase entity) {
        return entity instanceof EntityBlaze || entity instanceof EntityMagmaCube || entity instanceof EntityStrider;
    }

    @SubscribeEvent
    public static void onAttach(AttachCapabilitiesEvent<Entity> event) {
        if ((Settings.items.enableFreezing || Settings.buildingBlocks.enablePowderSnow) && event.getObject() instanceof EntityLivingBase) {
            event.addCapability(KEY, new Provider());
        }
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote) {
            return;
        }
        FreezeCapability freeze = get(entity);
        if (freeze == null) {
            return;
        }
        boolean effect = Settings.items.enableFreezing && entity.isPotionActive(ModPotions.FREEZING);
        boolean snow = freeze.inPowderSnow;
        freeze.inPowderSnow = false;
        boolean canFreeze = canFreeze(entity);
        // Powder snow and the effect each add a tick, as in the game
        if (canFreeze && (effect || snow)) {
            freeze.ticksFrozen = Math.min(TICKS_TO_FREEZE, freeze.ticksFrozen + (effect ? 1 : 0) + (snow ? 1 : 0));
        } else {
            freeze.ticksFrozen = Math.max(0, freeze.ticksFrozen - 2);
        }
        updateSlowdown(entity, freeze);
        if (freeze.freezingTime >= 0 || snow) {
            convertInPowderSnow(entity, freeze, snow);
            if (entity.isDead) {
                return;
            }
        }
        if (entity.ticksExisted % HURT_INTERVAL == 0 && freeze.isFullyFrozen() && canFreeze) {
            float damage = effect ? DAMAGE : 1.0F;
            hurtingNow = true;
            entity.attackEntityFrom(FREEZE_DAMAGE, takesExtraDamage(entity) ? damage * EXTRA_DAMAGE : damage);
            hurtingNow = false;
        }
        sync(entity, freeze, effect);
    }

    private static void updateSlowdown(EntityLivingBase entity, FreezeCapability freeze) {
        IAttributeInstance speed = entity.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        AttributeModifier old = speed.getModifier(SLOWDOWN);
        double amount = -MAX_SLOWDOWN * freeze.getPercentFrozen();
        if (old != null && (freeze.ticksFrozen == 0 || old.getAmount() != amount)) {
            speed.removeModifier(SLOWDOWN);
            old = null;
        }
        if (old == null && freeze.ticksFrozen > 0) {
            speed.applyModifier(new AttributeModifier(SLOWDOWN, "Freezing slowdown", amount, 0).setSaved(false));
        }
    }

    // The player sees their own meter; everyone around only needs to know whether a mob shakes and shows the effect
    private static void sync(EntityLivingBase entity, FreezeCapability freeze, boolean effect) {
        boolean converting = freeze.conversionTime >= 0;
        PacketFreezeSync.Message message = new PacketFreezeSync.Message(entity.getEntityId(), freeze.ticksFrozen, effect, converting);
        boolean full = freeze.isFullyFrozen();
        boolean toTrackers = full != freeze.sentFull || effect != freeze.sentEffect || converting != freeze.sentConverting;
        if (entity instanceof EntityPlayerMP && (freeze.ticksFrozen != freeze.sentTicks || toTrackers)) {
            ModPacketHandler.net.sendTo(message, (EntityPlayerMP) entity);
        }
        if (toTrackers) {
            ModPacketHandler.net.sendToAllTracking(message, entity);
        }
        freeze.sentTicks = freeze.ticksFrozen;
        freeze.sentFull = full;
        freeze.sentEffect = effect;
        freeze.sentConverting = converting;
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        FreezeCapability freeze = get(event.getTarget());
        if (freeze != null && event.getEntityPlayer() instanceof EntityPlayerMP && (freeze.sentFull || freeze.sentEffect || freeze.sentConverting)) {
            ModPacketHandler.net.sendTo(new PacketFreezeSync.Message(event.getTarget().getEntityId(), freeze.ticksFrozen, freeze.sentEffect,
                    freeze.sentConverting),
                    (EntityPlayerMP) event.getEntityPlayer());
        }
    }

    @SubscribeEvent
    public static void onPotionApplicable(PotionEvent.PotionApplicableEvent event) {
        if (event.getPotionEffect().getPotion() == ModPotions.FREEZING && isImmune(event.getEntityLiving())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onPotionAdded(PotionEvent.PotionAddedEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (event.getPotionEffect().getPotion() == ModPotions.FREEZING && event.getOldPotionEffect() == null && !entity.world.isRemote) {
            entity.world.playSound(null, entity.posX, entity.posY, entity.posZ, ModSounds.event("event.mob_effect.freezing"), entity.getSoundCategory(), 1.0F,
                    1.0F);
        }
    }

    // Freezing shows its own snowflakes instead of the swirls of the other effects
    @SubscribeEvent
    public static void onPotionColor(PotionColorCalculationEvent event) {
        List<PotionEffect> others = new ArrayList<>();
        boolean freezing = false;
        for (PotionEffect effect : event.getEffects()) {
            if (effect.getPotion() == ModPotions.FREEZING) {
                freezing = true;
            } else if (effect.doesShowParticles()) {
                others.add(effect);
            }
        }
        if (freezing) {
            event.setColor(others.isEmpty() ? 0 : PotionUtils.getPotionColorFromEffectList(others));
        }
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundAtEntityEvent event) {
        if (hurtingNow && event.getSound() == SoundEvents.ENTITY_PLAYER_HURT) {
            event.setSound(ModSounds.event("entity.player.hurt_freeze"));
        }
    }

    public static final class Provider implements ICapabilitySerializable<NBTTagCompound> {

        private final FreezeCapability instance = new FreezeCapability();

        @Override
        public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing facing) {
            return capability == FREEZE;
        }

        @Nullable
        @Override
        public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing) {
            return capability == FREEZE ? FREEZE.cast(this.instance) : null;
        }

        @Override
        public NBTTagCompound serializeNBT() {
            return this.instance.serializeNBT();
        }

        @Override
        public void deserializeNBT(NBTTagCompound compound) {
            this.instance.deserializeNBT(compound);
        }
    }
}
