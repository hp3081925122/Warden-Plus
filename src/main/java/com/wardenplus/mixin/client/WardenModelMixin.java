package com.wardenplus.mixin.client;

import com.mojang.logging.LogUtils;
import com.wardenplus.client.anim.WardenAnimator;
import net.minecraft.client.model.WardenModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WardenModel.class)
public abstract class WardenModelMixin {
    @Unique
    private WardenAnimator.Parts wardenplus$parts;

    // 按原版构造器的层级缓存部件，避免依赖正式环境中会被重映射的模型字段名。
    @Inject(method = "<init>", at = @At("RETURN"))
    private void wardenplus$bindParts(ModelPart root, CallbackInfo ci) {
        WardenAnimator.Parts parts = new WardenAnimator.Parts();
        parts.body = root.getChild("bone").getChild("body");
        parts.head = parts.body.getChild("head");
        parts.leftArm = parts.body.getChild("left_arm");
        parts.rightArm = parts.body.getChild("right_arm");
        parts.leftRib = parts.body.getChild("left_ribcage");
        parts.rightRib = parts.body.getChild("right_ribcage");
        parts.leftTendril = parts.head.getChild("left_tendril");
        parts.rightTendril = parts.head.getChild("right_tendril");
        wardenplus$parts = parts;
        LogUtils.getLogger().debug("[WardenPlus] Bound all eight animation parts from the Warden model hierarchy");
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/monster/warden/Warden;FFFFF)V", at = @At("TAIL"))
    private void wardenplus$animate(Warden warden, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        WardenAnimator.apply(warden, ageInTicks, wardenplus$parts);
    }
}
