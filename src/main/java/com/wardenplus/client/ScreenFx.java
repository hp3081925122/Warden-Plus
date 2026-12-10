package com.wardenplus.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.hp.hpslib.camera.HpsCameraShake;
import org.hp.hpslib.render.screen.HpsScreenFx;

// 客户端屏震与屏幕叠加后效入口：统一委托 HPSlib 全局引擎，获得跨模组上限封顶与光敏安全配置。
public final class ScreenFx {
    private static int lastVignetteRgb = 0x0D4D66;

    private ScreenFx() {
    }

    public static void shakeAt(Vec3 pos, float strength, float range) {
        if (pos == null || strength <= 0.001F || range <= 0.001F) {
            return;
        }
        HpsCameraShake.shakeAt(pos, range, Mth.clamp(strength * 0.55F, 0.0F, 1.0F));
    }

    public static void flash(float r, float g, float b, float amount) {
        HpsScreenFx.flash(amount, toRgb(r, g, b));
    }

    public static void vignette(float amount, float r, float g, float b) {
        lastVignetteRgb = toRgb(r, g, b);
        HpsScreenFx.sustainVignette(amount, lastVignetteRgb);
    }

    public static void pulse(float amount) {
        HpsScreenFx.pulse(amount, lastVignetteRgb);
    }

    public static void tick() {
        // 状态衰减已由 HPSlib 全局客户端 tick 统一维护。
    }

    public static float shakePitch() {
        return 0.0F;
    }

    public static float shakeYaw() {
        return 0.0F;
    }

    public static float shakeRoll() {
        return 0.0F;
    }

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        // 屏幕闪光、柔边暗角与脉冲绘制已由 HPSlib 全局叠加层统一渲染。
    }

    private static int toRgb(float r, float g, float b) {
        int ri = Mth.clamp(Math.round(r * 255.0F), 0, 255);
        int gi = Mth.clamp(Math.round(g * 255.0F), 0, 255);
        int bi = Mth.clamp(Math.round(b * 255.0F), 0, 255);
        return (ri << 16) | (gi << 8) | bi;
    }
}
