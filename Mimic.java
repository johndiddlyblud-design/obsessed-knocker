package com.knocker;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class Mimic {
    public static void init() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity p)) return;
            KnockerEntity k = Knockers.nearest(p, 32);
            if (k != null) k.lastBreak = Scheduler.now;
            if (k == null || k.isBusy() || k.mineTarget != null || k.mimicTarget != null) return;
            BlockPos target = find(world, pos, state);
            if (target == null) return;
            k.mineOwner = p.getUuid();
            k.mineTarget = target;
            k.mineGiveUp = Scheduler.now + 200;
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity p) || !(entity instanceof LivingEntity le)) return ActionResult.PASS;
            if (entity instanceof KnockerEntity || entity instanceof PetRockEntity) return ActionResult.PASS;
            KnockerEntity k = Knockers.nearest(p, 32);
            if (k == null || k.isBusy()) return ActionResult.PASS;
            k.mimicTarget = le;
            k.mimicUntil = Scheduler.now + 160;
            return ActionResult.PASS;
        });
    }

    private static BlockPos find(World w, BlockPos origin, BlockState state) {
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos b : BlockPos.iterate(origin.add(-4, -4, -4), origin.add(4, 4, 4))) {
            if (b.equals(origin)) continue;
            BlockState s = w.getBlockState(b);
            if (!s.isOf(state.getBlock()) || s.getHardness(w, b) < 0 || w.getBlockEntity(b) != null) continue;
            double d = b.getSquaredDistance(origin);
            if (d < bd) {
                bd = d;
                best = b.toImmutable();
            }
        }
        return best;
    }
}
