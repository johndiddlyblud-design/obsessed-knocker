package com.knocker;

import com.knocker.mixin.MobEntityAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.HostileEntity;

public class KnockerTargeting {
    public static void init() {
        ServerEntityEvents.ENTITY_LOAD.register((e, w) -> {
            if (!(e instanceof HostileEntity h) || e instanceof Angerable) return;
            GoalSelector sel = ((MobEntityAccessor) h).knocker$targets();
            for (PrioritizedGoal g : sel.getGoals()) if (g.getGoal() instanceof KnockerTargetGoal) return;
            sel.add(2, new KnockerTargetGoal(h));
        });
    }
}
