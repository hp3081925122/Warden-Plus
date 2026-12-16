package com.wardenplus.mixin;

import com.wardenplus.warden.WardenControllers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 使用纯 SpongeMixin 拦截末影监守者 Brain 锁定期的 tick，避免依赖 MixinExtras 运行时。 */
@Mixin(Warden.class)
public abstract class WardenMixin {
    @SuppressWarnings("unchecked")
    @Redirect(
            method = "customServerAiStep",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/Brain;tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)V"
            )
    )
    private void wardenplus$lockBrain(Brain<?> brain, ServerLevel level, LivingEntity entity) {
        if (!WardenControllers.isBrainLocked((Warden) (Object) this)) {
            ((Brain<LivingEntity>) brain).tick(level, entity);
        }
    }
}
