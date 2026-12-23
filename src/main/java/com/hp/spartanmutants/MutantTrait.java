package com.hp.spartanmutants;

import com.hp.spartanmutants.Spartanmutants.Family;
import java.util.Optional;
import com.google.common.collect.ImmutableMultimap;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import com.oblivioussp.spartanweaponry.api.IWeaponTraitContainer;
import com.oblivioussp.spartanweaponry.api.WeaponMaterial;
import com.oblivioussp.spartanweaponry.api.trait.IMeleeTraitCallback;
import com.oblivioussp.spartanweaponry.api.trait.IRangedTraitCallback;
import com.oblivioussp.spartanweaponry.api.trait.IThrowingTraitCallback;
import com.oblivioussp.spartanweaponry.api.trait.WeaponTrait;

public final class MutantTrait extends WeaponTrait implements IMeleeTraitCallback, IRangedTraitCallback, IThrowingTraitCallback {
    private static final String SHOT = "spartanmutants:shot";
    private static final Family[] FAMILIES = Family.values();
    private final Family family;

    MutantTrait(Family family) {
        super(family.trait, Spartanmutants.MOD_ID, TraitQuality.POSITIVE);
        this.family = family;
        setUniversal();
    }

    @Override public Optional<IMeleeTraitCallback> getMeleeCallback() { return Optional.of(this); }
    @Override public Optional<IRangedTraitCallback> getRangedCallback() { return Optional.of(this); }
    @Override public Optional<IThrowingTraitCallback> getThrowingCallback() { return Optional.of(this); }

    // 发射时保存特性，换手或重载区块后仍使用原武器的效果。
    @Override
    public void onProjectileSpawn(WeaponMaterial material, AbstractArrow arrow) {
        arrow.getPersistentData().putString(SHOT, family.trait);
    }

    @Override
    public void onThrowingProjectileSpawn(WeaponMaterial material, AbstractArrow arrow) {
        onProjectileSpawn(material, arrow);
    }

    @Override
    public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
        // 投掷附魔也能把近战武器变成投射物。本体在扣血之前调用此回调。
        if (projectile instanceof AbstractArrow arrow) onProjectileSpawn(material, arrow);
    }

    private static Family resolve(DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity attacker)) return null;
        if (source.getDirectEntity() instanceof AbstractArrow arrow) {
            String key = arrow.getPersistentData().getString(SHOT);
            for (Family family : FAMILIES) if (family.trait.equals(key)) return family;
        } else if (source.getDirectEntity() == attacker
                && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK))
                && attacker.getMainHandItem().getItem() instanceof IWeaponTraitContainer<?> weapon) {
            for (WeaponTrait trait : weapon.getAllWeaponTraits()) {
                if (trait instanceof MutantTrait mutant) return mutant.family;
            }
        }
        return null;
    }

    @Override
    public void onModifyAttributesMelee(ImmutableMultimap.Builder<Attribute, AttributeModifier> builder) {
        if (family == Family.LIMB) {
            builder.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(
                    UUID.fromString("152f0266-7855-4482-9df3-b49dfb5dbd68"), "spartanmutants.extension", 1, AttributeModifier.Operation.ADDITION));
        }
    }

    static void onUse(LivingEntityUseItemEvent.Start event) {
        if (Spartanmutants.stunned(event.getEntity())) event.setCanceled(true);
    }

    public static boolean piercesArmor(DamageSource source) {
        Family family = resolve(source);
        return family != null && family.bone();
    }

    // 在攻击入口拦截，以免被眩晕者的攻击仍然施加击退或触发无敌帧。
    static void onAttack(LivingAttackEvent event) {
        var target = event.getEntity();
        if (!(target.level() instanceof ServerLevel) || target instanceof ArmorStand || event.getAmount() <= 0) return;
        DamageSource source = event.getSource();
        if (source.getDirectEntity() instanceof LivingEntity attacker && Spartanmutants.stunned(attacker)
                && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK))) {
            event.setCanceled(true);
        }
    }

    static void beforeHit(LivingHurtEvent event) {
        var target = event.getEntity();
        if (!(target.level() instanceof ServerLevel) || target instanceof ArmorStand || event.getAmount() <= 0) return;
        DamageSource source = event.getSource();
        Family family = resolve(source);
        if (family == Family.ENDER && target.getHealth() <= target.getMaxHealth() * 0.5F) {
            event.setAmount(event.getAmount() * 1.25F);
        } else if (family == Family.CREEPER) {
            event.setAmount(event.getAmount() * 1.15F);
        }
    }

    static void afterHit(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (event.getAmount() <= 0 || !(target.level() instanceof ServerLevel level)
                || !(source.getEntity() instanceof LivingEntity attacker) || attacker == target
                || target instanceof ArmorStand) return;
        Family family = resolve(source);
        if (family == null || family == Family.LIMB) return;
        if (family == Family.SHOULDER) {
            target.addEffect(new MobEffectInstance(Spartanmutants.FRACTURE.get(), 100));
            return;
        }
        if (family == Family.PELVIS && !(source.getDirectEntity() instanceof AbstractArrow)) return;
        // 同一玩家的同系武器共用冷却，避免横扫和多重射击反复触发。
        String key = "spartanmutants:ready_" + family.trait;
        long now = level.getGameTime();
        var data = attacker.getPersistentData();
        if (data.getLong(key) > now) return;
        if (family == Family.ENDER) {
            // Forge 在实际扣血之前派发此事件，致命一击不应触发背后传送。
            if (target.getHealth() <= event.getAmount()) return;
            if (source.getDirectEntity() == attacker && attacker instanceof ServerPlayer player
                    && player.isShiftKeyDown() && blink(level, player, target)) data.putLong(key, now + 40);
            return;
        }
        if (family == Family.SKULL) {
            data.putLong(key, now + 10);
            if (attacker.getRandom().nextFloat() < 0.25F && target.addEffect(new MobEffectInstance(Spartanmutants.STUN.get(), 20))) {
                target.stopUsingItem();
                data.putLong(key, now + 60);
            }
            return;
        }
        data.putLong(key, now + (family == Family.RIB || family == Family.PELVIS ? 10 : 20));
        float damage = Math.min(12, event.getAmount());
        switch (family) {
            case RIB, PELVIS -> {
                Vec3 direction = source.getDirectEntity() instanceof AbstractArrow arrow
                        ? arrow.getDeltaMovement() : target.position().subtract(attacker.position());
                splash(level, attacker, target, family, damage * (family == Family.RIB ? 0.4F : 0.6F), direction.multiply(1, 0, 1).normalize());
            }
            case HULK -> {
                level.playSound(null, target.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 0.7F, 0.85F);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 0.15, target.getZ(), 1, 0, 0, 0, 0);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                splash(level, attacker, target, family, damage * 0.35F, Vec3.ZERO);
            }
            case CREEPER -> {
                level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.25F);
                level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY(0.5), target.getZ(), 1, 0, 0, 0, 0);
                splash(level, attacker, target, family, damage * 0.5F, Vec3.ZERO);
            }
        }
    }

    private static void splash(ServerLevel level, LivingEntity attacker, LivingEntity target, Family family,
                               float damage, Vec3 direction) {
        // 爆炸只创建伤害来源，不创建会处理方块、物品和火焰的世界爆炸。
        DamageSource source = family == Family.CREEPER ? level.damageSources().explosion(attacker, attacker)
                : level.damageSources().indirectMagic(attacker, attacker);
        int radius = family == Family.PELVIS ? 5 : 3;
        LivingEntity nearest = null;
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(radius))) {
            if (other == target || !canStrike(attacker, other) || other.distanceToSqr(target) > radius * radius
                    || !target.hasLineOfSight(other)) continue;
            Vec3 offset = other.position().subtract(target.position());
            if (family == Family.PELVIS) {
                if (nearest == null || other.distanceToSqr(target) < nearest.distanceToSqr(target)) nearest = other;
                continue;
            }
            if (family == Family.RIB) {
                if (offset.multiply(1, 0, 1).normalize().dot(direction) >= 0.707) {
                    BoneShard.launch(level, attacker, target, other, damage, false);
                }
                continue;
            }
            if (family == Family.HULK && Math.abs(offset.y) > 1.25) continue;
            if (!other.hurt(source, damage)) continue;
            if (family == Family.HULK) {
                other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                other.knockback(0.25, -offset.x, -offset.z);
            }
        }
        if (nearest != null) BoneShard.launch(level, attacker, target, nearest, damage, true);
    }

    static boolean canStrike(LivingEntity attacker, LivingEntity other) {
        return other != attacker && !(other instanceof ArmorStand) && other.isAlive() && !other.isSpectator()
                && !attacker.isAlliedTo(other) && !other.isAlliedTo(attacker) && attacker.canAttack(other)
                && (!(attacker instanceof Player player) || !(other instanceof Player victim) || player.canHarmPlayer(victim));
    }

    private static boolean blink(ServerLevel level, ServerPlayer player, LivingEntity target) {
        if (!target.isAlive() || player.isPassenger() || player.isVehicle() || !player.hasLineOfSight(target)
                || player.distanceToSqr(target) > 36) return false;
        Vec3 backward = target.getLookAngle().multiply(-1, 0, -1).normalize();
        if (backward.lengthSqr() < 0.9) return false;
        Vec3 goal = target.position().add(backward.scale(1.4 + target.getBbWidth() * 0.5));
        BlockPos feet = BlockPos.containing(goal);
        if (!level.isInWorldBounds(feet) || !level.hasChunkAt(feet) || player.distanceToSqr(goal) > 64) return false;
        BlockPos floor = feet.below();
        var support = level.getBlockState(floor);
        if (!support.isFaceSturdy(level, floor, Direction.UP) || support.is(Blocks.MAGMA_BLOCK)
                || !level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()) return false;
        Vec3 point = Vec3.atBottomCenterOf(feet);
        var box = player.getBoundingBox().move(point.subtract(player.position()));
        if (!level.getWorldBorder().isWithinBounds(box) || !level.noCollision(player, box)
                || level.containsAnyLiquid(box) || box.intersects(target.getBoundingBox())) return false;
        if (level.clip(new ClipContext(player.getEyePosition(), point.add(0, player.getEyeHeight(), 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) return false;
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY(0.5), player.getZ(), 5, 0.2, 0.4, 0.2, 0.02);
        player.teleportTo(point.x, point.y, point.z);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        level.playSound(null, feet, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 1.15F);
        return true;
    }
}
