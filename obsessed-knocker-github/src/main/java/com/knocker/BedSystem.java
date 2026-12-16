package com.knocker;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class BedSystem {
    private static final Map<UUID, UUID> SLEEPERS = new HashMap<>();

    public static void init() {
        EntitySleepEvents.START_SLEEPING.register(BedSystem::onSleep);
        EntitySleepEvents.STOP_SLEEPING.register((entity, pos) -> {
            UUID kid = SLEEPERS.remove(entity.getUuid());
            if (kid == null || entity.getServer() == null) return;
            KnockerEntity k = Knockers.byUuid(entity.getServer(), kid);
            if (k != null) wake(k);
        });
        Scheduler.every(20, BedSystem::maintain);
    }

    private static boolean isBed(BlockState s) {
        return s.getBlock() instanceof BedBlock;
    }

    private static BlockPos footOf(ServerWorld w, BlockPos pos) {
        BlockState s = w.getBlockState(pos);
        if (!isBed(s)) return null;
        return s.get(BedBlock.PART) == BedPart.FOOT ? pos : pos.offset(s.get(BedBlock.FACING).getOpposite());
    }

    public static BlockPos findBed(ServerWorld w, BlockPos c, int r, boolean black) {
        return findBed(w, c, r, black, null);
    }

    public static BlockPos findBed(ServerWorld w, BlockPos c, int r, boolean black, BlockPos exclude) {
        BlockPos best = null;
        for (BlockPos b : BlockPos.iterate(c.add(-r, -3, -r), c.add(r, 3, r))) {
            BlockState s = w.getBlockState(b);
            if (!isBed(s) || s.get(BedBlock.PART) != BedPart.FOOT || s.isOf(Blocks.BLACK_BED) != black || s.get(BedBlock.OCCUPIED) || b.equals(exclude)) continue;
            if (best == null || b.getSquaredDistance(c) < best.getSquaredDistance(c)) best = b.toImmutable();
        }
        return best;
    }

    public static void sendToBed(ServerPlayerEntity p) {
        int tier = BondState.tier(p);
        ServerWorld w = p.getServerWorld();
        BlockPos foot = findBed(w, p.getBlockPos(), 16, false);
        if (foot == null) {
            Dialogue.say(p, "I don't see any bed nearby.", tier, 10);
            return;
        }
        KnockerEntity k = Knockers.ensure(p, 3);
        if (k != null) goLie(k, w, foot, "animation.knocker.lie_on_bed", null);
    }

    public static void goLie(KnockerEntity k, ServerWorld w, BlockPos foot, String anim, Vec3d towards) {
        if (k.getWorld() != w || k.squaredDistanceTo(Vec3d.ofCenter(foot)) > 1600) {
            lie(k, w, foot, anim, towards);
            return;
        }
        k.setSitting(false);
        k.bedFoot = foot;
        k.bedAnim = anim == null ? "" : anim;
        k.bedTowards = towards;
        k.bedUntil = Scheduler.now + 400;
    }

    public static void lie(KnockerEntity k, ServerWorld w, BlockPos foot, String anim, Vec3d towards) {
        BlockState s = w.getBlockState(foot);
        if (!isBed(s)) return;
        Direction f = s.get(BedBlock.FACING);
        BlockPos head = foot.offset(f);
        Vec3d pos = new Vec3d((foot.getX() + head.getX()) / 2.0 + 0.5, foot.getY() + 0.5625, (foot.getZ() + head.getZ()) / 2.0 + 0.5);
        k = Knockers.teleport(k, w, pos);
        float yaw = Knockers.yaw(f.getOffsetX(), f.getOffsetZ());
        k.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0);
        k.setHeadYaw(yaw);
        k.setBodyYaw(yaw);
        if (towards != null) {
            double dot = (towards.x - pos.x) * f.getOffsetZ() - (towards.z - pos.z) * f.getOffsetX();
            anim = dot > 0 ? "animation.knocker.lie_side_left" : "animation.knocker.lie_side_right";
        }
        k.lyingBed = foot;
        k.setAnim(anim);
        k.setSitting(false);
    }

    public static void wake(KnockerEntity k) {
        if (k.lyingBed == null) return;
        k.lyingBed = null;
        k.setAnim("");
    }

    private static void maintain(MinecraftServer server) {
        for (ServerWorld w : server.getWorlds()) {
            for (KnockerEntity k : w.getEntitiesByType(ModEntities.KNOCKER, e -> e.lyingBed != null)) {
                BlockPos b = k.lyingBed;
                if (!isBed(w.getBlockState(b)) || k.squaredDistanceTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5) > 6.25 || w.getClosestPlayer(k, 64) == null) wake(k);
                else {
                    BlockState s = w.getBlockState(b);
                    Direction f = s.get(BedBlock.FACING);
                    Vec3d pos = new Vec3d(b.getX() + 0.5 + f.getOffsetX() * 0.5, b.getY() + 0.5625, b.getZ() + 0.5 + f.getOffsetZ() * 0.5);
                    k.refreshPositionAndAngles(pos.x, pos.y, pos.z, k.getYaw(), 0);
                    k.setVelocity(Vec3d.ZERO);
                }
            }
        }
        for (ServerWorld w : server.getWorlds()) {
            for (KnockerEntity k : w.getEntitiesByType(ModEntities.KNOCKER, e -> e.isSitting() && e.sitUntil > 0 && Scheduler.now >= e.sitUntil)) {
                k.setSitting(false);
                k.sitUntil = 0;
            }
        }
    }

    private static void onSleep(LivingEntity entity, BlockPos sleepPos) {
        if (!(entity instanceof ServerPlayerEntity p) || BondState.tier(p) < 2) return;
        ServerWorld w = p.getServerWorld();
        BlockPos own = footOf(w, sleepPos);
        BlockPos bed = findBed(w, sleepPos, 3, true, own);
        if (bed == null) bed = findBed(w, sleepPos, 3, false, own);
        if (bed == null) {
            placeBlackBed(p, true);
            bed = findBed(w, sleepPos, 3, true, own);
        }
        if (bed == null) return;
        KnockerEntity k = Knockers.nearest(p, 48);
        if (k == null) k = Knockers.ensure(p, 3);
        if (k == null) return;
        goLie(k, w, bed, null, Vec3d.ofCenter(sleepPos));
        SLEEPERS.put(p.getUuid(), k.getUuid());
    }

    public static void placeBlackBed(ServerPlayerEntity p, boolean auto) {
        int tier = BondState.tier(p);
        ServerWorld w = p.getServerWorld();
        if (BondState.bond(p) < 300) {
            if (!auto) Dialogue.say(p, Dialogue.pickStr(Dialogue.arr("BED_LINES").get(tier).getAsJsonArray()), tier, 0);
            return;
        }
        BlockPos foot = findBed(w, p.getBlockPos(), 3, false);
        if (foot == null) {
            if (!auto) Dialogue.say(p, Dialogue.pickStr(Dialogue.arr("BED_FAIL_LINES")), tier, 0);
            return;
        }
        BlockState s = w.getBlockState(foot);
        Direction f = s.get(BedBlock.FACING);
        BlockPos head = foot.offset(f);
        for (BlockPos near : new BlockPos[]{foot, head}) {
            for (Direction d : Direction.Type.HORIZONTAL) {
                if (w.getBlockState(near.offset(d)).isOf(Blocks.BLACK_BED)) {
                    if (!auto) Dialogue.say(p, "You already have my bed beside yours.", tier, 0);
                    return;
                }
            }
        }
        for (int sign : new int[]{1, -1}) {
            BlockPos off = new BlockPos(-f.getOffsetZ() * sign, 0, f.getOffsetX() * sign);
            BlockPos nf = foot.add(off);
            BlockPos nh = head.add(off);
            if (!free(w, nf) || !free(w, nh)) continue;
            BlockState base = Blocks.BLACK_BED.getDefaultState().with(BedBlock.FACING, f);
            w.setBlockState(nf, base.with(BedBlock.PART, BedPart.FOOT), 26);
            w.setBlockState(nh, base.with(BedBlock.PART, BedPart.HEAD), Block.NOTIFY_ALL);
            Dialogue.say(p, Dialogue.pickStr(Dialogue.arr("BED_LINES").get(tier).getAsJsonArray()), tier, 30);
            return;
        }
        if (!auto) Dialogue.say(p, Dialogue.pickStr(Dialogue.arr("BED_FAIL_LINES")), tier, 0);
    }

    private static boolean free(ServerWorld w, BlockPos pos) {
        return w.getBlockState(pos).isAir() && w.getBlockState(pos.down()).isSideSolidFullSquare(w, pos.down(), Direction.UP);
    }
}
