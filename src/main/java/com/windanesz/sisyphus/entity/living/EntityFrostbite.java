package com.windanesz.sisyphus.entity.living;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.entity.projectile.EntityIceBall;
import com.windanesz.sisyphus.registry.ModItems;
import com.windanesz.sisyphus.registry.ModPotions;
import com.windanesz.sisyphus.registry.ModSounds;
import com.windanesz.sisyphus.util.MobConversion;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackRanged;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAIMoveThroughVillage;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIZombieAttack;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * The zombie of the ice caves and snowy biomes, from Deep Freeze. Its hits freeze, a quarter of them throw ice balls from afar, and it turns
 * back into a zombie when it drowns.
 */
public class EntityFrostbite extends EntityZombie implements IRangedAttackMob {

    public static final ResourceLocation LOOT_TABLE = new ResourceLocation(SisyphusBackport.MODID, "entities/frostbite");
    private static final DataParameter<Boolean> CONVERTING = EntityDataManager.createKey(EntityFrostbite.class, DataSerializers.BOOLEAN);
    private static final int FREEZING_TICKS_ON_HIT = 60;
    private static final int MELEE_INTERVAL = 30;
    private static final int TIME_IN_WATER = 600;
    private static final int CONVERSION_TIME = 300;
    private static final float THROW_SPEED = 1.6F;

    private boolean ranged;
    private int inWaterTime = -1;
    private int conversionTime = -1;

    public EntityFrostbite(World world) {
        super(world);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(CONVERTING, false);
    }

    @Override
    protected void initEntityAI() {
        super.initEntityAI();
        // The zombie's melee attack is replaced by a slower one and the ranged attack goes before it
        this.tasks.taskEntries.removeIf(entry -> entry.action instanceof EntityAIZombieAttack);
        // Between throws, in ticks: 3 seconds on easy, 1 to 2 on normal, 0.75 to 1.5 on hard
        EnumDifficulty difficulty = this.world.getDifficulty();
        int min = difficulty == EnumDifficulty.EASY ? 60 : difficulty == EnumDifficulty.HARD ? 15 : 20;
        int max = difficulty == EnumDifficulty.EASY ? 60 : difficulty == EnumDifficulty.HARD ? 30 : 40;
        this.tasks.addTask(1, new AIThrowIceBalls(this, min, max));
        this.tasks.addTask(2, new AIMeleeAttack(this));
    }

    @Override
    protected void applyEntityAI() {
        this.tasks.addTask(6, new EntityAIMoveThroughVillage(this, 1.0D, false));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, true, EntityPigZombie.class));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class, true));
        this.targetTasks.addTask(3, new EntityAINearestAttackableTarget<>(this, EntityVillager.class, false));
        this.targetTasks.addTask(3, new EntityAINearestAttackableTarget<>(this, EntityIronGolem.class, true));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(24.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.21D);
    }

    @Nullable
    private static Item iceBall() {
        return ModItems.getOrNull("ice_ball");
    }

    // No armor or iron tools, unlike other zombies
    @Override
    protected void setEquipmentBasedOnDifficulty(DifficultyInstance difficulty) {
        Item ball = iceBall();
        if (ball != null && this.rand.nextFloat() > 0.75F) {
            this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(ball));
        }
    }

    private boolean holdsIceBall() {
        Item ball = iceBall();
        return ball != null && this.getHeldItemMainhand().getItem() == ball;
    }

    private boolean shouldThrow() {
        EntityLivingBase target = this.getAttackTarget();
        if (!holdsIceBall() || target == null || !target.isEntityAlive()) {
            return false;
        }
        double distance = this.getDistanceSq(target);
        if (distance >= (this.ranged ? 9.0D : 25.0D)) {
            return true;
        }
        double reach = this.width * 2.0F * this.width * 2.0F + target.width;
        if (distance <= reach) {
            return false;
        }
        // Throws at what it cannot walk up to
        Path path = this.getNavigator().getPath() != null ? this.getNavigator().getPath() : this.getNavigator().getPathToEntityLiving(target);
        if (path == null) {
            return false;
        }
        PathPoint end = path.getFinalPathPoint();
        return end != null && end.distanceToSquared(new PathPoint(MathHelper.floor(target.posX), MathHelper.floor(target.posY), MathHelper.floor(target.posZ))) > 1.0F;
    }

    @Override
    public void attackEntityWithRangedAttack(EntityLivingBase target, float distanceFactor) {
        EntityIceBall ball = new EntityIceBall(this.world, this);
        double dx = target.posX - this.posX;
        double dy = target.posY + target.height / 3.0D - ball.posY;
        double dz = target.posZ - this.posZ;
        double distance = MathHelper.sqrt(dx * dx + dz * dz);
        // The arc of a throwable is four times its gravity
        ball.shoot(dx, dy + distance * 0.12D, dz, THROW_SPEED, 14 - this.world.getDifficulty().getId() * 4);
        this.playSound(ModSounds.event("entity.frostbite.throw"), 1.0F, 0.4F / (this.rand.nextFloat() * 0.4F + 0.8F));
        this.world.spawnEntity(ball);
        this.swingArm(EnumHand.MAIN_HAND);
    }

    @Override
    public void setSwingingArms(boolean swingingArms) {
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        boolean wasBurning = target.isBurning();
        boolean hit = super.attackEntityAsMob(target);
        // A zombie burning in daylight sets what it punches alight; a frostbite's hit freezes instead
        if (hit && !wasBurning && EnchantmentHelper.getFireAspectModifier(this) == 0) {
            target.extinguish();
        }
        if (hit && target instanceof EntityLivingBase && Settings.items.enableFreezing) {
            ((EntityLivingBase) target).addPotionEffect(new PotionEffect(ModPotions.FREEZING, FREEZING_TICKS_ON_HIT));
        }
        return hit;
    }

    @Override
    public void onLivingUpdate() {
        if (!this.world.isRemote && this.isEntityAlive() && !this.isAIDisabled()) {
            if (this.isInsideOfMaterial(Material.WATER)) {
                if (this.conversionTime >= 0) {
                    if (--this.conversionTime < 0) {
                        this.convertToZombie();
                    }
                } else if (++this.inWaterTime >= TIME_IN_WATER) {
                    this.conversionTime = CONVERSION_TIME;
                    this.dataManager.set(CONVERTING, true);
                }
            } else {
                this.inWaterTime = -1;
                this.conversionTime = -1;
                this.dataManager.set(CONVERTING, false);
            }
        }
        super.onLivingUpdate();
    }

    public boolean isConverting() {
        return this.dataManager.get(CONVERTING);
    }

    private void convertToZombie() {
        MobConversion.convert(this, new EntityZombie(this.world), ModSounds.event("entity.frostbite.converted_to_zombie"), this.rand.nextFloat() * 0.1F + 0.9F);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger("InWaterTime", this.isInsideOfMaterial(Material.WATER) ? this.inWaterTime : -1);
        compound.setInteger("DrownedConversionTime", this.conversionTime);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.inWaterTime = compound.hasKey("InWaterTime") ? compound.getInteger("InWaterTime") : -1;
        this.conversionTime = compound.hasKey("DrownedConversionTime") ? compound.getInteger("DrownedConversionTime") : -1;
        this.dataManager.set(CONVERTING, this.conversionTime >= 0);
    }

    @Override
    protected boolean shouldBurnInDay() {
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.event("entity.frostbite.ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.event("entity.frostbite.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.event("entity.frostbite.death");
    }

    @Override
    protected SoundEvent getStepSound() {
        return ModSounds.event("entity.frostbite.step");
    }

    @Override
    protected ResourceLocation getLootTable() {
        return LOOT_TABLE;
    }

    @Override
    protected ItemStack getSkullDrop() {
        return ItemStack.EMPTY;
    }

    private static final class AIThrowIceBalls extends EntityAIAttackRanged {

        private final EntityFrostbite frostbite;

        AIThrowIceBalls(EntityFrostbite frostbite, int minInterval, int maxInterval) {
            super(frostbite, 1.0D, minInterval, maxInterval, 16.0F);
            this.frostbite = frostbite;
        }

        @Override
        public boolean shouldExecute() {
            return this.frostbite.shouldThrow() && super.shouldExecute();
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.frostbite.shouldThrow() && super.shouldContinueExecuting();
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            this.frostbite.setArmsRaised(true);
            this.frostbite.ranged = true;
        }

        @Override
        public void resetTask() {
            super.resetTask();
            this.frostbite.setArmsRaised(false);
            this.frostbite.ranged = false;
        }
    }

    private static final class AIMeleeAttack extends EntityAIZombieAttack {

        AIMeleeAttack(EntityFrostbite frostbite) {
            super(frostbite, 1.0D, false);
        }

        @Override
        protected void checkAndPerformAttack(EntityLivingBase target, double distanceSq) {
            if (distanceSq <= this.getAttackReachSqr(target) && this.attackTick <= 0) {
                this.attackTick = MELEE_INTERVAL;
                this.attacker.swingArm(EnumHand.MAIN_HAND);
                this.attacker.attackEntityAsMob(target);
            }
        }
    }
}
