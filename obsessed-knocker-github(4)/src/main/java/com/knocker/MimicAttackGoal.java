package com.knocker;

import java.util.EnumSet;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;

public class MimicAttackGoal extends Goal {
    private final KnockerEntity k;
    private boolean jumper = true;
    private long cooldown;

    public MimicAttackGoal(KnockerEntity k) {
        this.k = k;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP));
    }

    private boolean valid() {
        LivingEntity t = k.mimicTarget;
        return t != null && t.isAlive() && k.mimicUntil > Scheduler.now && !k.isBusy() && t.getWorld() == k.getWorld();
    }

    @Override
    public boolean canStart() {
        return valid();
    }

    @Override
    public boolean shouldContinue() {
        return valid();
    }

    @Override
    public void start() {
        k.holdWeapon();
    }

    @Override
    public void stop() {
        k.getNavigation().stop();
        k.mimicTarget = null;
    }

    @Override
    public void tick() {
        LivingEntity t = k.mimicTarget;
        k.getLookControl().lookAt(t, 30, 30);
        double d = k.distanceTo(t);
        if (d > 2.6) k.chase(t.getPos(), 1.3, d > 4);
        else k.getNavigation().stop();
        if (Scheduler.now < cooldown) return;
        if (jumper) {
            if (k.isOnGround() && d <= 4.0) k.getJumpControl().setActive();
            else if (!k.isOnGround() && k.getVelocity().y < 0 && d <= 3.2) hit(t, true);
        } else if (d <= 2.6) {
            hit(t, false);
        }
    }

    private void hit(LivingEntity t, boolean crit) {
        cooldown = Scheduler.now + 12;
        jumper = Dialogue.RNG.nextDouble() < 0.8;
        k.swingHand(Hand.MAIN_HAND);
        if (!crit) {
            k.tryAttack(t);
            k.wearHeld();
            return;
        }
        float dmg = (float) k.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE) * 1.5f;
        t.damage(k.getDamageSources().mobAttack(k), dmg);
        k.wearHeld();
        t.takeKnockback(0.4, k.getX() - t.getX(), k.getZ() - t.getZ());
        ((ServerWorld) k.getWorld()).spawnParticles(ParticleTypes.CRIT, t.getX(), t.getBodyY(0.5), t.getZ(), 10, 0.3, 0.3, 0.3, 0.1);
        k.getWorld().playSound(null, t.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.NEUTRAL, 1f, 1f);
    }
}
