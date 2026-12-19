package me.muksc.tacztweaks.mixin.modifiers;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.tacz.guns.client.event.CameraSetupEvent;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.resource.pojo.data.gun.GunRecoil;
import me.muksc.tacztweaks.config.Config;
import me.muksc.tacztweaks.mixininterface.modifiers.GunRecoilExtension;
import org.apache.commons.math3.analysis.polynomials.PolynomialSplineFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Applies vertical / horizontal (and crawl / aim) recoil modifiers to the recoil
 * spline functions generated when a shot is fired.
 */
@Mixin(value = CameraSetupEvent.class, remap = false)
public abstract class CameraSetupEventMixin {
    @WrapOperation(method = "initialCameraRecoil(Lnet/minecraft/world/entity/LivingEntity;)V", remap = true, at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/GunData;getCrawlRecoilMultiplier()F"))
    private static float tacztweaks$initialCameraRecoil$setCrawl(GunData instance, Operation<Float> original, @Share("crawl") LocalBooleanRef crawlRef) {
        crawlRef.set(true);
        return original.call(instance);
    }

    @ModifyExpressionValue(method = "initialCameraRecoil(Lnet/minecraft/world/entity/LivingEntity;)V", remap = true, at = @At(value = "INVOKE", target = "Lcom/tacz/guns/api/client/gameplay/IClientPlayerGunOperator;getClientAimingProgress(F)F"))
    private static float tacztweaks$initialCameraRecoil$storeAimingProgress(float original, @Share("aimingProgress") LocalFloatRef aimingProgressRef) {
        aimingProgressRef.set(original);
        return original;
    }

    @WrapOperation(method = "initialCameraRecoil(Lnet/minecraft/world/entity/LivingEntity;)V", remap = true, at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/GunRecoil;genPitchSplineFunction(F)Lorg/apache/commons/math3/analysis/polynomials/PolynomialSplineFunction;"))
    private static PolynomialSplineFunction tacztweaks$initialCameraRecoil$verticalRecoilModifier(
        GunRecoil instance,
        float modifier,
        Operation<PolynomialSplineFunction> original,
        @Share("crawl") LocalBooleanRef crawlRef,
        @Share("aimingProgress") LocalFloatRef aimingProgressRef
    ) {
        GunRecoilExtension ext = (GunRecoilExtension) instance;
        try {
            ext.tacztweaks$setModifier(value -> {
                boolean negative = value < 0;
                double recoil = Config.Modifiers.VerticalRecoil.INSTANCE.eval(Math.abs(value));
                if (crawlRef.get()) recoil = Config.Modifiers.CrawlVerticalRecoil.INSTANCE.eval(recoil);
                double aimingModifier = Config.Modifiers.AimVerticalRecoil.INSTANCE.eval(recoil) - recoil;
                recoil = recoil + (aimingModifier * aimingProgressRef.get());
                return recoil * (negative ? -1 : 1);
            });
            return original.call(instance, modifier);
        } finally {
            ext.tacztweaks$setModifier(null);
        }
    }

    @WrapOperation(method = "initialCameraRecoil(Lnet/minecraft/world/entity/LivingEntity;)V", remap = true, at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/GunRecoil;genYawSplineFunction(F)Lorg/apache/commons/math3/analysis/polynomials/PolynomialSplineFunction;"))
    private static PolynomialSplineFunction tacztweaks$initialCameraRecoil$horizontalRecoilModifier(
        GunRecoil instance,
        float modifier,
        Operation<PolynomialSplineFunction> original,
        @Share("crawl") LocalBooleanRef crawlRef,
        @Share("aimingProgress") LocalFloatRef aimingProgressRef
    ) {
        GunRecoilExtension ext = (GunRecoilExtension) instance;
        try {
            ext.tacztweaks$setModifier(value -> {
                boolean negative = value < 0;
                double recoil = Config.Modifiers.HorizontalRecoil.INSTANCE.eval(Math.abs(value));
                if (crawlRef.get()) recoil = Config.Modifiers.CrawlHorizontalRecoil.INSTANCE.eval(recoil);
                double aimingModifier = Config.Modifiers.AimHorizontalRecoil.INSTANCE.eval(recoil) - recoil;
                recoil = recoil + (aimingModifier * aimingProgressRef.get());
                return recoil * (negative ? -1 : 1);
            });
            return original.call(instance, modifier);
        } finally {
            ext.tacztweaks$setModifier(null);
        }
    }
}
