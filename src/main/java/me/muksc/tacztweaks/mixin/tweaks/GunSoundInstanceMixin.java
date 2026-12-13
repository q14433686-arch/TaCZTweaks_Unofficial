package me.muksc.tacztweaks.mixin.tweaks;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tacz.guns.client.sound.GunSoundInstance;
import me.muksc.tacztweaks.mixininterface.tweaks.MonoTaczSound;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Remembers the {@code mono} flag from TaCZ's gun-sound constructors and copies it onto
 * the inner {@code TaczSound} created in {@code resolve()}. Combined with
 * {@link SoundBufferLibraryMixin} this is this line's replacement for marking
 * {@code Identifier} itself.
 */
@Mixin(value = GunSoundInstance.class, remap = false)
public abstract class GunSoundInstanceMixin {
    @Unique
    private boolean tacztweaks$mono = false;

    @Inject(method = "<init>(Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFLnet/minecraft/world/entity/Entity;ILnet/minecraft/resources/Identifier;ZZ)V", at = @At("TAIL"))
    private void tacztweaks$init$storeMono(SoundEvent soundEvent, SoundSource source, float volume, float pitch, Entity entity, int soundDistance, Identifier registryName, boolean mono, boolean relative, CallbackInfo ci) {
        tacztweaks$mono = mono;
    }

    @Inject(method = "<init>(Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFLnet/minecraft/world/entity/Entity;ILnet/minecraft/resources/Identifier;Z)V", at = @At("TAIL"))
    private void tacztweaks$init$storeMonoShort(SoundEvent soundEvent, SoundSource source, float volume, float pitch, Entity entity, int soundDistance, Identifier registryName, boolean mono, CallbackInfo ci) {
        tacztweaks$mono = mono;
    }

    // 1.2.0: SoundPlayManager constructs the ten-argument form directly
    // (..., mono, relative, useTaczSound), so the nine-argument hooks above would never run
    // for actual gun sounds. Injecting here as well keeps the flag correct on both paths;
    // the shorter constructors delegate to this one, so the value is identical either way.
    @Inject(method = "<init>(Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFLnet/minecraft/world/entity/Entity;ILnet/minecraft/resources/Identifier;ZZZ)V", at = @At("TAIL"))
    private void tacztweaks$init$storeMonoTaczSound(SoundEvent soundEvent, SoundSource source, float volume, float pitch, Entity entity, int soundDistance, Identifier registryName, boolean mono, boolean relative, boolean useTaczSound, CallbackInfo ci) {
        tacztweaks$mono = mono;
    }

    // Minecraft 26.2 still calls this SoundInstance hook `resolve`; the 26.3 line renamed
    // it to `getOrResolve`. Do not copy that rename here -- the audit reports the missing
    // target and the mixin JSON's defaultRequire=1 turns it into a load error.
    @ModifyExpressionValue(method = "resolve", at = @At(value = "NEW", target = "com/tacz/guns/client/sound/GunSoundInstance$TaczSound", remap = false), remap = true)
    private @Coerce Object tacztweaks$getOrResolve$setMono(@Coerce Object original) {
        ((MonoTaczSound) original).tacztweaks$setMono(tacztweaks$mono);
        return original;
    }
}
