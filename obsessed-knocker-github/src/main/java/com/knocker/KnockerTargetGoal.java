package com.knocker;

import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.mob.MobEntity;

public class KnockerTargetGoal extends ActiveTargetGoal<KnockerEntity> {
    public KnockerTargetGoal(MobEntity mob) {
        super(mob, KnockerEntity.class, true);
    }
}
