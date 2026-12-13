package me.muksc.tacztweaks.mixin.modifiers;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tacz.guns.resource.modifier.custom.RpmModifier;
import me.muksc.tacztweaks.config.Config;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Client-only baseline adjustment for the refit-screen RPM diagram.
 *
 * <p>TaCZ 1.2.0 moved the raw RPM sample into
 * {@code getDisplayRpm(GunData, FireMode, AttachmentCacheProperty, boolean)}; the
 * diagram body only consumes its result, so the hook follows it there.
 */
@Mixin(value = RpmModifier.class, remap = false)
public abstract class RPMModifierDiagramMixin {
    @ModifyExpressionValue(method = "getDisplayRpm", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/GunData;getRoundsPerMinute(Lcom/tacz/guns/api/item/gun/FireMode;)I"))
    private static int tacztweaks$getDisplayRpm$rpmModifier(int original) {
        return (int) Config.Modifiers.RPM.INSTANCE.eval(original);
    }
}
