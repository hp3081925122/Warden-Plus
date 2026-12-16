package com.wardenplus.mixin.client;

import com.wardenplus.client.ClientDarkness;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 使用纯 SpongeMixin 叠加末影监守者暗域系数，避免依赖 MixinExtras 运行时。 */
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
    @Inject(method = "getDarknessGamma(F)F", at = @At("RETURN"), cancellable = true)
    private void wardenplus$darkness(float partialTick, CallbackInfoReturnable<Float> cir) {
        float extra = ClientDarkness.factor(Minecraft.getInstance().getFrameTime());
        if (extra > cir.getReturnValueF()) {
            cir.setReturnValue(extra);
        }
    }
}
