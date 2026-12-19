package me.muksc.tacztweaks.mixin.modifiers;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tacz.guns.resource.modifier.custom.RecoilModifier;
import me.muksc.tacztweaks.config.Config;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/* Common cache hooks. 1.2.0's diagram body samples this cache directly, so the old
 * client-only RecoilModifierDiagramMixin became redundant and was removed. */
@Mixin(value = RecoilModifier.class, remap = false)
public abstract class RecoilModifierMixin {
    @ModifyExpressionValue(method = "initCache", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/modifier/custom/RecoilModifier;getMaxInGunRecoilKeyFrame([Lcom/tacz/guns/resource/pojo/data/gun/GunRecoilKeyFrame;)F", ordinal = 0))
    private float tacztweaks$initCache$verticalRecoilModifier(float original) {
        return (float) Config.Modifiers.VerticalRecoil.INSTANCE.eval(original);
    }

    @ModifyExpressionValue(method = "initCache", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/modifier/custom/RecoilModifier;getMaxInGunRecoilKeyFrame([Lcom/tacz/guns/resource/pojo/data/gun/GunRecoilKeyFrame;)F", ordinal = 1))
    private float tacztweaks$initCache$horizontalRecoilModifier(float original) {
        return (float) Config.Modifiers.HorizontalRecoil.INSTANCE.eval(original);
    }
}
