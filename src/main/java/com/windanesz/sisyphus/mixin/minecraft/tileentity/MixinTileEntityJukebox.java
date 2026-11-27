package com.windanesz.sisyphus.mixin.minecraft.tileentity;

import com.windanesz.sisyphus.block.JukeboxPlaylists;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/**
 * The jukebox counts how long its song has played, so that a chest on it can feed it the next disc when the song ends.
 */
@Mixin(BlockJukebox.TileEntityJukebox.class)
public abstract class MixinTileEntityJukebox extends TileEntity implements ITickable, JukeboxPlaylists.Playlist {

    @Unique
    private long sisyphus$ticks = -1L;
    @Unique
    private int sisyphus$position = -1;

    private BlockJukebox.TileEntityJukebox sisyphus$self() {
        return (BlockJukebox.TileEntityJukebox) (Object) this;
    }

    @Override
    public int sisyphus$getPlaylistPosition() {
        return this.sisyphus$position;
    }

    @Inject(method = "setRecord", at = @At("RETURN"))
    private void sisyphus$startCounting(ItemStack record, CallbackInfo ci) {
        this.sisyphus$ticks = record.isEmpty() ? -1L : 0L;
    }

    @Inject(method = "readFromNBT", at = @At("RETURN"))
    private void sisyphus$readPlaylist(NBTTagCompound compound, CallbackInfo ci) {
        if (compound.hasKey("ticks_since_song_started")) {
            this.sisyphus$ticks = compound.getLong("ticks_since_song_started");
        }
        this.sisyphus$position = compound.hasKey("playlist_position") ? compound.getInteger("playlist_position") : -1;
    }

    @Inject(method = "writeToNBT", at = @At("RETURN"))
    private void sisyphus$writePlaylist(NBTTagCompound compound, CallbackInfoReturnable<NBTTagCompound> cir) {
        if (this.sisyphus$ticks >= 0) {
            compound.setLong("ticks_since_song_started", this.sisyphus$ticks);
        }
        if (this.sisyphus$position >= 0) {
            compound.setInteger("playlist_position", this.sisyphus$position);
        }
    }

    @Override
    public void update() {
        if (this.world == null || this.world.isRemote || !JukeboxPlaylists.isEnabled()) {
            return;
        }
        ItemStack record = this.sisyphus$self().getRecord();
        IInventory chest = JukeboxPlaylists.playlistChest(this.world, this.pos);
        if (!record.isEmpty()) {
            if (this.sisyphus$ticks < 0) {
                return;
            }
            if (++this.sisyphus$ticks >= JukeboxPlaylists.lengthTicks(record) + 20) {
                if (chest != null && JukeboxPlaylists.isDisc(record)) {
                    this.sisyphus$advance(chest, true);
                } else {
                    this.sisyphus$ticks = -1L;
                }
            }
        } else if (chest != null) {
            this.sisyphus$advance(chest, false);
        }
    }

    @Unique
    private void sisyphus$advance(IInventory chest, boolean replayOtherwise) {
        int next = JukeboxPlaylists.nextSlot(chest, this.sisyphus$position);
        if (next < 0 && !replayOtherwise && this.sisyphus$position < 0) {
            return;
        }
        this.sisyphus$position = next;
        if (next >= 0) {
            ItemStack disc = chest.getStackInSlot(next);
            chest.setInventorySlotContents(next, this.sisyphus$self().getRecord());
            this.sisyphus$play(disc);
        } else if (replayOtherwise) {
            this.sisyphus$play(this.sisyphus$self().getRecord());
        }
        this.markDirty();
        IBlockState state = this.world.getBlockState(this.pos);
        this.world.notifyBlockUpdate(this.pos, state, state, 3);
    }

    @Unique
    private void sisyphus$play(ItemStack disc) {
        this.sisyphus$self().setRecord(disc);
        IBlockState state = this.world.getBlockState(this.pos);
        if (state.getBlock() instanceof BlockJukebox && state.getValue(BlockJukebox.HAS_RECORD) == disc.isEmpty()) {
            this.world.setBlockState(this.pos, state.withProperty(BlockJukebox.HAS_RECORD, !disc.isEmpty()), 2);
        }
        if (disc.isEmpty()) {
            this.world.playEvent(1010, this.pos, 0);
            this.world.playRecord(this.pos, (SoundEvent) null);
        } else {
            this.world.playEvent(null, 1010, this.pos, Item.getIdFromItem(disc.getItem()));
        }
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return this.writeToNBT(new NBTTagCompound());
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(this.pos, 0, this.getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        this.readFromNBT(packet.getNbtCompound());
    }
}
