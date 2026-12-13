package me.muksc.tacztweaks.mixin.tweaks;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tacz.guns.GunMod;
import com.tacz.guns.client.resource.pojo.display.SoundData;
import com.tacz.guns.client.sound.GunSoundInstance;
import com.tacz.guns.client.sound.SoundPlayManager;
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
 * <p>TaCZ 1.2.0 moved gun sound playback from a bare {@code Identifier} to
 * {@link SoundData} (id plus per-entry volume/pitch overrides). Every helper below now passes
 * {@code SoundData} into {@code playClientSound}, so the injection descriptors follow it; the
 * network packet still carries only the concrete sound id.
 */
@Mixin(value = SoundPlayManager.class, remap = false)
public abstract class SoundPlayManagerMixin {
    private static final String SD9 = "Lcom/tacz/guns/client/sound/SoundPlayManager;playClientSound(Lnet/minecraft/world/entity/Entity;Lcom/tacz/guns/client/resource/pojo/display/SoundData;FFIZIZZ)Lcom/tacz/guns/client/sound/GunSoundInstance;";
    private static final String SD5 = "Lcom/tacz/guns/client/sound/SoundPlayManager;playClientSound(Lnet/minecraft/world/entity/Entity;Lcom/tacz/guns/client/resource/pojo/display/SoundData;FFI)Lcom/tacz/guns/client/sound/GunSoundInstance;";
    private static final String GET_SOUND_DATA = "Lcom/tacz/guns/client/resource/GunDisplayInstance;getSoundData(Ljava/lang/String;)Lcom/tacz/guns/client/resource/pojo/display/SoundData;";

    // ---- suppress hit/kill sounds ----
    @WrapWithCondition(method = "playHeadHitSound", at = @At(value = "INVOKE", target = SD9, remap = true))
    private static boolean tacztweaks$playHeadHitSound$conditional(Entity entity, SoundData sound, float volume, float pitch, int distance, boolean mono, int concurrencyLimit, boolean trackEntity, boolean relative) {
        return !Config.Tweaks.INSTANCE.suppressHeadHitSounds();
    }

    @WrapWithCondition(method = "playFleshHitSound", at = @At(value = "INVOKE", target = SD9, remap = true))
    private static boolean tacztweaks$playFleshHitSound$conditional(Entity entity, SoundData sound, float volume, float pitch, int distance, boolean mono, int concurrencyLimit, boolean trackEntity, boolean relative) {
        return !Config.Tweaks.INSTANCE.suppressFleshHitSounds();
    }

    @WrapWithCondition(method = "playKillSound", at = @At(value = "INVOKE", target = SD5, remap = true))
    private static boolean tacztweaks$playKillSound$conditional(Entity entity, SoundData sound, float volume, float pitch, int distance) {
        return !Config.Tweaks.INSTANCE.suppressKillSounds();
    }

    // ---- force default hit/kill sounds ----
    @ModifyExpressionValue(method = "playHeadHitSound", at = @At(value = "INVOKE", target = GET_SOUND_DATA, remap = true))
    private static SoundData tacztweaks$playHeadHitSounds$forceDefaultSound(SoundData original) {
        return original != null && Config.Tweaks.INSTANCE.forceDefaultHitAndKillSounds()
            ? SoundData.of(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "head_hit"))
            : original;
    }

    @ModifyExpressionValue(method = "playFleshHitSound", at = @At(value = "INVOKE", target = GET_SOUND_DATA, remap = true))
    private static SoundData tacztweaks$playFleshHitSounds$forceDefaultSound(SoundData original) {
        return original != null && Config.Tweaks.INSTANCE.forceDefaultHitAndKillSounds()
            ? SoundData.of(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "flesh_hit"))
            : original;
    }

    @ModifyExpressionValue(method = "playKillSound", at = @At(value = "INVOKE", target = GET_SOUND_DATA, remap = true))
    private static SoundData tacztweaks$playKillSounds$forceDefaultSound(SoundData original) {
        return original != null && Config.Tweaks.INSTANCE.forceDefaultHitAndKillSounds()
            ? SoundData.of(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "kill"))
            : original;
    }

    // ---- broadcast first-person gun sounds to other players ----
    @WrapOperation(method = "playDryFireSound", at = @At(value = "INVOKE", target = SD5, remap = true))
    private static GunSoundInstance tacztweaks$playDryFireSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        tacztweaks$sendBroadcast(sound, volume, pitch, distance);
        return original.call(entity, sound, volume, pitch, distance);
    }

    // 1.21.11 note: playReloadSound / playInspectSound route through the private helper
    // playCompositeAnimationContainerSound(entity, sound), which in turn calls the ten-argument
    // playClientSound(Entity, SoundData, F, F, I, Z, I, Z, Z, Z). Wrap that single choke point so
    // reload & inspect sounds still broadcast with their real volume/pitch/distance.
    private static final String SD10 = "Lcom/tacz/guns/client/sound/SoundPlayManager;playClientSound(Lnet/minecraft/world/entity/Entity;Lcom/tacz/guns/client/resource/pojo/display/SoundData;FFIZIZZZ)Lcom/tacz/guns/client/sound/GunSoundInstance;";

    @WrapOperation(method = "playCompositeAnimationContainerSound", at = @At(value = "INVOKE", target = SD10, remap = true))
    private static GunSoundInstance tacztweaks$playCompositeAnimationContainerSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, boolean mono, int concurrencyLimit, boolean trackEntity, boolean relative, boolean repeat, Operation<GunSoundInstance> original) {
        tacztweaks$sendBroadcast(sound, volume, pitch, distance);
        return original.call(entity, sound, volume, pitch, distance, mono, concurrencyLimit, trackEntity, relative, repeat);
    }

    @WrapOperation(method = "playBoltSound", at = @At(value = "INVOKE", target = SD5, remap = true))
    private static GunSoundInstance tacztweaks$playBoltSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        tacztweaks$sendBroadcast(sound, volume, pitch, distance);
        return original.call(entity, sound, volume, pitch, distance);
    }

    @WrapOperation(method = "playDrawSound", at = @At(value = "INVOKE", target = SD5, remap = true))
    private static GunSoundInstance tacztweaks$playDrawSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        tacztweaks$sendBroadcast(sound, volume, pitch, distance);
        return original.call(entity, sound, volume, pitch, distance);
    }

    @WrapOperation(method = "playPutAwaySound", at = @At(value = "INVOKE", target = SD5, remap = true))
    private static GunSoundInstance tacztweaks$playPutAwaySound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        tacztweaks$sendBroadcast(sound, volume, pitch, distance);
        return original.call(entity, sound, volume, pitch, distance);
    }

    @WrapOperation(method = "playFireSelectSound", at = @At(value = "INVOKE", target = SD5, remap = true))
    private static GunSoundInstance tacztweaks$playFireSelectSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        tacztweaks$sendBroadcast(sound, volume, pitch, distance);
        return original.call(entity, sound, volume, pitch, distance);
    }

    @WrapOperation(method = "playMeleeBayonetSound", at = @At(value = "INVOKE", target = SD5, remap = true))
    private static GunSoundInstance tacztweaks$playMeleeBayonetSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        tacztweaks$sendBroadcast(sound, volume, pitch, distance);
        return original.call(entity, sound, volume, pitch, distance);
    }

    @WrapOperation(method = "playMeleePushSound", at = @At(value = "INVOKE", target = SD5, remap = true))
    private static GunSoundInstance tacztweaks$playMeleePushSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        tacztweaks$sendBroadcast(sound, volume, pitch, distance);
        return original.call(entity, sound, volume, pitch, distance);
    }

    @WrapOperation(method = "playMeleeStockSound", at = @At(value = "INVOKE", target = SD5, remap = true))
    private static GunSoundInstance tacztweaks$playMeleeStockSound$broadcast(Entity entity, SoundData sound, float volume, float pitch, int distance, Operation<GunSoundInstance> original) {
        tacztweaks$sendBroadcast(sound, volume, pitch, distance);
        return original.call(entity, sound, volume, pitch, distance);
    }

    @Inject(method = "clearSoundResourceCache", at = @At("TAIL"))
    private static void tacztweaks$clearSoundResourceCache$clearMonoRequests(CallbackInfo ci) {
        MonoConversion.INSTANCE.clear();
    }

    /**
     * The packet only carries the concrete sound id, so per-entry {@code SoundData} volume and
     * pitch overrides are not replayed on the receiving side (same as the 1.1.8 behaviour).
     */
    @Unique
    private static void tacztweaks$sendBroadcast(SoundData sound, float volume, float pitch, int distance) {
        Identifier name = sound == null ? null : sound.getSound();
        if (Config.Tweaks.INSTANCE.audibleFirstPersonGunSounds() && name != null) {
            NetworkHandler.INSTANCE.sendC2S(new ClientMessageBroadcastSound(name, volume, pitch, distance));
        }
    }
}
