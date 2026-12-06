package com.windanesz.sisyphus.entity.ai;

import com.windanesz.sisyphus.capability.VillagerCapability;
import com.windanesz.sisyphus.entity.living.VillagerLevels;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import javax.annotation.Nullable;

public class VillagerAIWorkAtJobSite extends EntityAIBase {

    private static final int WORK_START = 2000;
    private static final int WORK_END = 9000;
    private static final int CHECK_COOLDOWN = 300;
    private static final double WORK_DISTANCE_SQ = 1.73D * 1.73D;
    private static final double STROLL_RANGE_SQ = 8.0D * 8.0D;

    private final EntityVillager villager;
    @Nullable
    private BlockPos site;
    private long lastCheck;

    public VillagerAIWorkAtJobSite(EntityVillager villager) {
        this.villager = villager;
        this.setMutexBits(1);
    }

    public static void addTo(EntityVillager villager) {
        for (EntityAITasks.EntityAITaskEntry entry : villager.tasks.taskEntries) {
            if (entry.action instanceof VillagerAIWorkAtJobSite) {
                return;
            }
        }
        villager.tasks.addTask(7, new VillagerAIWorkAtJobSite(villager));
    }

    public static boolean isWorkTime(long worldTime) {
        long time = worldTime % 24000L;
        return time >= WORK_START && time < WORK_END;
    }

    @Override
    public boolean shouldExecute() {
        this.site = this.workSite();
        return this.site != null;
    }

    @Override
    public boolean shouldContinueExecuting() {
        BlockPos site = this.workSite();
        return site != null && site.equals(this.site);
    }

    @Override
    public void resetTask() {
        this.site = null;
    }

    @Override
    public void updateTask() {
        if (this.site == null) {
            return;
        }
        double distance = this.villager.getDistanceSqToCenter(this.site);
        long time = this.villager.world.getTotalWorldTime();
        if (time - this.lastCheck > CHECK_COOLDOWN) {
            if (distance <= WORK_DISTANCE_SQ) {
                this.lastCheck = time;
                if (this.villager.getRNG().nextBoolean()) {
                    this.work();
                }
            } else if (this.villager.getNavigator().noPath()) {
                this.walkTo(this.site.getX() + 0.5D, this.site.getY(), this.site.getZ() + 0.5D);
            }
        } else if (this.villager.getNavigator().noPath()) {
            if (distance > STROLL_RANGE_SQ) {
                this.walkTo(this.site.getX() + 0.5D, this.site.getY(), this.site.getZ() + 0.5D);
            } else if (this.villager.getRNG().nextInt(80) == 0) {
                Vec3d target = RandomPositionGenerator.findRandomTarget(this.villager, 6, 3);
                if (target != null && target.squareDistanceTo(this.site.getX() + 0.5D, this.site.getY() + 0.5D, this.site.getZ() + 0.5D) <= STROLL_RANGE_SQ) {
                    this.walkTo(target.x, target.y, target.z);
                }
            }
        }
    }

    private void walkTo(double x, double y, double z) {
        this.villager.getNavigator().tryMoveToXYZ(x, y, z, 0.5D);
    }

    private void work() {
        VillagerCapability data = VillagerCapability.get(this.villager);
        String job = VillagerLevels.job(this.villager);
        if (data == null || this.site == null || job == null) {
            return;
        }
        this.villager.getLookHelper().setLookPosition(this.site.getX() + 0.5D, this.site.getY() + 0.5D, this.site.getZ() + 0.5D, 10.0F,
                this.villager.getVerticalFaceSpeed());
        VillagerLevels.playWorkSound(this.villager, job);
        VillagerLevels.restockIfDue(this.villager, data);
    }

    @Nullable
    private BlockPos workSite() {
        if (this.villager.isChild() || this.villager.isTrading() || !isWorkTime(this.villager.world.getWorldTime())) {
            return null;
        }
        VillagerCapability data = VillagerCapability.get(this.villager);
        if (data == null || data.getJobSite() == null || data.getJobSiteDimension() != this.villager.dimension
                || !VillagerLevels.isEmployed(VillagerLevels.job(this.villager)) || !this.villager.world.isBlockLoaded(data.getJobSite())) {
            return null;
        }
        return data.getJobSite();
    }
}
