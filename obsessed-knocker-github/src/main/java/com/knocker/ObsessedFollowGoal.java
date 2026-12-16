package com.knocker;

import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public class ObsessedFollowGoal extends Goal {
    private final KnockerEntity k;
    private ServerPlayerEntity target;

    public ObsessedFollowGoal(KnockerEntity k) {
        this.k = k;
        setControls(EnumSet.of(Control.MOVE));
    }

    private boolean valid(PlayerEntity pl) {
        return pl instanceof ServerPlayerEntity p && p.isAlive() && !k.isBusy() && BondState.bond(p) >= 400 && !BondState.has(p, "k_nofollow");
    }

    @Override
    public boolean canStart() {
        PlayerEntity pl = k.getWorld().getClosestPlayer(k, 48);
        if (!valid(pl) || k.distanceTo(pl) < 5) return false;
        target = (ServerPlayerEntity) pl;
        return true;
    }

    @Override
    public boolean shouldContinue() {
        return valid(target) && k.distanceTo(target) > 3;
    }

    @Override
    public void tick() {
        k.getLookControl().lookAt(target);
        k.chase(target.getPos(), 1.15, k.distanceTo(target) > 9 || target.isSprinting());
    }

    @Override
    public void stop() {
        k.getNavigation().stop();
    }
}
