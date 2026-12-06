package com.windanesz.sisyphus.mixin.minecraft.world;

import net.minecraft.block.state.IBlockState;
import net.minecraft.world.chunk.BlockStatePaletteLinear;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BlockStatePaletteLinear.class)
public interface AccessorBlockStatePaletteLinear {

    @Accessor("states")
    IBlockState[] sisyphus$getStates();

    @Accessor("arraySize")
    int sisyphus$getArraySize();
}
