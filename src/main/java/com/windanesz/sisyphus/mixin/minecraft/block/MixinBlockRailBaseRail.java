package com.windanesz.sisyphus.mixin.minecraft.block;

import com.windanesz.sisyphus.Settings;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BlockRailBase.Rail.class)
public abstract class MixinBlockRailBaseRail {

    @Shadow
    @Final
    private World world;
    @Shadow
    @Final
    private BlockPos pos;
    @Shadow
    @Final
    private BlockRailBase block;
    @Shadow
    private IBlockState state;

    // The fallback that 1.12 uses when no rail is next to it
    @Redirect(method = "place", at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, ordinal = 3,
            target = "Lnet/minecraft/block/BlockRailBase$EnumRailDirection;NORTH_SOUTH:Lnet/minecraft/block/BlockRailBase$EnumRailDirection;"))
    private BlockRailBase.EnumRailDirection sisyphus$keepShape() {
        if (!Settings.gameplay.minecarts.enableRailPlacement) {
            return BlockRailBase.EnumRailDirection.NORTH_SOUTH;
        }
        return this.block.getRailDirection(this.world, this.pos, this.state, null);
    }
}
