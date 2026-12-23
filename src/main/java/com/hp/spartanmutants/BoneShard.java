package com.hp.spartanmutants;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

// 复用原版投掷物的同步和碰撞。追击弹不携带可回收的弹药，也不继承原弹的触发标记。
final class BoneShard extends Snowball {
    private final LivingEntity target;
    private final float damage;

    private BoneShard(ServerLevel level, LivingEntity attacker, LivingEntity target, float damage) {
        super(level, attacker, new ItemStack(Items.BONE));
        this.target = target;
        this.damage = damage;
    }

    static void launch(ServerLevel level, LivingEntity attacker, LivingEntity origin, LivingEntity target,
                       float damage, boolean bounce) {
        BoneShard shard = new BoneShard(level, attacker, target, damage);
        shard.setItem(new ItemStack(bounce ? Items.BONE : Items.BONE_MEAL));
        Vec3 start = origin.getBoundingBox().getCenter();
        Vec3 aim = target.getBoundingBox().getCenter().subtract(start);
        shard.setPos(start.x, start.y, start.z);
        shard.setNoGravity(true);
        shard.shoot(aim.x, aim.y, aim.z, 1.6F, 0);
        level.addFreshEntity(shard);
    }

    @Override protected boolean canHitEntity(Entity other) { return other == target && super.canHitEntity(other); }
    @Override public boolean shouldBeSaved() { return false; }

    @Override
    protected void onHit(HitResult hit) {
        if (hit instanceof EntityHitResult contact && contact.getEntity() == target
                && getOwner() instanceof LivingEntity owner && MutantTrait.canStrike(owner, target)) {
            target.hurtServer((ServerLevel) level(), level().damageSources().thrown(this, owner), damage);
        }
        level().broadcastEntityEvent(this, (byte) 3);
        discard();
    }

    @Override
    public void tick() {
        if (tickCount >= 6 || !target.isAlive()) {
            discard();
            return;
        }
        super.tick();
    }
}
