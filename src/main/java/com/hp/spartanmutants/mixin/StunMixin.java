package com.hp.spartanmutants.mixin;

import com.hp.spartanmutants.Spartanmutants;
import net.minecraft.world.entity.LivingEntity;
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
}
