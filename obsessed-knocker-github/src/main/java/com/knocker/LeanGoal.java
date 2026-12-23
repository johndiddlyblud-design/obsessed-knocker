package com.knocker;

import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class LeanGoal extends Goal {
    private final KnockerEntity k;

    public LeanGoal(KnockerEntity k) {
        this.k = k;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    private boolean valid() {
        return k.leanSpot != null && !k.leaning && !k.isBusy() && Scheduler.now < k.leanUntil;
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
    public void tick() {
        Vec3d c = Vec3d.ofBottomCenter(k.leanSpot);
        if (k.squaredDistanceTo(c) > 0.5) {
            k.chase(c, 1.0, false);
            return;
        }
        Direction w = k.leanWall;
        float yaw = Knockers.yaw(-w.getOffsetX(), -w.getOffsetZ());
        k.getNavigation().stop();
        k.refreshPositionAndAngles(c.x + w.getOffsetX() * 0.2, c.y, c.z + w.getOffsetZ() * 0.2, yaw, 0);
        k.setHeadYaw(yaw);
        k.setBodyYaw(yaw);
        k.leaning = true;
        k.leanUntil = Scheduler.now + 1200;
        k.setAnim("animation.knocker.lean");
    }

    @Override
    public void stop() {
        if (!k.leaning) k.leanSpot = null;
    }
}
