package com.knocker;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.player.PlayerEntity;

public class LoveEffect extends StatusEffect {
    public LoveEffect() {
        super(StatusEffectCategory.BENEFICIAL, 0xFF69B4);
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (entity instanceof PlayerEntity p) p.getHungerManager().setExhaustion(0);
    }
}
