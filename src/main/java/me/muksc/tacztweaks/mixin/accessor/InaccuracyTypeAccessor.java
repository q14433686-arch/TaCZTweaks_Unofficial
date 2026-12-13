package me.muksc.tacztweaks.mixin.accessor;

import com.tacz.guns.resource.pojo.data.gun.InaccuracyType;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Reads the displacement the upstream inaccuracy classifier uses.
 *
 * <p>TaCZ 1.2.0 replaced {@code private static boolean isMove(LivingEntity)} with
 * {@code private static double movement(LivingEntity)}; the classifier itself compares the
 * result against {@code 0.05}, which is exactly what the old boolean did. Mixin resolves
 * {@code @Invoker} names when the accessor is applied, so the stale name would not have failed
 * the build -- it would have crashed at class load. This was a real 1.2.0 break that neither
 * compilation (the annotation processor cannot resolve remap=false TaCZ classes) nor the
 * {@code @At} descriptor audit reported.
 */
@Mixin(value = InaccuracyType.class, remap = false)
public interface InaccuracyTypeAccessor {
    @Invoker("movement")
    static double movement(LivingEntity livingEntity) {
        throw new AssertionError();
    }
}
