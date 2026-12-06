package com.windanesz.sisyphus.mixin.minecraft.world;

import net.minecraft.world.chunk.BlockStateContainer;
import net.minecraft.world.chunk.IBlockStatePalette;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BlockStateContainer.class)
public interface AccessorBlockStateContainer {

    @Accessor("palette")
    IBlockStatePalette sisyphus$getPalette();
}
