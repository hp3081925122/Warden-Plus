package com.wardenplus.warden;

import com.wardenplus.WardenPlus;
import com.wardenplus.WpConfig;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.hp.hpslib.entity.HpsCombatUtil;

// 监守者战斗与地形辅助工具：通用伤害缩放、推拉、地面探测与射线裁剪委托 HPSlib 实现。
public final class Combat {
    public static final ResourceKey<DamageType> ECHO = ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(WardenPlus.MOD_ID, "echo"));

    private Combat() {
    }

    public static float damage(Warden warden, SkillType type) {
        double ratio = WpConfig.skill(type).damage().get();
        return HpsCombatUtil.scaledSkillDamage(warden, ratio * WpConfig.SKILL_DAMAGE_MULTIPLIER.get(), 30.0D);
    }

    public static DamageSource echo(Warden warden) {
        return new DamageSource(warden.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(ECHO), warden);
    }

    public static DamageSource physical(Warden warden) {
        return warden.damageSources().mobAttack(warden);
    }

    public static List<LivingEntity> victims(Warden warden, AABB box) {
        return warden.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != warden && e.isAlive() && warden.canTargetEntity(e));
    }

    public static void knock(LivingEntity target, double fromX, double fromZ, double horizontal, double up) {
        double scale = WpConfig.KNOCKBACK_SCALE.get();
        double resist = HpsCombatUtil.knockbackResistFactor(target);
        double dx = fromX - target.getX();
        double dz = fromZ - target.getZ();
        if (dx * dx + dz * dz < 1.0E-4) {
            dx = target.getRandom().nextDouble() - 0.5;
            dz = target.getRandom().nextDouble() - 0.5;
        }
        if (horizontal > 0) {
            target.knockback(horizontal * scale, dx, dz, target.damageSources().generic(), 0.0F);
        }
        if (up > 0) {
            target.setDeltaMovement(target.getDeltaMovement().add(0.0, up * scale * resist, 0.0));
        }
        target.hurtMarked = true;
    }

    public static void pull(LivingEntity target, Vec3 center, double strength) {
        HpsCombatUtil.pullToward(target, center, strength * WpConfig.KNOCKBACK_SCALE.get(), true);
    }

    public static double groundY(Level level, double x, double y, double z) {
        return HpsCombatUtil.findGroundY(level, x, y, z, 6, 12);
    }

    public static boolean onGroundNear(LivingEntity e, double groundY) {
        return e.onGround() || e.getY() - groundY < 0.35;
    }

    public static boolean blocked(Level level, Vec3 from, Vec3 to, LivingEntity viewer) {
        return HpsCombatUtil.isLineOfSightBlocked(level, from, to, viewer);
    }

    public static Vec3 clipBlocks(Level level, Vec3 from, Vec3 to, LivingEntity viewer) {
        return HpsCombatUtil.clipBlocks(level, from, to, viewer);
    }

    public static double segmentDistance(Vec3 p, Vec3 a, Vec3 b) {
        return HpsCombatUtil.segmentDistance(p, a, b);
    }
}
