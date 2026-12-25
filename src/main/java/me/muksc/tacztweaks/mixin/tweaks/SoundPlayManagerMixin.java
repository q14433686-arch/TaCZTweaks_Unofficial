package me.muksc.tacztweaks.mixin.tweaks;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tacz.guns.GunMod;
import com.tacz.guns.client.resource.pojo.display.SoundData;
import com.tacz.guns.client.sound.GunSoundInstance;
import com.tacz.guns.client.sound.SoundPlayManager;
import com.tacz.guns.sound.SoundManager;
import me.muksc.tacztweaks.client.sound.MonoConversion;
import me.muksc.tacztweaks.config.Config;
import me.muksc.tacztweaks.network.NetworkHandler;
import me.muksc.tacztweaks.network.message.ClientMessageBroadcastSound;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sound tweaks:
 * <ul>
 *   <li>suppress headshot / flesh-hit / kill sounds;</li>
 *   <li>force the default hit/kill sounds regardless of the gun pack's own sounds;</li>
 *   <li>broadcast first-person gun sounds (reload / inspect / bolt / draw / put-away /
 *       fire-select / melee / dry-fire) to other players in multiplayer.</li>
 * </ul>
 *
 * <p>TaCZ 1.2.0 (26.4.1 R1-hotfix2) moved gun sound playback from raw
 * {@code Identifier} to {@code SoundData}: every {@code play*Sound} helper now passes a
 * resolved {@link SoundData} into
 * {@code playClientSound(Entity, SoundData, float, float, int)} (or the nine-argument
 * overload that also carries the concurrency/tracking flags). The old
 * {@code Identifier}-based overloads still exist for the network path, but the bodies we
 * hook no longer call them, so the injection targets must follow the {@code SoundData}
 * descriptors.
 */
@Mixin(value = SoundPlayManager.class, remap = false)
public abstract class SoundPlayManagerMixin {
    @Inject(method = "clearSoundResourceCache", at = @At("HEAD"))
    private static void tacztweaks$clearSoundResourceCache$clearMonoPaths(CallbackInfo ci) {
        MonoConversion.INSTANCE.clear();
    }

    // ---- suppress hit/kill sounds ----
    private static final String SD9 = "Lcom/tacz/guns/client/sound/SoundPlayManager;playClientSound(Lnet/minecraft/world/entity/Entity;Lcom/tacz/guns/client/resource/pojo/display/SoundData;FFIZIZZ)Lcom/tacz/guns/client/sound/GunSoundInstance;";
    private static final String SD5 = "Lcom/tacz/guns/client/sound/SoundPlayManager;playClientSound(Lnet/minecraft/world/entity/Entity;Lcom/tacz/guns/client/resource/pojo/display/SoundData;FFI)Lcom/tacz/guns/client/sound/GunSoundInstance;";
    private static final String GET_SOUND_DATA = "Lcom/tacz/guns/client/resource/GunDisplayInstance;getSoundData(Ljava/lang/String;)Lcom/tacz/guns/client/resource/pojo/display/SoundData;";

    @WrapWithCondition(method = "playHeadHitSound", at = @At(value = "INVOKE", target = SD9))
    private static boolean tacztweaks$playHeadHitSound$conditional(Entity entity, SoundData sound, float volume, float pitch, int distance, boolean mono, int concurrencyLimit, boolean trackEntity, boolean relative) {
        return !Config.Tweaks.INSTANCE.suppressHeadHitSounds();
    }

    @WrapWithCondition(method = "playFleshHitSound", at = @At(value = "INVOKE", target = SD9))
    private static boolean tacztweaks$playFleshHitSound$conditional(Entity entity, SoundData sound, float volume, float pitch, int distance, boolean mono, int concurrencyLimit, boolean trackEntity, boolean relative) {
        return !Config.Tweaks.INSTANCE.suppressFleshHitSounds();
    }

    @WrapWithCondition(method = "playKillSound", at = @At(value = "INVOKE", target = SD5))
    private static boolean tacztweaks$playKillSound$conditional(Entity entity, SoundData sound, float volume, float pitch, int distance) {
        return !Config.Tweaks.INSTANCE.suppressKillSounds();
    }

    // First-person gunshot assets are usually stereo. When the server substitutes one
    // for a positional 3P sound, ask GunSoundInstance to load it as mono as well.
    @WrapOperation(
        method = "lambda$playMessageSound$0",
        at = @At(value = "INVOKE", target = "Ljava/lang/String;equals(Ljava/lang/Object;)Z")
    )
    private static boolean tacztweaks$playMessageSound$monoFirstPersonSounds(
        String expected,
        Object soundName,
        Operation<Boolean> original
    ) {
        boolean result = original.call(expected, soundName);
        if (!Config.Tweaks.INSTANCE.betterMonoConversion()) return result;
        return result || SoundManager.SHOOT_SOUND.equals(soundName) || SoundManager.SILENCE_SOUND.equals(soundName);
    }

    // ---- force default hit/kill sounds ----
    @ModifyExpressionValue(method = "playHeadHitSound", at = @At(value = "INVOKE", target = GET_SOUND_DATA))
    private static SoundData tacztweaks$playHeadHitSounds$forceDefaultSound(SoundData original) {
        return original != null && Config.Tweaks.INSTANCE.forceDefaultHitAndKillSounds()
            ? SoundData.of(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "head_hit"))
            : original;
    }

    @ModifyExpressionValue(method = "playFleshHitSound", at = @At(value = "INVOKE", target = GET_SOUND_DATA))
    private static SoundData tacztweaks$playFleshHitSounds$forceDefaultSound(SoundData original) {
        return original != null && Config.Tweaks.INSTANCE.forceDefaultHitAndKillSounds()
            ? SoundData.of(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "flesh_hit"))
            : original;
    }

    @ModifyExpressionValue(method = "playKillSound", at = @At(value = "INVOKE", target = GET_SOUND_DATA))
    private static SoundData tacztweaks$playKillSounds$forceDefaultSound(SoundData original) {
        return original != null && Config.Tweaks.INSTANCE.forceDefaultHitAndKillSounds()
            ? SoundData.of(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "kill"))
            : original;
    }

    // ---- broadcast first-person gun sounds to other players ----
    @WrapOperation(method = "playDryFireSound", at = @At(value = "INVOKE", target = SD5))
    private static GunSoundInstance tacztweaks$playDryFireSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        return tacztweaks$broadcastSound(entity, sound, volume, pitch, distance, original);
    }

    @WrapOperation(method = "playReloadSound", at = @At(value = "INVOKE", target = SD5, ordinal = 0))
    private static GunSoundInstance tacztweaks$playReloadSound$broadcast0(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        return tacztweaks$broadcastSound(entity, sound, volume, pitch, distance, original);
    }

    @WrapOperation(method = "playReloadSound", at = @At(value = "INVOKE", target = SD5, ordinal = 1))
    private static GunSoundInstance tacztweaks$playReloadSound$broadcast1(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        return tacztweaks$broadcastSound(entity, sound, volume, pitch, distance, original);
    }

    @WrapOperation(method = "playInspectSound", at = @At(value = "INVOKE", target = SD5, ordinal = 0))
    private static GunSoundInstance tacztweaks$playInspectSound$broadcast0(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        return tacztweaks$broadcastSound(entity, sound, volume, pitch, distance, original);
    }

    @WrapOperation(method = "playInspectSound", at = @At(value = "INVOKE", target = SD5, ordinal = 1))
    private static GunSoundInstance tacztweaks$playInspectSound$broadcast1(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        return tacztweaks$broadcastSound(entity, sound, volume, pitch, distance, original);
    }

    @WrapOperation(method = "playBoltSound", at = @At(value = "INVOKE", target = SD5))
    private static GunSoundInstance tacztweaks$playBoltSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        return tacztweaks$broadcastSound(entity, sound, volume, pitch, distance, original);
    }

    @WrapOperation(method = "playDrawSound", at = @At(value = "INVOKE", target = SD5))
    private static GunSoundInstance tacztweaks$playDrawSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        return tacztweaks$broadcastSound(entity, sound, volume, pitch, distance, original);
    }

    @WrapOperation(method = "playPutAwaySound", at = @At(value = "INVOKE", target = SD5))
    private static GunSoundInstance tacztweaks$playPutAwaySound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        return tacztweaks$broadcastSound(entity, sound, volume, pitch, distance, original);
    }

    @WrapOperation(method = "playFireSelectSound", at = @At(value = "INVOKE", target = SD5))
    private static GunSoundInstance tacztweaks$playFireSelectSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        return tacztweaks$broadcastSound(entity, sound, volume, pitch, distance, original);
    }

    @WrapOperation(method = "playMeleeBayonetSound", at = @At(value = "INVOKE", target = SD5))
    private static GunSoundInstance tacztweaks$playMeleeBayonetSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        return tacztweaks$broadcastSound(entity, sound, volume, pitch, distance, original);
    }

    @WrapOperation(method = "playMeleePushSound", at = @At(value = "INVOKE", target = SD5))
    private static GunSoundInstance tacztweaks$playMeleePushSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        return tacztweaks$broadcastSound(entity, sound, volume, pitch, distance, original);
    }

    @WrapOperation(method = "playMeleeStockSound", at = @At(value = "INVOKE", target = SD5))
    private static GunSoundInstance tacztweaks$playMeleeStockSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        return tacztweaks$broadcastSound(entity, sound, volume, pitch, distance, original);
    }

    @Unique
    private static GunSoundInstance tacztweaks$broadcastSound(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        // The network message carries the concrete sound id; SoundData keeps the id plus
        // per-entry volume/pitch overrides that the server cannot re-resolve.
        Identifier name = sound == null ? null : sound.getSound();
        if (Config.Tweaks.INSTANCE.audibleFirstPersonGunSounds() && name != null) NetworkHandler.INSTANCE.sendC2S(new ClientMessageBroadcastSound(name, volume, pitch, distance));
        return original.call(entity, sound, volume, pitch, distance);
    }
}
