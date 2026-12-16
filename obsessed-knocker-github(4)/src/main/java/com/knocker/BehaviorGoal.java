package com.knocker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;

public class BehaviorGoal extends Goal {
    private static final String KNOCK = "animation.knocker.knock";
    private static final String CHEST = "animation.knocker.chest";
    private final KnockerEntity k;
    private int phase;
    private long phaseAt;
    private long cooldown;
    private int count;
    private boolean window;
    private boolean crawled;
    private BlockPos target;
    private BlockPos stand;

    public BehaviorGoal(KnockerEntity k) {
        this.k = k;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    private ServerPlayerEntity player() {
        return k.modePlayer == null || k.getServer() == null ? null : k.getServer().getPlayerManager().getPlayer(k.modePlayer);
    }

    private boolean valid() {
        return !k.mode.isEmpty() && !k.isBusy() && Scheduler.now < k.modeUntil;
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
        phase = 0;
        phaseAt = Scheduler.now;
        cooldown = 0;
        count = 0;
        window = false;
        crawled = false;
        target = null;
        stand = null;
        ServerPlayerEntity p = player();
        if (p == null) {
            k.mode = "";
            return;
        }
        if (k.mode.equals("rush")) {
            k.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            if (Dialogue.RNG.nextInt(8) == 0) {
                Vec3d front = p.getPos().add(p.getRotationVec(1f).multiply(1, 0, 1).normalize().multiply(1.5));
                k.requestTeleport(front.x, p.getY(), front.z);
                k.getWorld().playSound(null, p.getBlockPos(), ModSounds.SCARY_KNOCKER_SCARE, SoundCategory.HOSTILE, 1f, 1f);
            }
            Behaviors.line(p, "rush");
        } else if (k.mode.equals("burn")) {
            k.getWorld().playSound(null, k.getBlockPos(), ModSounds.SCARY_KNOCKER_SCARE, SoundCategory.HOSTILE, 1f, 0.444f);
            Behaviors.line(p, "burn");
        }
    }

    @Override
    public void stop() {
        k.getNavigation().stop();
        if (crawled && k.stateUntil == 0) k.setState(0);
        if (k.mode.equals("burn") && Dialogue.RNG.nextInt(6) == 0) {
            k.setState(1);
            k.stateUntil = Scheduler.now + 200;
        }
        if (k.getAnim().equals(KNOCK) || k.getAnim().equals(CHEST)) k.setAnim("");
        k.mode = "";
        k.holdTool();
    }

    @Override
    public void tick() {
        ServerPlayerEntity p = player();
        if (p == null) {
            k.mode = "";
            return;
        }
        switch (k.mode) {
            case "stalk" -> stalk(p);
            case "rush" -> rush(p);
            case "steal" -> steal(p);
            case "burn" -> burn();
            default -> k.mode = "";
        }
    }

    private void go(BlockPos b, double speed) {
        k.chase(new Vec3d(b.getX() + 0.5, b.getY(), b.getZ() + 0.5), speed, speed > 1.4);
    }

    private boolean near(BlockPos b) {
        return k.squaredDistanceTo(Vec3d.ofCenter(b)) <= 6.25;
    }

    private void knock(World w, BlockPos at, SoundEvent s, float vol) {
        w.playSound(null, at, s, SoundCategory.HOSTILE, vol, 1f);
        k.setAnim(KNOCK);
        Scheduler.later(40, () -> {
            if (k.getAnim().equals(KNOCK)) k.setAnim("");
        });
    }

    private void stalk(ServerPlayerEntity p) {
        World w = k.getWorld();
        if (target == null) {
            List<BlockPos> c = new ArrayList<>();
            BlockPos o = p.getBlockPos();
            for (BlockPos b : BlockPos.iterate(o.add(-24, -4, -24), o.add(24, 6, 24))) {
                BlockState s = w.getBlockState(b);
                if (Behaviors.isDoor(s) || Behaviors.isWindow(s)) c.add(b.toImmutable());
                if (c.size() >= 200) break;
            }
            Collections.shuffle(c, Dialogue.RNG);
            for (BlockPos b : c) {
                BlockPos s = Behaviors.stand(w, b);
                if (s == null) continue;
                target = b;
                stand = s;
                window = Behaviors.isWindow(w.getBlockState(b));
                break;
            }
            if (target == null) {
                k.mode = "";
                return;
            }
            if (window) {
                k.setState(2);
                crawled = true;
            }
        }
        k.getLookControl().lookAt(Vec3d.ofCenter(target));
        if (phase == 0) {
            if (!near(stand)) {
                go(stand, window ? 1.5 : 1.0);
                return;
            }
            phase = 1;
            phaseAt = Scheduler.now;
            k.getNavigation().stop();
            if (window) knock(w, target, ModSounds.SCARY_SOUNDWINDOW_SAY, 0.666f);
            else knock(w, target, ModSounds.SCARY_SOUNDDOOR_SAY, 2.66f);
        } else if (Scheduler.now - phaseAt >= 150) {
            if (p.squaredDistanceTo(k) < 2304) BondState.add(p, 1);
            k.mode = "";
        }
    }

    private void rush(ServerPlayerEntity p) {
        if (!p.isAlive() || p.isSpectator() || p.isCreative() || BondState.has(p, "k_pacifist") || BondState.tier(p) >= 2) {
            k.mode = "";
            return;
        }
        k.getLookControl().lookAt(p);
        if (k.distanceTo(p) > 1.9) {
            k.chase(p.getPos(), 1.45, true);
            return;
        }
        k.getNavigation().stop();
        if (Scheduler.now < cooldown || Cutscenes.busy(p)) return;
        cooldown = Scheduler.now + 20;
        k.swingHand(Hand.MAIN_HAND);
        p.damage(k.getDamageSources().mobAttack(k), 5f);
        p.takeKnockback(0.5, k.getX() - p.getX(), k.getZ() - p.getZ());
    }

    private Inventory inv(World w, BlockPos b) {
        BlockState s = w.getBlockState(b);
        return s.getBlock() instanceof ChestBlock cb ? ChestBlock.getInventory(cb, s, w, b, true) : null;
    }

    private void steal(ServerPlayerEntity p) {
        World w = k.getWorld();
        if (target == null) {
            List<BlockPos> c = new ArrayList<>();
            BlockPos o = k.getBlockPos();
            for (BlockPos b : BlockPos.iterate(o.add(-24, -8, -24), o.add(24, 8, 24))) {
                if (w.getBlockState(b).isOf(Blocks.CHEST)) c.add(b.toImmutable());
                if (c.size() >= 60) break;
            }
            Collections.shuffle(c, Dialogue.RNG);
            for (BlockPos b : c) {
                Inventory inv = inv(w, b);
                BlockPos s = Behaviors.stand(w, b);
                if (inv == null || inv.isEmpty() || s == null) continue;
                target = b;
                stand = s;
                break;
            }
            if (target == null) {
                k.mode = "";
                return;
            }
        }
        k.getLookControl().lookAt(Vec3d.ofCenter(target));
        if (phase == 0) {
            if (!near(stand)) {
                go(stand, 1.11);
                return;
            }
            phase = 1;
            phaseAt = Scheduler.now;
            k.getNavigation().stop();
            w.playSound(null, target, SoundEvents.BLOCK_CHEST_OPEN, SoundCategory.BLOCKS, 1.25f, 1f);
            w.addSyncedBlockEvent(target, Blocks.CHEST, 1, 1);
            k.setAnim(CHEST);
            Behaviors.line(p, "steal");
        } else if (phase == 1) {
            if (Scheduler.now - phaseAt < 50) return;
            Inventory inv = inv(w, target);
            if (inv != null) {
                List<Integer> slots = new ArrayList<>();
                for (int i = 0; i < inv.size(); i++) if (!inv.getStack(i).isEmpty()) slots.add(i);
                Collections.shuffle(slots, Dialogue.RNG);
                int n = 1 + Dialogue.RNG.nextInt(6);
                for (int i = 0; i < Math.min(n, slots.size()); i++) {
                    ItemStack s = inv.getStack(slots.get(i));
                    k.stolen.add(s.split(Math.min(16, s.getCount())));
                }
                inv.markDirty();
            }
            w.playSound(null, target, SoundEvents.BLOCK_CHEST_CLOSE, SoundCategory.BLOCKS, 1f, 1f);
            w.addSyncedBlockEvent(target, Blocks.CHEST, 1, 0);
            k.setAnim("");
            phase = 2;
            phaseAt = Scheduler.now;
            Vec3d away = k.getPos().subtract(Vec3d.ofCenter(target)).multiply(1, 0, 1);
            away = away.lengthSquared() < 0.01 ? new Vec3d(1, 0, 0) : away.normalize().multiply(16);
            k.getNavigation().startMovingTo(k.getX() + away.x, k.getY(), k.getZ() + away.z, 1.4);
        } else if (Scheduler.now - phaseAt >= 80) {
            k.mode = "";
        }
    }

    private boolean pickBurn(World w) {
        List<BlockPos> c = new ArrayList<>();
        BlockPos o = k.getBlockPos();
        for (BlockPos b : BlockPos.iterate(o.add(-12, -3, -12), o.add(12, 3, 12))) {
            BlockState s = w.getBlockState(b);
            if (s.isIn(BlockTags.LOGS) || s.isIn(BlockTags.LEAVES) || s.isOf(Blocks.CHEST) || s.isOf(Blocks.GRASS)) c.add(b.toImmutable());
            if (c.size() >= 80) break;
        }
        Collections.shuffle(c, Dialogue.RNG);
        for (BlockPos b : c) {
            BlockPos s = Behaviors.stand(w, b);
            if (s == null) continue;
            target = b;
            stand = s;
            return true;
        }
        return false;
    }

    private void burn() {
        World w = k.getWorld();
        if (phase == 1) {
            if (Scheduler.now - phaseAt >= 25) {
                target = null;
                phase = 0;
            }
            return;
        }
        if (target == null && (count >= 5 || !pickBurn(w))) {
            k.mode = "";
            return;
        }
        k.getLookControl().lookAt(Vec3d.ofCenter(target));
        if (!near(stand)) {
            go(stand, 1.75);
            return;
        }
        k.getNavigation().stop();
        k.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.FLINT_AND_STEEL));
        w.playSound(null, target, SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.HOSTILE, 1f, 1f);
        k.setAnim(KNOCK);
        Scheduler.later(40, () -> {
            if (k.getAnim().equals(KNOCK)) k.setAnim("");
        });
        if (w.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) {
            for (Direction d : Direction.values()) {
                BlockPos n = target.offset(d);
                BlockState fire = AbstractFireBlock.getState(w, n);
                if (w.getBlockState(n).isAir() && fire.canPlaceAt(w, n)) {
                    w.setBlockState(n, fire, 3);
                    break;
                }
            }
        }
        count++;
        phase = 1;
        phaseAt = Scheduler.now;
    }
}
