package com.windanesz.sisyphus.mixin.minecraft.client;

import com.windanesz.sisyphus.util.MinecartMovement;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.audio.MovingSoundMinecartRiding;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MovingSoundMinecartRiding.class)
public abstract class MixinMovingSoundMinecartRiding extends MovingSound {

    @Shadow
    @Final
    private EntityMinecart minecart;

    private MixinMovingSoundMinecartRiding(SoundEvent sound, SoundCategory category) {
        super(sound, category);
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void sisyphus$silenceOffRails(CallbackInfo ci) {
        MinecartMovement movement = MinecartMovement.of(this.minecart);
        if (movement != null && !movement.isOnRails()) {
            this.volume = 0.0F;
        }
    }
}
