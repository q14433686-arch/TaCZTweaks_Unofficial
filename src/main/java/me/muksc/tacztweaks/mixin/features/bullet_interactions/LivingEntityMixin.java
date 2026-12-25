package me.muksc.tacztweaks.mixin.features.bullet_interactions;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.init.ModDamageTypes;
import me.muksc.tacztweaks.TaCZTweaks;
import me.muksc.tacztweaks.data.manager.BulletInteractionManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import kotlin.jvm.functions.Function1;

import java.util.Optional;

/**
 * Applies data-driven shield rules through 26.2+'s {@link BlocksAttacks} component.
 *
 * <p>Older Minecraft versions implemented shields in {@code Player#hurtCurrentlyUsedShield}
 * and {@code disableShield}. Both methods disappeared in 26.2. The exact replacement path is
 * {@code LivingEntity.applyItemBlocking}: resolve blocked damage, damage the blocking item,
 * then return the blocked amount to {@code hurtServer}. Hooking those two component calls
 * preserves vanilla angle/bypass checks while allowing the datapack to replace damage,
 * durability and cooldown values. In 26.4.1 both {@code applyItemBlocking} and
 * {@code BlocksAttacks#resolveBlockedDamage} return {@code Optional<Float>} (empty when the
 * attack is not blocked); the wraps below preserve that wrapper instead of collapsing it to
 * a primitive.</p>
 *
 * <h2>NeoForge 26.4.1.x call site</h2>
 * NeoForge's 26.4.x patch adds the six-argument overload
 * {@code hurtBlockingItem(Level, ItemStack, LivingEntity, InteractionHand, float, int fixedDamage)}
 * and rewrites {@code LivingEntity#applyItemBlocking} to call only that overload, passing
 * {@code ShieldBlockEvent#shieldDamage()} as the last argument (verified against the NeoForge
 * {@code 26.4.x} {@code BlocksAttacks.java.patch} / {@code LivingEntity.java.patch} sources).
 * The unpatched 26.4.1 vanilla jar used for offline compilation has only the five-argument
 * vanilla method, so the strict audit reports the two expected NeoForge-patch-only misses;
 * the 26.4.1.5-beta patched jar itself was not downloadable on the maintainer machine. The wrap
 * below therefore targets the six-argument descriptor; unlike 26.1.2/26.2 there is no vanilla
 * five-argument call site to keep as a fallback. The RETURN handler still logs a one-time
 * warning when a shield rule was resolved but no durability wrap consumed it.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Unique
    private Function1<Integer, Integer> tacztweaks$shieldDurability;

    @Unique
    private int tacztweaks$shieldDisableTicks;

    @Unique
    private boolean tacztweaks$shieldDurabilityApplied;

    @Unique
    private static boolean tacztweaks$warnedMissingDurabilityHook;

    @Inject(method = "applyItemBlocking", at = @At("HEAD"))
    private void tacztweaks$applyItemBlocking$reset(
        ServerLevel level,
        DamageSource source,
        float amount,
        CallbackInfoReturnable<Optional<Float>> cir
    ) {
        tacztweaks$shieldDurability = null;
        tacztweaks$shieldDisableTicks = 0;
        tacztweaks$shieldDurabilityApplied = false;
    }

    @WrapOperation(
        method = "applyItemBlocking",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/component/BlocksAttacks;resolveBlockedDamage(Lnet/minecraft/world/damagesource/DamageSource;FD)Ljava/util/Optional;"
        )
    )
    private Optional<Float> tacztweaks$applyItemBlocking$customDamage(
        BlocksAttacks attacks,
        DamageSource source,
        float amount,
        double angle,
        Operation<Optional<Float>> original
    ) {
        Optional<Float> vanillaResult = original.call(attacks, source, amount, angle);
        float vanillaBlocked = vanillaResult.orElse(0.0F);
        if (vanillaBlocked <= 0.0F || !source.is(ModDamageTypes.BULLETS_TAG)) return vanillaResult;
        if (!(source.getDirectEntity() instanceof EntityKineticBullet bullet)) return vanillaResult;

        LivingEntity self = (LivingEntity) (Object) this;
        ItemStack shield = self.getItemBlockingWith();
        if (shield == null || shield.isEmpty()) return vanillaResult;

        BulletInteractionManager.ShieldInteractionResult result =
            BulletInteractionManager.INSTANCE.handleShieldInteraction(bullet, bullet.position(), shield, amount);
        if (result == null) return vanillaResult;
        tacztweaks$shieldDurability = result.getDurabilityDamage();
        tacztweaks$shieldDisableTicks = Math.max(0, result.getDisableDuration());
        return Optional.of(Math.clamp(result.getBlockedDamage(), 0.0F, amount));
    }

    /**
     * NeoForge 26.4.1.x call site: the extra {@code fixedDamage} argument already lets us hand the
     * custom durability cost back to vanilla/NeoForge code, so the item damage, break callback
     * and {@code onPlayerDestroyItem} event all keep running in their normal place.
     */
    @WrapOperation(
        method = "applyItemBlocking",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/component/BlocksAttacks;hurtBlockingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;FI)V"
        )
    )
    private void tacztweaks$applyItemBlocking$customDurabilityNeoForge(
        BlocksAttacks attacks,
        Level level,
        ItemStack stack,
        LivingEntity entity,
        InteractionHand hand,
        float blockedDamage,
        int fixedDamage,
        Operation<Void> original
    ) {
        tacztweaks$shieldDurabilityApplied = true;
        Function1<Integer, Integer> durability = tacztweaks$shieldDurability;
        if (durability == null) {
            original.call(attacks, level, stack, entity, hand, blockedDamage, fixedDamage);
            return;
        }

        // fixedDamage < 0 means "no override", i.e. use the component's own itemDamage curve.
        int vanillaDamage = fixedDamage < 0 ? attacks.itemDamage().apply(blockedDamage) : fixedDamage;
        int customDamage = Math.max(0, durability.invoke(vanillaDamage));
        original.call(attacks, level, stack, entity, hand, blockedDamage, customDamage);
        tacztweaks$applyShieldDisable(level, stack, entity);
    }

    @Unique
    private void tacztweaks$applyShieldDisable(Level level, ItemStack stack, LivingEntity entity) {
        if (tacztweaks$shieldDisableTicks > 0 && entity instanceof Player player && !stack.isEmpty()) {
            player.getCooldowns().addCooldown(stack, tacztweaks$shieldDisableTicks);
            player.stopUsingItem();
        }
    }

    @Inject(method = "applyItemBlocking", at = @At("RETURN"))
    private void tacztweaks$applyItemBlocking$clear(
        ServerLevel level,
        DamageSource source,
        float amount,
        CallbackInfoReturnable<Optional<Float>> cir
    ) {
        if (tacztweaks$shieldDurability != null && !tacztweaks$shieldDurabilityApplied
            && !tacztweaks$warnedMissingDurabilityHook) {
            tacztweaks$warnedMissingDurabilityHook = true;
            TaCZTweaks.LOGGER.warn(
                "A bullet_interactions shield rule resolved custom durability/disable values, but neither "
                    + "BlocksAttacks#hurtBlockingItem wrap matched this Minecraft/NeoForge build. Shield "
                    + "durability and disable overrides are inactive; please report this with your exact "
                    + "Minecraft and NeoForge versions."
            );
        }
        tacztweaks$shieldDurability = null;
        tacztweaks$shieldDisableTicks = 0;
        tacztweaks$shieldDurabilityApplied = false;
    }
}
