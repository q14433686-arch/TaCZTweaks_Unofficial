package me.muksc.tacztweaks.mixin.gun;

import com.tacz.guns.client.renderer.entity.EntityBulletRenderer;
import com.tacz.guns.entity.EntityKineticBullet;
import me.muksc.tacztweaks.config.Config;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EntityBulletRenderer.class, remap = false)
public abstract class EntityBulletRendererMixin {
    // 26.3: EntityRenderer#shouldRender gained a trailing float partialTicks, and TaCZ's
    // override follows it (EntityBulletRenderer.java:384). The injector signature must
    // carry the extra float or the injection point no longer resolves.
    @Inject(method = "shouldRender(Lcom/tacz/guns/entity/EntityKineticBullet;Lnet/minecraft/client/renderer/culling/Frustum;DDDF)Z", at = @At("HEAD"), cancellable = true)
    private void tacztweaks$shouldRender$always(EntityKineticBullet bullet, Frustum camera, double pCamX, double pCamY, double pCamZ, float partialTicks, CallbackInfoReturnable<Boolean> cir) {
        if (!Config.Gun.INSTANCE.disableBulletCulling()) return;
        cir.setReturnValue(true);
    }
}
