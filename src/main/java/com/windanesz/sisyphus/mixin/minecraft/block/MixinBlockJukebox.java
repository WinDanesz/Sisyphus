package com.windanesz.sisyphus.mixin.minecraft.block;

import com.windanesz.sisyphus.block.JukeboxPlaylists;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A jukebox with a playlist chest on it hands its disc out over the chest, not into it.
 */
@Mixin(BlockJukebox.class)
public abstract class MixinBlockJukebox {

    @Inject(method = "dropRecord", at = @At("HEAD"), cancellable = true)
    private void sisyphus$dropOverChest(World world, BlockPos pos, IBlockState state, CallbackInfo ci) {
        if (world.isRemote || !JukeboxPlaylists.isEnabled() || JukeboxPlaylists.playlistChest(world, pos) == null) {
            return;
        }
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof BlockJukebox.TileEntityJukebox)) {
            return;
        }
        BlockJukebox.TileEntityJukebox jukebox = (BlockJukebox.TileEntityJukebox) tile;
        ItemStack record = jukebox.getRecord();
        if (!record.isEmpty()) {
            world.playEvent(1010, pos, 0);
            world.playRecord(pos, (SoundEvent) null);
            jukebox.setRecord(ItemStack.EMPTY);
            EntityItem item = new EntityItem(world, pos.getX() + 0.5D, pos.getY() + 2.2D, pos.getZ() + 0.5D, record.copy());
            item.setDefaultPickupDelay();
            world.spawnEntity(item);
        }
        ci.cancel();
    }
}
