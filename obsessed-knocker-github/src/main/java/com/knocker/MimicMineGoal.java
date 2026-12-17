package com.knocker;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class MimicMineGoal extends Goal {
    private final KnockerEntity k;
    private int progress;
    private int total;
    private long deliverStart;
    private static final String MINE = "animation.knocker.mine";

    public MimicMineGoal(KnockerEntity k) {
        this.k = k;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    private boolean mining() {
        return k.mineTarget != null && Scheduler.now < k.mineGiveUp;
    }

    private boolean valid() {
        return !k.isBusy() && k.mimicTarget == null && (mining() || (k.mineTarget == null && !k.drops.isEmpty()));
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
        progress = 0;
        total = 0;
        deliverStart = 0;
    }

    @Override
    public void stop() {
        if (k.mineTarget != null) k.getWorld().setBlockBreakingInfo(k.getId(), k.mineTarget, -1);
        clearMine();
        k.mineTarget = null;
        k.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (mining()) mine();
        else deliver();
    }

    private void clearMine() {
        if (k.getAnim().equals(MINE)) k.setAnim("");
    }

    private void mine() {
        World w = k.getWorld();
        BlockPos pos = k.mineTarget;
        BlockState s = w.getBlockState(pos);
        if (s.isAir() || s.getHardness(w, pos) < 0) {
            k.mineGiveUp = 0;
            return;
        }
        Vec3d center = Vec3d.ofCenter(pos);
        k.getLookControl().lookAt(center);
        if (k.getEyePos().squaredDistanceTo(center) > 16) {
            clearMine();
            progress = 0;
            k.chase(new Vec3d(center.x, pos.getY(), center.z), 1.15, false);
            return;
        }
        k.getNavigation().stop();
        boolean useTool = !k.tool.isEmpty() && (s.isToolRequired() ? k.tool.isSuitableFor(s) : k.tool.getMiningSpeedMultiplier(s) > 1f);
        ItemStack held = useTool ? k.tool : ItemStack.EMPTY;
        if (k.getMainHandStack() != held) k.equipStack(EquipmentSlot.MAINHAND, held);
        if (!k.getAnim().equals(MINE)) k.setAnim(MINE);
        if (total == 0) {
            float speed = held.getMiningSpeedMultiplier(s);
            boolean suitable = !s.isToolRequired() || held.isSuitableFor(s);
            total = Math.max(4, Math.min(200, (int) Math.ceil(1 / (speed / s.getHardness(w, pos) / (suitable ? 30f : 100f)))));
        }
        progress++;
        if (progress % 6 == 1) {
            k.swingHand(Hand.MAIN_HAND);
            w.playSound(null, pos, s.getSoundGroup().getHitSound(), SoundCategory.BLOCKS, 0.5f, 0.8f);
        }
        w.setBlockBreakingInfo(k.getId(), pos, Math.min(9, progress * 10 / total));
        if (progress >= total) {
            w.setBlockBreakingInfo(k.getId(), pos, -1);
            List<ItemStack> loot = Block.getDroppedStacks(s, (ServerWorld) w, pos, w.getBlockEntity(pos), k, held);
            w.breakBlock(pos, false, k);
            k.drops.addAll(loot);
            k.wearHeld();
            clearMine();
            k.mineTarget = null;
        }
    }

    private void deliver() {
        World w = k.getWorld();
        ServerPlayerEntity p = k.mineOwner == null || k.getServer() == null ? null : k.getServer().getPlayerManager().getPlayer(k.mineOwner);
        clearMine();
        if (deliverStart == 0) deliverStart = Scheduler.now;
        boolean there = p != null && p.getWorld() == w;
        if (there) {
            k.getLookControl().lookAt(p);
            if (k.distanceTo(p) > 4.5 && Scheduler.now - deliverStart < 300) {
                k.chase(p.getPos(), 1.2, k.distanceTo(p) > 8);
                return;
            }
            if (Scheduler.now - k.lastBreak < 40) {
                k.getNavigation().stop();
                deliverStart = Scheduler.now;
                return;
            }
        }
        k.getNavigation().stop();
        k.swingHand(Hand.MAIN_HAND);
        Vec3d from = new Vec3d(k.getX(), k.getEyeY() - 0.3, k.getZ());
        Vec3d dir = there ? p.getPos().add(0, p.getHeight() * 0.6, 0).subtract(from).normalize() : Vec3d.ZERO;
        for (ItemStack stack : k.drops) {
            ItemEntity item = new ItemEntity(w, from.x, from.y, from.z, stack);
            item.setVelocity(dir.multiply(0.25).add(0, 0.12, 0));
            item.setPickupDelay(15);
            w.spawnEntity(item);
        }
        k.drops.clear();
        if (there) Dialogue.say(p, "Here", BondState.tier(p), 0);
        deliverStart = 0;
    }
}
