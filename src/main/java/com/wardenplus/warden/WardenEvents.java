package com.wardenplus.warden;

import com.wardenplus.WardenPlus;
import com.wardenplus.WpConfig;
import com.wardenplus.client.ClientWardenState;
import com.wardenplus.network.Vfx;
import com.wardenplus.network.VfxPayload;
import com.wardenplus.warden.skill.ConvertSkill;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = WardenPlus.MOD_ID)
public final class WardenEvents {
    private static final Identifier HEALTH_ID = Identifier.fromNamespaceAndPath(WardenPlus.MOD_ID, "health_bonus");
    private static final Identifier ATTACK_ID = Identifier.fromNamespaceAndPath(WardenPlus.MOD_ID, "attack_bonus");

    private WardenEvents() {
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Warden warden) || warden.level().isClientSide()) {
            return;
        }
        if (WardenVariant.of(warden) == WardenVariant.NONE) {
            if (!WpConfig.ENHANCE_ALL_WARDENS.get()) {
                return;
            }
            autoEnhance(warden, true);
            if (WardenVariant.of(warden) == WardenVariant.NONE) {
                return;
            }
        }
        WardenController c = WardenControllers.get(warden);
        if (c != null) {
            if (shouldPreventDig(warden, c) && (warden.tickCount % 20 == 0 || !warden.getBrain().hasMemoryValue(MemoryModuleType.DIG_COOLDOWN))) {
                warden.getBrain().setMemoryWithExpiry(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE, 1200L);
            }
            c.tick();
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof Warden warden) || event.getLevel().isClientSide()) {
            return;
        }
        if (warden.isInvisible() && !warden.hasEffect(MobEffects.INVISIBILITY)) {
            warden.setInvisible(false);
            warden.setNoGravity(false);
            double gy = Combat.groundY(warden.level(), warden.getX(), warden.getY() + 3.2, warden.getZ());
            warden.setPos(warden.getX(), Math.max(gy, warden.getY()), warden.getZ());
        }
        if (WardenVariant.of(warden) == WardenVariant.NONE) {
            if (WpConfig.ENHANCE_ALL_WARDENS.get()) {
                autoEnhance(warden, false);
            } else {
                AttributeInstance health = warden.getAttribute(Attributes.MAX_HEALTH);
                if (health != null && health.getModifier(HEALTH_ID) != null) {
                    health.removeModifier(HEALTH_ID);
                    warden.setHealth(Math.min(warden.getHealth(), warden.getMaxHealth()));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Warden warden) || !WpConfig.CONVERSION_ENABLED.get()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        WardenVariant variant = conversionVariant(stack);
        if (variant == WardenVariant.NONE || !warden.isAlive()) {
            return;
        }
        Player player = event.getEntity();
        if (event.getLevel().isClientSide()) {
            if (ClientWardenState.variant(warden.getId()) == 0) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
            return;
        }
        if (WardenVariant.of(warden) != WardenVariant.NONE) {
            return;
        }
        WardenVariant.set(warden, variant);
        applyAttributes(warden, variant, true);
        warden.setPersistenceRequired();
        if (WpConfig.CONSUME_ITEM.get() && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        player.swing(event.getHand(), net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        Vfx.send(warden, Vfx.VARIANT, 0, variant.ordinal());
        WardenController c = WardenControllers.get(warden);
        if (c != null) {
            c.queue(new ConvertSkill(variant, player));
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    private static WardenVariant conversionVariant(ItemStack stack) {
        if (stack.isEmpty()) {
            return WardenVariant.NONE;
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (WpConfig.ECHO_ENABLED.get() && id.equals(WpConfig.ECHO_ITEM.get())) {
            return WardenVariant.ECHO;
        }
        if (id.equals(WpConfig.ENDER_ITEM.get())) {
            return WardenVariant.ENDER;
        }
        return WardenVariant.NONE;
    }

    private static void autoEnhance(Warden warden, boolean syncNow) {
        if (!warden.isAlive()) {
            return;
        }
        WardenVariant.set(warden, WardenVariant.ENDER);
        applyAttributes(warden, WardenVariant.ENDER, false);
        if (syncNow) {
            Vfx.send(warden, Vfx.VARIANT, 0, WardenVariant.ENDER.ordinal());
            WardenController c = WardenControllers.get(warden);
            if (c != null && c.stage() > 1) {
                Vfx.send(warden, Vfx.STAGE, 0, c.stage());
            }
        }
    }

    private static boolean shouldPreventDig(Warden warden, WardenController c) {
        return warden.isPersistenceRequired() || warden.hasCustomName() || c.busy() || c.hazardsActive() || c.currentTarget() != null;
    }

    private static void applyAttributes(Warden warden, WardenVariant variant, boolean fullHeal) {
        CompoundTag tag = warden.getPersistentData();
        if (tag.getBoolean(WardenVariant.ATTR_KEY).orElse(false)) {
            return;
        }
        tag.putBoolean(WardenVariant.ATTR_KEY, true);
        double healthMult = variant == WardenVariant.ENDER ? WpConfig.ENDER_HEALTH_MULTIPLIER.get() : WpConfig.HEALTH_MULTIPLIER.get();
        AttributeInstance health = warden.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            float prevMax = warden.getMaxHealth();
            float ratio = prevMax > 0.0F ? warden.getHealth() / prevMax : 1.0F;
            health.removeModifier(HEALTH_ID);
            if (Math.abs(healthMult - 1.0) > 1.0E-6) {
                health.addPermanentModifier(new AttributeModifier(HEALTH_ID, healthMult - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            if (fullHeal) {
                warden.setHealth(warden.getMaxHealth());
            } else if (Math.abs(healthMult - 1.0) > 1.0E-6) {
                warden.setHealth(Mth.clamp(warden.getMaxHealth() * ratio, 1.0F, warden.getMaxHealth()));
            }
        }
        if (variant == WardenVariant.ENDER) {
            double attackMult = WpConfig.ENDER_ATTACK_MULTIPLIER.get();
            AttributeInstance attack = warden.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attack != null && Math.abs(attackMult - 1.0) > 1.0E-6) {
                attack.removeModifier(ATTACK_ID);
                attack.addPermanentModifier(new AttributeModifier(ATTACK_ID, attackMult - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Warden warden && !event.getLevel().isClientSide()) {
            WardenControllers.remove(warden);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Warden warden) || warden.level().isClientSide()) {
            return;
        }
        WardenController c = WardenControllers.peek(warden);
        if (c == null) {
            return;
        }
        if (c.isInvulnerable() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            return;
        }
        if (tryDodge(c, event.getSource())) {
            event.setCanceled(true);
            return;
        }
        if (c.damageTakenScale != 1.0F) {
            event.setAmount(event.getAmount() * c.damageTakenScale);
        }
    }

    private static boolean tryDodge(WardenController c, DamageSource source) {
        if (c.variant != WardenVariant.ENDER || c.busy() || c.dodgeCooldown > 0 || !source.is(DamageTypeTags.IS_PROJECTILE)) {
            return false;
        }
        Warden warden = c.warden;
        if (warden.hasPose(Pose.EMERGING) || warden.hasPose(Pose.DIGGING)) {
            return false;
        }
        if (warden.getRandom().nextDouble() >= WpConfig.DODGE_CHANCE.get()) {
            return false;
        }
        if (!EnderOps.randomTeleport(warden, warden, 3.0, 7.0)) {
            return false;
        }
        c.dodgeCooldown = WpConfig.DODGE_COOLDOWN.get();
        return true;
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof Warden warden) || source.getDirectEntity() != warden || warden.level().isClientSide()) {
            return;
        }
        if (!source.is(DamageTypes.MOB_ATTACK) || event.getInflictedDamage() <= 0) {
            return;
        }
        WardenController c = WardenControllers.peek(warden);
        if (c == null || c.variant != WardenVariant.ENDER || c.busy() || c.hazardsActive() || c.touchCooldown > 0) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (!victim.isAlive() || victim.isPassenger() || warden.getRandom().nextDouble() >= WpConfig.TOUCH_CHANCE.get()) {
            return;
        }
        double min = WpConfig.TOUCH_MIN_DISTANCE.get();
        double max = Math.max(min, WpConfig.TOUCH_MAX_DISTANCE.get());
        if (EnderOps.randomTeleport(warden, victim, min, max)) {
            c.touchCooldown = WpConfig.TOUCH_COOLDOWN.get();
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Warden warden) || warden.level().isClientSide() || WardenVariant.of(warden) != WardenVariant.ENDER) {
            return;
        }
        if (!(warden.level() instanceof ServerLevel level) || !level.getGameRules().get(GameRules.MOB_DROPS)) {
            return;
        }
        if (!"minecraft:entities/warden".equals(WpConfig.ENDER_LOOT_TABLE.get())) {
            return;
        }
        ItemEntity drop = new ItemEntity(warden.level(), warden.getX(), warden.getY(), warden.getZ(), new ItemStack(Items.ENDER_PEARL));
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof Warden warden) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        WardenVariant variant = WardenVariant.of(warden);
        if (variant == WardenVariant.NONE) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new VfxPayload(Vfx.VARIANT, warden.getId(), 0, new float[]{variant.ordinal()}));
        WardenController c = WardenControllers.get(warden);
        if (c != null && c.stage() > 1) {
            PacketDistributor.sendToPlayer(player, new VfxPayload(Vfx.STAGE, warden.getId(), 0, new float[]{c.stage()}));
        }
    }
}





