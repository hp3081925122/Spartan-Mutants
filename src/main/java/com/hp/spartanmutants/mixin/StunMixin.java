package com.hp.spartanmutants.mixin;

import com.hp.spartanmutants.Spartanmutants;
import com.hp.spartanmutants.MutantTrait;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class StunMixin {
    // 暂停主动行动，保留生物原有的 AI 开关和效果计时。
    @Inject(method = "isImmobile", at = @At("HEAD"), cancellable = true)
    private void spartanmutants$stun(CallbackInfoReturnable<Boolean> result) {
        if (Spartanmutants.stunned((LivingEntity) (Object) this)) result.setReturnValue(true);
    }

    // 原版会覆盖入参。在写回前仅返还护甲减伤的三成，保留后续抗性、附魔和吸收计算。
    @ModifyExpressionValue(method = "getDamageAfterArmorAbsorb", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(FFF)F"))
    private float spartanmutants$pierce(float remaining, DamageSource source, float damage) {
        LivingEntity target = (LivingEntity) (Object) this;
        if (damage > remaining && !target.level().isClientSide
                && !(target instanceof ArmorStand) && MutantTrait.piercesArmor(source)) {
            return remaining + (damage - remaining) * 0.3F;
        }
        return remaining;
    }
}
