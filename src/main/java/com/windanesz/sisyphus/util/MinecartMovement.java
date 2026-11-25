package com.windanesz.sisyphus.util;

import com.google.common.base.Predicate;
import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.packet.ModPacketHandler;
import com.windanesz.sisyphus.packet.PacketMinecartSteps;
import com.windanesz.sisyphus.packet.ServerSettings;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRailPowered;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartChest;
import net.minecraft.entity.item.EntityMinecartCommandBlock;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.item.EntityMinecartHopper;
import net.minecraft.entity.item.EntityMinecartMobSpawner;
import net.minecraft.entity.item.EntityMinecartTNT;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemMinecart;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.minecart.MinecartUpdateEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public final class MinecartMovement {

    public static final int LERP_TICKS = 3;
    private static final double RIDER_PUSH = 0.001D;
    private static final double EPSILON = 1.0E-5F;
    private static final Vec3d[][] EXITS = exits();
    private static final ClassValue<Boolean> OWN_RAIL_SPEED = new ClassValue<Boolean>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return type.getMethod("getRailMaxSpeed", World.class, EntityMinecart.class, BlockPos.class).getDeclaringClass() != BlockRailBase.class;
            } catch (NoSuchMethodException e) {
                return false;
            }
        }
    };

    private final EntityMinecart cart;
    private boolean firstTick = true;
    private boolean onRails;
    private boolean flipped;
    private final List<Step> lerpSteps = new ArrayList<>();
    private final List<Step> currentLerpSteps = new ArrayList<>();
    private double currentLerpStepsTotalWeight;
    private Step oldLerp = Step.ZERO;
    private int lerpDelay;
    private int ticks;
    private Vec3d sentPosition = Vec3d.ZERO;
    private Vec3d sentMotion = Vec3d.ZERO;
    private byte sentYaw;
    private byte sentPitch;
    private float rotationOffset;
    private float playerRotationOffset;
    @Nullable
    private Entity rotatedRider;

    public MinecartMovement(EntityMinecart cart) {
        this.cart = cart;
    }

    public interface Cart {

        @Nullable
        MinecartMovement sisyphus$getMovement();

        void sisyphus$doBlockCollisions();
    }

    @Nullable
    public static MinecartMovement of(Entity entity) {
        return entity instanceof Cart ? ((Cart) entity).sisyphus$getMovement() : null;
    }

    public static boolean isActive(World world) {
        return world.isRemote ? ServerSettings.improvedMinecarts() : Settings.gameplay.minecarts.enableImprovedMovement;
    }

    // Exact classes: carts of other mods override the movement themselves
    public static boolean isVanilla(EntityMinecart cart) {
        Class<?> type = cart.getClass();
        return type == EntityMinecartEmpty.class || type == EntityMinecartChest.class || type == EntityMinecartFurnace.class || type == EntityMinecartHopper.class
                || type == EntityMinecartTNT.class || type == EntityMinecartMobSpawner.class || type == EntityMinecartCommandBlock.class;
    }

    private static Vec3d[][] exits() {
        Vec3d west = new Vec3d(-1, 0, 0);
        Vec3d east = new Vec3d(1, 0, 0);
        Vec3d north = new Vec3d(0, 0, -1);
        Vec3d south = new Vec3d(0, 0, 1);
        Vec3d[][] exits = new Vec3d[BlockRailBase.EnumRailDirection.values().length][];
        exits[BlockRailBase.EnumRailDirection.NORTH_SOUTH.ordinal()] = new Vec3d[]{north, south};
        exits[BlockRailBase.EnumRailDirection.EAST_WEST.ordinal()] = new Vec3d[]{west, east};
        exits[BlockRailBase.EnumRailDirection.ASCENDING_EAST.ordinal()] = new Vec3d[]{west.add(0, -1, 0), east};
        exits[BlockRailBase.EnumRailDirection.ASCENDING_WEST.ordinal()] = new Vec3d[]{west, east.add(0, -1, 0)};
        exits[BlockRailBase.EnumRailDirection.ASCENDING_NORTH.ordinal()] = new Vec3d[]{north, south.add(0, -1, 0)};
        exits[BlockRailBase.EnumRailDirection.ASCENDING_SOUTH.ordinal()] = new Vec3d[]{north.add(0, -1, 0), south};
        exits[BlockRailBase.EnumRailDirection.SOUTH_EAST.ordinal()] = new Vec3d[]{south, east};
        exits[BlockRailBase.EnumRailDirection.SOUTH_WEST.ordinal()] = new Vec3d[]{south, west};
        exits[BlockRailBase.EnumRailDirection.NORTH_WEST.ordinal()] = new Vec3d[]{north, west};
        exits[BlockRailBase.EnumRailDirection.NORTH_EAST.ordinal()] = new Vec3d[]{north, east};
        return exits;
    }

    /**
     * Nudges a stopped cart the way its riding player presses, as in 1.14. Returns whether it pushed, which also keeps an unpowered
     * powered rail from braking the cart that tick.
     */
    public static boolean pushByRider(EntityMinecart cart) {
        if (cart.motionX * cart.motionX + cart.motionZ * cart.motionZ >= 0.01D) {
            return false;
        }
        Vec3d push = riderPush(cart);
        if (push == null) {
            return false;
        }
        cart.motionX += push.x;
        cart.motionZ += push.z;
        return true;
    }

    @Nullable
    private static Vec3d riderPush(EntityMinecart cart) {
        Entity rider = cart.getPassengers().isEmpty() ? null : cart.getPassengers().get(0);
        if (!(rider instanceof EntityPlayer)) {
            return null;
        }
        // The server knows the keys from CPacketInput; sneaking scales them, so only the signs count. Positive strafing is left
        EntityPlayer player = (EntityPlayer) rider;
        double left = Math.signum(player.moveStrafing);
        double forward = Math.signum(player.moveForward);
        if (left == 0.0D && forward == 0.0D) {
            return null;
        }
        double length = Math.sqrt(left * left + forward * forward);
        left /= length;
        forward /= length;
        float sin = MathHelper.sin(player.rotationYaw * 0.017453292F);
        float cos = MathHelper.cos(player.rotationYaw * 0.017453292F);
        return new Vec3d((left * cos - forward * sin) * RIDER_PUSH, 0.0D, (forward * cos + left * sin) * RIDER_PUSH);
    }

    @Nullable
    private static Vec3d oldRiderPush(EntityMinecart cart) {
        Entity rider = cart.getPassengers().isEmpty() ? null : cart.getPassengers().get(0);
        if (!(rider instanceof EntityLivingBase) || ((EntityLivingBase) rider).moveForward <= 0.0F) {
            return null;
        }
        return new Vec3d(-Math.sin(rider.rotationYaw * 0.017453292F) * 0.1D, 0.0D, Math.cos(rider.rotationYaw * 0.017453292F) * 0.1D);
    }

    /**
     * Turns the push of a minecart with furnace to point along its motion, keeping its length, as in 1.15.
     */
    public static void turnFurnacePush(EntityMinecartFurnace furnace, double motionX, double motionZ) {
        double pushSqr = furnace.pushX * furnace.pushX + furnace.pushZ * furnace.pushZ;
        double motionSqr = motionX * motionX + motionZ * motionZ;
        if (pushSqr > 1.0E-4D && motionSqr > 0.001D) {
            double scale = Math.signum(furnace.pushX * motionX + furnace.pushZ * motionZ) * Math.sqrt(pushSqr / motionSqr);
            furnace.pushX = motionX * scale;
            furnace.pushZ = motionZ * scale;
        }
    }

    @SubscribeEvent
    public static void onPlaceMinecart(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        if (!(event.getItemStack().getItem() instanceof ItemMinecart) || !isActive(world)) {
            return;
        }
        BlockPos pos = event.getPos();
        IBlockState state = world.getBlockState(pos);
        if (!BlockRailBase.isRailBlock(state)) {
            return;
        }
        // Where ItemMinecart puts the cart, with the size of a cart
        boolean slope = ((BlockRailBase) state.getBlock()).getRailDirection(world, pos, state, null).isAscending();
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.0625D + (slope ? 0.5D : 0.0D);
        double z = pos.getZ() + 0.5D;
        AxisAlignedBB box = new AxisAlignedBB(x - 0.49D, y, z - 0.49D, x + 0.49D, y + 0.7D, z + 0.49D);
        if (!world.getEntitiesWithinAABB(EntityMinecart.class, box).isEmpty()) {
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.FAIL);
        }
    }

    public boolean isOnRails() {
        return this.onRails;
    }

    public boolean isFlipped() {
        return this.flipped;
    }

    public void tickServer() {
        this.cart.prevPosX = this.cart.posX;
        this.cart.prevPosY = this.cart.posY;
        this.cart.prevPosZ = this.cart.posZ;
        if (this.firstTick) {
            this.firstTick = false;
            BlockPos pos = this.railPos();
            IBlockState state = this.cart.world.getBlockState(pos);
            this.onRails = this.isRail(state);
            this.adjustToRails(pos, state, true);
        }
        if (!this.cart.hasNoGravity()) {
            this.cart.motionY -= this.cart.isInWater() ? 0.005D : 0.04D;
        }
        this.moveAlongTrack();
        this.cart.handleWaterMovement();
        MinecraftForge.EVENT_BUS.post(new MinecartUpdateEvent(this.cart, this.railPos()));
        this.sendSteps();
    }

    public void tickClient() {
        float lastYaw = this.cart.rotationYaw;
        Vec3d lastPosition = this.position();
        this.lerpClientPositionAndRotation();
        this.onRails = BlockRailBase.isRailBlock(this.cart.world.getBlockState(this.railPos()));
        if (lastPosition.distanceTo(this.position()) > 0.01D) {
            this.rotationOffset = (this.rotationOffset + (this.cart.rotationYaw - lastYaw) % 360.0F) % 360.0F;
        }
        if (this.rotatedRider != null && !this.cart.isPassenger(this.rotatedRider)) {
            this.rotatedRider = null;
        }
    }

    public void receiveSteps(List<Step> steps) {
        this.lerpSteps.addAll(steps);
    }

    /**
     * Turns the player's view by the cart's turning since the last tick, half of what is left each tick.
     */
    public void rotateRider(EntityPlayer player) {
        if (player != this.rotatedRider) {
            this.rotatedRider = player;
            this.playerRotationOffset = this.rotationOffset;
        }
        float yaw = rotLerp(0.5F, this.playerRotationOffset, this.rotationOffset);
        player.rotationYaw -= yaw - this.playerRotationOffset;
        this.playerRotationOffset = yaw;
    }

    private BlockPos railPos() {
        int x = MathHelper.floor(this.cart.posX);
        int y = MathHelper.floor(this.cart.posY);
        int z = MathHelper.floor(this.cart.posZ);
        double below = this.cart.posY - 0.1D - EPSILON;
        if (BlockRailBase.isRailBlock(this.cart.world, new BlockPos(x, MathHelper.floor(below), z))) {
            y = MathHelper.floor(below);
        }
        return new BlockPos(x, y, z);
    }

    private boolean isRail(IBlockState state) {
        return this.cart.canUseRail() && BlockRailBase.isRailBlock(state);
    }

    private BlockRailBase.EnumRailDirection shape(BlockPos pos, IBlockState state) {
        return ((BlockRailBase) state.getBlock()).getRailDirection(this.cart.world, pos, state, this.cart);
    }

    private void adjustToRails(BlockPos pos, IBlockState state, boolean instant) {
        if (!this.isRail(state)) {
            return;
        }
        BlockRailBase.EnumRailDirection shape = this.shape(pos, state);
        Vec3d exit0 = EXITS[shape.ordinal()][0].scale(0.5D);
        Vec3d exit1 = EXITS[shape.ordinal()][1].scale(0.5D);
        Vec3d out = horizontal(exit0);
        Vec3d in = horizontal(exit1);
        Vec3d motion = this.motion();
        if (motion.length() > EPSILON && motion.dotProduct(out) < motion.dotProduct(in) || isDescending(in, shape)) {
            Vec3d swap = out;
            out = in;
            in = swap;
        }
        float yaw = yawOf(out) + (this.flipped ? 180.0F : 0.0F);
        Vec3d previous = this.position();
        Vec3d bottomCenter = new Vec3d(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        Vec3d target;
        if (exit0.x != exit1.x && exit0.z != exit1.z) {
            Vec3d from0to1 = exit1.subtract(exit0);
            Vec3d from0toPos = previous.subtract(bottomCenter).subtract(exit0);
            Vec3d travelFrom0 = from0to1.scale(from0to1.dotProduct(from0toPos) / from0to1.dotProduct(from0to1));
            target = bottomCenter.add(exit0).add(travelFrom0);
            yaw = yawOf(travelFrom0) + (this.flipped ? 180.0F : 0.0F);
        } else {
            boolean zSnap = exit0.x != exit1.x;
            boolean xSnap = exit0.z != exit1.z;
            target = new Vec3d(xSnap ? bottomCenter.x : previous.x, pos.getY(), zSnap ? bottomCenter.z : previous.z);
        }
        this.setPosition(target);
        float pitch = 0.0F;
        if (exit0.y != exit1.y) {
            double fromIn = bottomCenter.add(in).distanceTo(this.position());
            this.setPosition(this.position().add(0.0D, fromIn + 0.1D, 0.0D));
            pitch = this.flipped ? 45.0F : -45.0F;
        } else {
            this.setPosition(this.position().add(0.0D, 0.1D, 0.0D));
        }
        this.setRotation(yaw, pitch);
        double adjusted = previous.distanceTo(this.position());
        if (adjusted > 0.0D) {
            this.lerpSteps.add(new Step(this.position(), this.motion(), this.cart.rotationYaw, this.cart.rotationPitch, instant ? 0.0F : (float) adjusted));
        }
    }

    // A turn of about half a circle flips the cart instead of spinning it round
    private void setRotation(float yaw, float pitch) {
        double difference = Math.abs(yaw - this.cart.rotationYaw);
        if (difference >= 175.0D && difference <= 185.0D) {
            this.flipped = !this.flipped;
            yaw -= 180.0F;
            pitch *= -1.0F;
        }
        pitch = MathHelper.clamp(pitch, -45.0F, 45.0F);
        this.cart.rotationPitch = pitch % 360.0F;
        this.cart.rotationYaw = yaw % 360.0F;
    }

    private void moveAlongTrack() {
        for (TrackIteration iteration = new TrackIteration(); iteration.shouldIterate() && !this.cart.isDead; iteration.first = false) {
            Vec3d initialMotion = this.motion();
            BlockPos pos = this.railPos();
            IBlockState state = this.cart.world.getBlockState(pos);
            boolean rails = this.isRail(state);
            if (this.onRails != rails) {
                this.onRails = rails;
                this.adjustToRails(pos, state, false);
            }

            if (rails) {
                this.cart.fallDistance = 0.0F;
                this.cart.prevPosX = this.cart.posX;
                this.cart.prevPosY = this.cart.posY;
                this.cart.prevPosZ = this.cart.posZ;
                if (state.getBlock() == Blocks.ACTIVATOR_RAIL) {
                    this.cart.onActivatorRailPass(pos.getX(), pos.getY(), pos.getZ(), state.getValue(BlockRailPowered.POWERED));
                }
                if (this.cart.shouldDoRailFunctions()) {
                    ((BlockRailBase) state.getBlock()).onMinecartPass(this.cart.world, this.cart, pos);
                }
                BlockRailBase.EnumRailDirection shape = this.shape(pos, state);
                Vec3d motion = this.trackSpeed(horizontal(initialMotion), iteration, pos, state, shape);
                if (iteration.first) {
                    iteration.movementLeft = horizontalLength(motion);
                } else {
                    iteration.movementLeft += horizontalLength(motion) - horizontalLength(initialMotion);
                }
                this.setMotion(motion);
                iteration.movementLeft = this.stepAlongTrack(pos, shape, iteration.movementLeft);
            } else {
                this.comeOffTrack();
                iteration.movementLeft = 0.0D;
            }

            Vec3d stepPosition = this.position();
            Vec3d stepDelta = stepPosition.subtract(this.cart.prevPosX, this.cart.prevPosY, this.cart.prevPosZ);
            double stepLength = stepDelta.length();
            if (stepLength > EPSILON) {
                if (!(horizontalLengthSqr(stepDelta) > EPSILON)) {
                    if (!this.onRails) {
                        this.cart.rotationPitch = this.cart.onGround ? 0.0F : rotLerp(0.2F, this.cart.rotationPitch, 0.0F);
                    }
                } else {
                    float yaw = yawOf(stepDelta) + (this.flipped ? 180.0F : 0.0F);
                    float pitch = this.cart.onGround && !this.onRails ? 0.0F
                            : 90.0F - (float) (Math.atan2(horizontalLength(stepDelta), stepDelta.y) * 180.0D / Math.PI);
                    this.setRotation(yaw, this.flipped ? -pitch : pitch);
                }
                this.lerpSteps.add(new Step(stepPosition, this.motion(), this.cart.rotationYaw, this.cart.rotationPitch, (float) Math.min(stepLength, this.maxSpeed())));
            } else if (horizontalLengthSqr(initialMotion) > 0.0D) {
                this.lerpSteps.add(new Step(stepPosition, this.motion(), this.cart.rotationYaw, this.cart.rotationPitch, 1.0F));
            }

            // Vanilla applies the blocks twice; Entity.move already did it once
            if (stepLength > EPSILON || iteration.first) {
                ((Cart) this.cart).sisyphus$doBlockCollisions();
            }
        }
    }

    private Vec3d trackSpeed(Vec3d motion, TrackIteration iteration, BlockPos pos, IBlockState state, BlockRailBase.EnumRailDirection shape) {
        Vec3d result = motion;
        if (!iteration.gainedSlopeSpeed) {
            Vec3d sloped = this.slopeSpeed(result, shape);
            if (horizontalLengthSqr(sloped) != horizontalLengthSqr(result)) {
                iteration.gainedSlopeSpeed = true;
                result = sloped;
            }
        }
        if (iteration.first) {
            Vec3d pushed = this.riderSpeed(result);
            if (horizontalLengthSqr(pushed) != horizontalLengthSqr(result)) {
                iteration.halted = true;
                result = pushed;
            }
        }
        if (!iteration.halted) {
            Vec3d halted = this.haltSpeed(result, state);
            if (horizontalLengthSqr(halted) != horizontalLengthSqr(result)) {
                iteration.halted = true;
                result = halted;
            }
        }
        if (iteration.first) {
            result = this.naturalSlowdown(result);
            if (result.lengthSquared() > 0.0D) {
                result = normalize(result).scale(Math.min(result.length(), this.maxSpeed()));
            }
        }
        if (!iteration.boosted) {
            Vec3d boosted = this.boostSpeed(result, pos, state, shape);
            if (horizontalLengthSqr(boosted) != horizontalLengthSqr(result)) {
                iteration.boosted = true;
                result = boosted;
            }
        }
        return result;
    }

    private Vec3d slopeSpeed(Vec3d motion, BlockRailBase.EnumRailDirection shape) {
        double slide = Math.max(0.0078125D, horizontalLength(motion) * 0.02D);
        if (this.cart.isInWater()) {
            slide *= 0.2D;
        }
        switch (shape) {
            case ASCENDING_EAST:
                return motion.add(-slide, 0.0D, 0.0D);
            case ASCENDING_WEST:
                return motion.add(slide, 0.0D, 0.0D);
            case ASCENDING_NORTH:
                return motion.add(0.0D, 0.0D, slide);
            case ASCENDING_SOUTH:
                return motion.add(0.0D, 0.0D, -slide);
            default:
                return motion;
        }
    }

    private Vec3d riderSpeed(Vec3d motion) {
        if (horizontalLengthSqr(motion) >= 0.01D) {
            return motion;
        }
        Vec3d push = Settings.gameplay.minecarts.enableSlowPushing ? riderPush(this.cart) : oldRiderPush(this.cart);
        return push == null ? motion : motion.add(push);
    }

    private boolean isPoweredRail(IBlockState state, boolean powered) {
        return state.getBlock() == Blocks.GOLDEN_RAIL && state.getValue(BlockRailPowered.POWERED) == powered && this.cart.shouldDoRailFunctions();
    }

    private Vec3d haltSpeed(Vec3d motion, IBlockState state) {
        if (!this.isPoweredRail(state, false)) {
            return motion;
        }
        return motion.length() < 0.03D ? Vec3d.ZERO : motion.scale(0.5D);
    }

    private Vec3d boostSpeed(Vec3d motion, BlockPos pos, IBlockState state, BlockRailBase.EnumRailDirection shape) {
        if (!this.isPoweredRail(state, true)) {
            return motion;
        }
        if (motion.length() > 0.01D) {
            return normalize(motion).scale(motion.length() + 0.06D);
        }
        Vec3d direction = Vec3d.ZERO;
        if (shape == BlockRailBase.EnumRailDirection.EAST_WEST) {
            if (this.cart.world.getBlockState(pos.west()).isNormalCube()) {
                direction = new Vec3d(1.0D, 0.0D, 0.0D);
            } else if (this.cart.world.getBlockState(pos.east()).isNormalCube()) {
                direction = new Vec3d(-1.0D, 0.0D, 0.0D);
            }
        } else if (shape == BlockRailBase.EnumRailDirection.NORTH_SOUTH) {
            if (this.cart.world.getBlockState(pos.north()).isNormalCube()) {
                direction = new Vec3d(0.0D, 0.0D, 1.0D);
            } else if (this.cart.world.getBlockState(pos.south()).isNormalCube()) {
                direction = new Vec3d(0.0D, 0.0D, -1.0D);
            }
        }
        return direction.lengthSquared() <= 0.0D ? motion : direction.scale(motion.length() + 0.2D);
    }

    private Vec3d naturalSlowdown(Vec3d motion) {
        Vec3d result = motion;
        if (this.cart instanceof EntityMinecartFurnace) {
            EntityMinecartFurnace furnace = (EntityMinecartFurnace) this.cart;
            if (furnace.pushX * furnace.pushX + furnace.pushZ * furnace.pushZ > 1.0E-7D) {
                turnFurnacePush(furnace, result.x, result.z);
                result = new Vec3d(result.x * 0.8D + furnace.pushX, 0.0D, result.z * 0.8D + furnace.pushZ);
                if (this.cart.isInWater()) {
                    result = result.scale(0.1D);
                }
            } else {
                result = new Vec3d(result.x * 0.98D, 0.0D, result.z * 0.98D);
            }
        }
        double slowdown = this.cart.isBeingRidden() ? 0.997D : 0.975D;
        result = new Vec3d(result.x * slowdown, 0.0D, result.z * slowdown);
        return this.cart.isInWater() ? result.scale(0.95D) : result;
    }

    /**
     * The speed set in the config, unless the rail is one of another mod that sets its own speed.
     */
    private double maxSpeed() {
        double base = Settings.gameplay.minecarts.maxSpeed / 20.0D;
        if (this.cart.canUseRail()) {
            BlockPos pos = this.railPos();
            IBlockState state = this.cart.world.getBlockState(pos);
            if (state.getBlock() instanceof BlockRailBase && OWN_RAIL_SPEED.get(state.getBlock().getClass())) {
                base = ((BlockRailBase) state.getBlock()).getRailMaxSpeed(this.cart.world, this.cart, pos);
            }
        }
        boolean water = this.cart.isInWater();
        double speed = base * (water ? 0.5D : 1.0D);
        if (this.cart instanceof EntityMinecartFurnace) {
            speed *= water ? 0.75D : 0.5D;
        }
        return speed;
    }

    private double stepAlongTrack(BlockPos pos, BlockRailBase.EnumRailDirection shape, double movementLeft) {
        if (movementLeft < EPSILON) {
            return 0.0D;
        }
        Vec3d oldPosition = this.position();
        Vec3d exit0 = EXITS[shape.ordinal()][0];
        Vec3d exit1 = EXITS[shape.ordinal()][1];
        Vec3d movement = horizontal(this.motion());
        if (movement.length() < EPSILON) {
            this.setMotion(Vec3d.ZERO);
            return 0.0D;
        }
        boolean hill = exit0.y != exit1.y;
        Vec3d in = horizontal(exit1.scale(0.5D));
        Vec3d out = horizontal(exit0.scale(0.5D));
        if (movement.dotProduct(out) < movement.dotProduct(in)) {
            out = in;
        }
        Vec3d outPosition = new Vec3d(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D).add(out).add(0.0D, 0.1D, 0.0D).add(normalize(out).scale(EPSILON));
        if (hill && !isDescending(movement, shape)) {
            outPosition = outPosition.add(0.0D, 1.0D, 0.0D);
        }
        Vec3d towardsOut = normalize(outPosition.subtract(this.position()));
        movement = towardsOut.scale(movement.length() / horizontalLength(towardsOut));
        Vec3d newPosition = oldPosition.add(normalize(movement).scale(movementLeft * (hill ? (float) Math.sqrt(2.0D) : 1.0F)));
        if (oldPosition.squareDistanceTo(outPosition) <= oldPosition.squareDistanceTo(newPosition)) {
            movementLeft = horizontalLength(outPosition.subtract(newPosition));
            newPosition = outPosition;
        } else {
            movementLeft = 0.0D;
        }

        this.move(newPosition.subtract(oldPosition));
        if (hill) {
            BlockPos newPos = new BlockPos(newPosition);
            IBlockState newState = this.cart.world.getBlockState(newPos);
            if (BlockRailBase.isRailBlock(newState) && this.restAtVShape(shape, this.shape(newPos, newState))) {
                return 0.0D;
            }
            double fromOut = horizontalLength(outPosition.subtract(this.position()));
            double slopeY = outPosition.y + (isDescending(movement, shape) ? fromOut : -fromOut);
            if (this.cart.posY < slopeY) {
                this.setPosition(new Vec3d(this.cart.posX, slopeY, this.cart.posZ));
            }
        }

        if (this.position().distanceTo(oldPosition) < EPSILON && newPosition.distanceTo(oldPosition) > EPSILON) {
            this.setMotion(Vec3d.ZERO);
            return 0.0D;
        }
        this.setMotion(movement);
        return movementLeft;
    }

    // An empty cart rolling slowly down into a dip between two slopes stays there
    private boolean restAtVShape(BlockRailBase.EnumRailDirection current, BlockRailBase.EnumRailDirection next) {
        Vec3d motion = this.motion();
        if (motion.lengthSquared() < 0.005D && next.isAscending() && isDescending(motion, current) && !isDescending(motion, next)) {
            this.setMotion(Vec3d.ZERO);
            return true;
        }
        return false;
    }

    private void comeOffTrack() {
        double max = this.maxSpeed();
        this.cart.motionX = MathHelper.clamp(this.cart.motionX, -max, max);
        this.cart.motionZ = MathHelper.clamp(this.cart.motionZ, -max, max);
        if (this.cart.onGround) {
            this.setMotion(this.motion().scale(0.5D));
        }
        this.move(this.motion());
        if (!this.cart.onGround) {
            this.setMotion(this.motion().scale(0.95D));
        }
    }

    private void move(Vec3d delta) {
        Vec3d target = this.position().add(delta);
        this.cart.move(MoverType.SELF, delta.x, delta.y, delta.z);
        if (this.pushAndPickupEntities()) {
            Vec3d rest = target.subtract(this.position());
            this.cart.move(MoverType.SELF, rest.x, rest.y, rest.z);
        }
    }

    private boolean pushAndPickupEntities() {
        boolean pickedUp = this.pickupEntities(this.cart.getEntityBoundingBox().grow(0.2D, 0.0D, 0.2D));
        if (!this.cart.collidedHorizontally && !this.cart.collidedVertically) {
            return false;
        }
        boolean pushed = this.pushEntities(this.cart.getEntityBoundingBox().grow(1.0E-7D));
        return pickedUp && !pushed;
    }

    private Predicate<Entity> pushable() {
        Predicate<Entity> team = EntitySelectors.getTeamCollisionPredicate(this.cart);
        return entity -> entity != null && entity.canBePushed() && team.apply(entity);
    }

    private boolean pickupEntities(AxisAlignedBB box) {
        if (!this.cart.canBeRidden() || this.cart.isBeingRidden()) {
            return false;
        }
        for (Entity entity : this.cart.world.getEntitiesInAABBexcluding(this.cart, box, this.pushable())) {
            if (!(entity instanceof EntityPlayer) && !(entity instanceof EntityIronGolem) && !(entity instanceof EntityMinecart) && !this.cart.isBeingRidden()
                    && !entity.isRiding() && entity.startRiding(this.cart)) {
                return true;
            }
        }
        return false;
    }

    private boolean pushEntities(AxisAlignedBB box) {
        boolean pushed = false;
        if (this.cart.canBeRidden()) {
            for (Entity entity : this.cart.world.getEntitiesInAABBexcluding(this.cart, box, this.pushable())) {
                if (entity instanceof EntityPlayer || entity instanceof EntityIronGolem || entity instanceof EntityMinecart || this.cart.isBeingRidden() || entity.isRiding()) {
                    entity.applyEntityCollision(this.cart);
                    pushed = true;
                }
            }
        } else {
            for (Entity entity : this.cart.world.getEntitiesWithinAABBExcludingEntity(this.cart, box)) {
                if (!this.cart.isPassenger(entity) && entity.canBePushed() && entity instanceof EntityMinecart) {
                    entity.applyEntityCollision(this.cart);
                    pushed = true;
                }
            }
        }
        return pushed;
    }

    // As 1.12's tracker, every 3 ticks; with no steps, the cart's state when it changed, or every 60 ticks
    private void sendSteps() {
        if (++this.ticks % LERP_TICKS != 0) {
            return;
        }
        Vec3d position = this.position();
        Vec3d motion = this.motion();
        byte yaw = packAngle(this.cart.rotationYaw);
        byte pitch = packAngle(this.cart.rotationPitch);
        List<Step> steps = null;
        if (!this.lerpSteps.isEmpty()) {
            steps = new ArrayList<>(this.lerpSteps);
            this.lerpSteps.clear();
        } else if (position.squareDistanceTo(this.sentPosition) >= 7.6293945E-6F || this.ticks % 60 == 0 || yaw != this.sentYaw || pitch != this.sentPitch
                || motion.squareDistanceTo(this.sentMotion) > 1.0E-7D) {
            steps = Collections.singletonList(new Step(position, motion, this.cart.rotationYaw, this.cart.rotationPitch, 1.0F));
        }
        if (steps != null) {
            ModPacketHandler.net.sendToAllTracking(new PacketMinecartSteps.Message(this.cart.getEntityId(), steps), this.cart);
        }
        this.sentPosition = position;
        this.sentMotion = motion;
        this.sentYaw = yaw;
        this.sentPitch = pitch;
    }

    private void lerpClientPositionAndRotation() {
        if (--this.lerpDelay <= 0) {
            this.oldLerp = new Step(this.position(), this.motion(), this.cart.rotationYaw, this.cart.rotationPitch, 0.0F);
            this.currentLerpSteps.clear();
            if (!this.lerpSteps.isEmpty()) {
                this.currentLerpSteps.addAll(this.lerpSteps);
                this.lerpSteps.clear();
                this.currentLerpStepsTotalWeight = 0.0D;
                for (Step step : this.currentLerpSteps) {
                    this.currentLerpStepsTotalWeight += step.weight;
                }
                this.lerpDelay = this.currentLerpStepsTotalWeight == 0.0D ? 0 : LERP_TICKS;
            }
        }
        if (this.hasLerp()) {
            this.setPosition(this.lerpPosition(1.0F));
            this.setMotion(this.lerpMotion(1.0F));
            this.cart.rotationPitch = this.lerpPitch(1.0F);
            this.cart.rotationYaw = this.lerpYaw(1.0F);
        }
    }

    public boolean hasLerp() {
        return !this.currentLerpSteps.isEmpty();
    }

    public float lerpPitch(float partialTicks) {
        Step[] steps = new Step[2];
        float t = this.lerpStep(partialTicks, steps);
        return rotLerp(t, steps[0].pitch, steps[1].pitch);
    }

    public float lerpYaw(float partialTicks) {
        Step[] steps = new Step[2];
        float t = this.lerpStep(partialTicks, steps);
        return rotLerp(t, steps[0].yaw, steps[1].yaw);
    }

    public Vec3d lerpPosition(float partialTicks) {
        Step[] steps = new Step[2];
        float t = this.lerpStep(partialTicks, steps);
        return lerp(t, steps[0].position, steps[1].position);
    }

    private Vec3d lerpMotion(float partialTicks) {
        Step[] steps = new Step[2];
        float t = this.lerpStep(partialTicks, steps);
        return lerp(t, steps[0].motion, steps[1].motion);
    }

    /**
     * Finds the step that the time falls in, spreading the steps over the lerp ticks by weight. Fills the step before and the step,
     * and returns how far into the step the time is.
     */
    private float lerpStep(float partialTicks, Step[] steps) {
        float alpha = (LERP_TICKS - this.lerpDelay + partialTicks) / LERP_TICKS;
        float countUp = 0.0F;
        float inStep = 1.0F;
        int index;
        boolean found = false;
        for (index = 0; index < this.currentLerpSteps.size(); index++) {
            float weight = this.currentLerpSteps.get(index).weight;
            if (weight > 0.0F) {
                countUp += weight;
                if (countUp >= this.currentLerpStepsTotalWeight * alpha) {
                    inStep = (float) ((alpha * this.currentLerpStepsTotalWeight - (countUp - weight)) / weight);
                    found = true;
                    break;
                }
            }
        }
        if (!found) {
            index = this.currentLerpSteps.size() - 1;
        }
        steps[0] = index > 0 ? this.currentLerpSteps.get(index - 1) : this.oldLerp;
        steps[1] = this.currentLerpSteps.get(index);
        return inStep;
    }

    private Vec3d position() {
        return new Vec3d(this.cart.posX, this.cart.posY, this.cart.posZ);
    }

    private void setPosition(Vec3d position) {
        this.cart.setPosition(position.x, position.y, position.z);
    }

    private Vec3d motion() {
        return new Vec3d(this.cart.motionX, this.cart.motionY, this.cart.motionZ);
    }

    private void setMotion(Vec3d motion) {
        this.cart.motionX = motion.x;
        this.cart.motionY = motion.y;
        this.cart.motionZ = motion.z;
    }

    private static boolean isDescending(Vec3d movement, BlockRailBase.EnumRailDirection shape) {
        switch (shape) {
            case ASCENDING_EAST:
                return movement.x < 0.0D;
            case ASCENDING_WEST:
                return movement.x > 0.0D;
            case ASCENDING_NORTH:
                return movement.z > 0.0D;
            case ASCENDING_SOUTH:
                return movement.z < 0.0D;
            default:
                return false;
        }
    }

    private static float yawOf(Vec3d direction) {
        return 180.0F - (float) (Math.atan2(direction.z, direction.x) * 180.0D / Math.PI);
    }

    private static Vec3d horizontal(Vec3d vector) {
        return new Vec3d(vector.x, 0.0D, vector.z);
    }

    private static double horizontalLengthSqr(Vec3d vector) {
        return vector.x * vector.x + vector.z * vector.z;
    }

    private static double horizontalLength(Vec3d vector) {
        return Math.sqrt(horizontalLengthSqr(vector));
    }

    // 1.12's Vec3d.normalize gives zero below 1.0E-4, which would stop the slow push of a rider
    private static Vec3d normalize(Vec3d vector) {
        double length = vector.length();
        return length < EPSILON ? Vec3d.ZERO : new Vec3d(vector.x / length, vector.y / length, vector.z / length);
    }

    private static Vec3d lerp(float t, Vec3d from, Vec3d to) {
        return new Vec3d(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t, from.z + (to.z - from.z) * t);
    }

    private static float rotLerp(float t, float from, float to) {
        return from + t * MathHelper.wrapDegrees(to - from);
    }

    private static byte packAngle(float angle) {
        return (byte) MathHelper.floor(angle * 256.0F / 360.0F);
    }

    public static final class Step {

        static final Step ZERO = new Step(Vec3d.ZERO, Vec3d.ZERO, 0.0F, 0.0F, 0.0F);

        final Vec3d position;
        final Vec3d motion;
        final float yaw;
        final float pitch;
        final float weight;

        Step(Vec3d position, Vec3d motion, float yaw, float pitch, float weight) {
            this.position = position;
            this.motion = motion;
            this.yaw = yaw;
            this.pitch = pitch;
            this.weight = weight;
        }

        public static Step read(ByteBuf buf) {
            Vec3d position = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            Vec3d motion = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            float yaw = buf.readByte() * 360.0F / 256.0F;
            float pitch = buf.readByte() * 360.0F / 256.0F;
            return new Step(position, motion, yaw, pitch, buf.readFloat());
        }

        public void write(ByteBuf buf) {
            buf.writeDouble(this.position.x);
            buf.writeDouble(this.position.y);
            buf.writeDouble(this.position.z);
            buf.writeDouble(this.motion.x);
            buf.writeDouble(this.motion.y);
            buf.writeDouble(this.motion.z);
            buf.writeByte(packAngle(this.yaw));
            buf.writeByte(packAngle(this.pitch));
            buf.writeFloat(this.weight);
        }
    }

    private static final class TrackIteration {

        double movementLeft;
        boolean first = true;
        boolean gainedSlopeSpeed;
        boolean halted;
        boolean boosted;

        boolean shouldIterate() {
            return this.first || this.movementLeft > EPSILON;
        }
    }
}
