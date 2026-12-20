package com.knocker;

import java.util.EnumSet;
import net.minecraft.block.BedBlock;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public class GoToBedGoal extends Goal {
    private final KnockerEntity k;

    public GoToBedGoal(KnockerEntity k) {
        this.k = k;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    private boolean valid() {
        return k.bedFoot != null && !k.isLocked() && k.lyingBed == null && Scheduler.now < k.bedUntil && k.getWorld().getBlockState(k.bedFoot).getBlock() instanceof BedBlock;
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
        Vec3d c = Vec3d.ofCenter(k.bedFoot);
        if (k.squaredDistanceTo(c) > 6.25) {
            k.chase(c, 1.1, k.squaredDistanceTo(c) > 144);
            return;
        }
        k.getNavigation().stop();
        finish();
    }

    @Override
    public void stop() {
        if (k.bedFoot != null && (Scheduler.now >= k.bedUntil || !(k.getWorld().getBlockState(k.bedFoot).getBlock() instanceof BedBlock))) {
            if (k.getWorld().getBlockState(k.bedFoot).getBlock() instanceof BedBlock) finish();
            else k.bedFoot = null;
        }
    }

    private void finish() {
        BedSystem.lie(k, (ServerWorld) k.getWorld(), k.bedFoot, k.bedAnim.isEmpty() ? null : k.bedAnim, k.bedTowards);
        k.bedFoot = null;
    }
}
