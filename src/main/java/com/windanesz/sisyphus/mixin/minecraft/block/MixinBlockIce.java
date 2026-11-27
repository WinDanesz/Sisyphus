package com.windanesz.sisyphus.mixin.minecraft.block;

import com.windanesz.sisyphus.registry.ModSounds;
import net.minecraft.block.BlockBreakable;
import net.minecraft.block.BlockIce;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;

import java.util.Random;

/**
 * The ice of a frozen lake creaks now and then.
 */
@Mixin(BlockIce.class)
public abstract class MixinBlockIce extends BlockBreakable {

    private MixinBlockIce(Material material, boolean ignoreSimilarity) {
        super(material, ignoreSimilarity);
    }

    // Block's own version does nothing, and calling it would break on a dedicated server, where it is stripped
    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        ModSounds.playAmbientIce(world, pos, random);
    }
}
