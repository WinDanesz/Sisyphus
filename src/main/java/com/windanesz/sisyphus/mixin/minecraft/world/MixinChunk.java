package com.windanesz.sisyphus.mixin.minecraft.world;

import com.windanesz.sisyphus.worldgen.cave.CaveColumns;
import com.windanesz.sisyphus.worldgen.cave.CaveColumnsHolder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Chunk.class)
public abstract class MixinChunk implements CaveColumnsHolder {

    @Unique
    private CaveColumns sisyphus$caveColumns;

    @Shadow
    public abstract boolean canSeeSky(BlockPos pos);

    @Override
    public CaveColumns sisyphus$getCaveColumns() {
        return this.sisyphus$caveColumns;
    }

    @Override
    public void sisyphus$setCaveColumns(CaveColumns columns) {
        this.sisyphus$caveColumns = columns;
    }

    // Client render threads get here through ChunkCache, so only this chunk's own state is read
    @Inject(method = "getBiome(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/world/biome/BiomeProvider;)Lnet/minecraft/world/biome/Biome;",
            at = @At("RETURN"), cancellable = true)
    private void sisyphus$caveBiome(BlockPos pos, BiomeProvider provider, CallbackInfoReturnable<Biome> cir) {
        CaveColumns columns = CaveColumns.get((Chunk) (Object) this);
        if (columns == CaveColumns.NONE) {
            return;
        }
        Biome biome = columns.biomeAt(pos.getX() & 15, pos.getY(), pos.getZ() & 15);
        if (biome != null && !this.canSeeSky(pos)) {
            cir.setReturnValue(biome);
        }
    }
}
