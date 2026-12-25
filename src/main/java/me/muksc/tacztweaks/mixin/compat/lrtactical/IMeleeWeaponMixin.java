package me.muksc.tacztweaks.mixin.compat.lrtactical;

import me.muksc.tacztweaks.data.manager.MeleeInteractionManager;
import me.xjqsh.lrtactical.api.item.IMeleeWeapon;
import me.xjqsh.lrtactical.api.melee.MeleeAction;
import me.xjqsh.lrtactical.item.index.MeleeWeaponIndex;
import me.xjqsh.lrtactical.item.melee.CombatData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * LRTactical 26.2 moved the swing onto the {@link IMeleeWeapon} default
 * {@code performAttack} (return value = entities hit). TaCZ 1.2.0 (LRTactical combo
 * support) routes gameplay through the {@code (..., int combo)} overload, so the hook
 * binds that descriptor explicitly and resolves the combo's attack info. A miss goes to
 * the data-driven block-break rules.
 */
@Mixin(value = IMeleeWeapon.class, remap = false)
public interface IMeleeWeaponMixin {
    @Inject(method = "performAttack(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;Lme/xjqsh/lrtactical/api/melee/MeleeAction;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;I)I", at = @At("RETURN"))
    default void tacztweaks$performAttack$handleBlock(
        ServerPlayer player,
        ItemStack stack,
        MeleeAction action,
        Vec3 from,
        Vec3 to,
        int combo,
        CallbackInfoReturnable<Integer> cir
    ) {
        if (cir.getReturnValueI() > 0) return;
        IMeleeWeapon self = (IMeleeWeapon) this;
        Optional<? extends MeleeWeaponIndex<?>> index = self.getMeleeIndex(stack);
        if (index.isEmpty()) return;
        CombatData.MeleeAttackInfo info = index.get().getData().getAttackInfo().getAttackInfo(action, combo);
        if (info == null || info.getHitbox() == null) return;
        float damage = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * info.getFactor());
        MeleeInteractionManager.INSTANCE.handleBlockInteraction(player, info.getHitbox().getMaxRange(), damage);
    }
}
