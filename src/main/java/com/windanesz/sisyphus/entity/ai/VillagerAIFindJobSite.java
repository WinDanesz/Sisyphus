package com.windanesz.sisyphus.entity.ai;

import com.windanesz.sisyphus.capability.VillagerCapability;
import com.windanesz.sisyphus.entity.living.VillagerLevels;
import com.windanesz.sisyphus.util.JobSiteIndex;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;

public class VillagerAIFindJobSite extends EntityAIBase {

    private static final int RANGE = 48;
    private static final int TIMEOUT = 1200;
    private static final double CLAIM_DISTANCE_SQ = 4.0D;

    private final EntityVillager villager;
    @Nullable
    private BlockPos target;
    @Nullable
    private String targetJob;
    private int walkTime;

    public VillagerAIFindJobSite(EntityVillager villager) {
        this.villager = villager;
        this.setMutexBits(1);
    }

    public static void addTo(EntityVillager villager) {
        for (EntityAITasks.EntityAITaskEntry entry : villager.tasks.taskEntries) {
            if (entry.action instanceof VillagerAIFindJobSite) {
                return;
            }
        }
        villager.tasks.addTask(6, new VillagerAIFindJobSite(villager));
    }

    @Override
    public boolean shouldExecute() {
        if (this.villager.ticksExisted % 20 != 0 || this.villager.isChild() || this.villager.isTrading()) {
            return false;
        }
        VillagerCapability data = VillagerCapability.get(this.villager);
        JobSiteIndex index = JobSiteIndex.of(this.villager.world);
        String job = VillagerLevels.job(this.villager);
        if (data == null || index == null || data.getJobSite() != null || job == null || "nitwit".equals(job)) {
            return false;
        }
        BlockPos from = new BlockPos(this.villager);
        BlockPos site;
        if ("unemployed".equals(job)) {
            site = index.findNearest(from, RANGE, VillagerLevels::canTakeJob);
        } else {
            // Its own job first; a novice takes any free site if there is none
            site = index.findNearest(from, RANGE, job::equals);
            if (site == null && VillagerLevels.isNovice(data)) {
                site = index.findNearest(from, RANGE, VillagerLevels::canTakeJob);
            }
        }
        if (site == null || !index.claim(site, this.villager.getUniqueID())) {
            return false;
        }
        this.target = site;
        this.targetJob = index.jobAt(site);
        return true;
    }

    @Override
    public void startExecuting() {
        this.walkTime = 0;
        this.walk();
    }

    @Override
    public boolean shouldContinueExecuting() {
        return this.target != null && this.walkTime < TIMEOUT && !this.villager.isTrading();
    }

    @Override
    public void updateTask() {
        if (this.target == null) {
            return;
        }
        this.walkTime++;
        JobSiteIndex index = JobSiteIndex.of(this.villager.world);
        if (index == null || this.targetJob == null || !this.targetJob.equals(index.jobAt(this.target))) {
            this.target = null;
            return;
        }
        if (this.villager.getDistanceSqToCenter(this.target) <= CLAIM_DISTANCE_SQ) {
            this.arrive();
            return;
        }
        if (this.villager.getNavigator().noPath() && this.walkTime % 20 == 0) {
            this.walk();
        }
    }

    @Override
    public void resetTask() {
        // Not reached in time: let it go for another villager
        if (this.target != null) {
            JobSiteIndex index = JobSiteIndex.of(this.villager.world);
            if (index != null) {
                index.release(this.target, this.villager.getUniqueID());
            }
        }
        this.target = null;
        this.targetJob = null;
        this.villager.getNavigator().clearPath();
    }

    private void walk() {
        if (this.target != null) {
            this.villager.getNavigator().tryMoveToXYZ(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D, 0.6D);
        }
    }

    private void arrive() {
        VillagerCapability data = VillagerCapability.get(this.villager);
        if (data == null || this.target == null || this.targetJob == null) {
            return;
        }
        data.setJobSite(this.target, this.villager.dimension);
        if (!this.targetJob.equals(VillagerLevels.job(this.villager))) {
            VillagerLevels.setJob(this.villager, this.targetJob);
            VillagerLevels.playWorkSound(this.villager, this.targetJob);
            this.villager.world.setEntityState(this.villager, (byte) 14);
        }
        // Claimed for good, so resetTask must not release it
        this.target = null;
    }
}
