package com.knocker;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.block.AbstractGlassBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class Behaviors {
    private static class Crouch {
        boolean last;
        final List<Long> toggles = new ArrayList<>();
        long until;
        boolean on;
    }

    private static final Map<UUID, Crouch> CROUCH = new HashMap<>();

    private static class Idle {
        Vec3d at;
        long since;
    }

    private static final Map<UUID, Idle> IDLE = new HashMap<>();

    private static void idle(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            Idle i = IDLE.computeIfAbsent(p.getUuid(), id -> new Idle());
            if (i.at == null || p.getPos().squaredDistanceTo(i.at) > 4) {
                i.at = p.getPos();
                i.since = Scheduler.now;
                continue;
            }
            if (Scheduler.now - i.since < 200 || Cutscenes.busy(p)) continue;
            KnockerEntity k = Knockers.nearest(p, 20);
            if (k == null || k.isBusy() || !k.mode.isEmpty() || k.leanSpot != null) continue;
            if (startLean(k)) i.since = Scheduler.now + 1200;
        }
    }

    private static boolean startLean(KnockerEntity k) {
        World w = k.getWorld();
        BlockPos o = k.getBlockPos();
        BlockPos best = null;
        Direction bestWall = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos s : BlockPos.iterate(o.add(-6, -1, -6), o.add(6, 1, 6))) {
            if (!free(w, s)) continue;
            for (Direction d : Direction.Type.HORIZONTAL) {
                BlockPos wl = s.offset(d);
                if (!w.getBlockState(wl).isSideSolidFullSquare(w, wl, d.getOpposite()) || !w.getBlockState(wl.up()).isSideSolidFullSquare(w, wl.up(), d.getOpposite())) continue;
                double dist = s.getSquaredDistance(o);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = s.toImmutable();
                    bestWall = d;
                }
            }
        }
        if (best == null) return false;
        k.leanSpot = best;
        k.leanWall = bestWall;
        k.leanUntil = Scheduler.now + 300;
        return true;
    }

    public static void init() {
        Scheduler.every(20, Behaviors::idle);
        Scheduler.every(40, Behaviors::direct);
        Scheduler.every(1, Behaviors::crouch);
        Scheduler.every(20, Behaviors::returnStolen);
    }

    public static boolean start(KnockerEntity k, ServerPlayerEntity p, String mode) {
        if (mode.equals("rush") && BondState.has(p, "k_pacifist")) return false;
        k.mode = mode;
        k.modePlayer = p.getUuid();
        k.modeUntil = Scheduler.now + switch (mode) {
            case "stalk" -> 900;
            case "rush" -> 400;
            case "steal" -> 600;
            default -> 700;
        };
        k.nextMode = Scheduler.now + Config.hauntGap();
        return true;
    }

    private static void direct(MinecraftServer server) {
        if (!Config.hauntAuto()) return;
        String[] names = {"stalk", "steal", "burn", "rush"};
        for (ServerWorld w : server.getWorlds()) {
            if (!w.isNight()) continue;
            for (KnockerEntity k : w.getEntitiesByType(ModEntities.KNOCKER, e -> e.mode.isEmpty() && !e.isBusy() && Scheduler.now >= e.nextMode)) {
                if (Dialogue.RNG.nextDouble() > 0.25) continue;
                if (!(w.getClosestPlayer(k, 64) instanceof ServerPlayerEntity p) || p.isSpectator()) continue;
                int tier = BondState.tier(p);
                double[] weights = tier == 0 ? new double[]{4, 2, 2, 1} : tier == 1 ? new double[]{4, 2, 1, 0.5} : new double[]{2, 0, 0, 0};
                double r = Dialogue.RNG.nextDouble() * (weights[0] + weights[1] + weights[2] + weights[3]);
                int i = 0;
                while (i < 3 && r >= weights[i]) r -= weights[i++];
                if (!start(k, p, names[i])) k.nextMode = Scheduler.now + 300;
            }
        }
    }

    private static void crouch(MinecraftServer server) {
        long now = Scheduler.now;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            Crouch c = CROUCH.computeIfAbsent(p.getUuid(), id -> new Crouch());
            boolean sn = p.isSneaking();
            if (sn != c.last) {
                c.last = sn;
                c.toggles.add(now);
            }
            c.toggles.removeIf(t -> now - t > 80);
            if (c.toggles.size() >= 4) c.until = now + 100;
            KnockerEntity k = BondState.bond(p) >= 100 && now < c.until ? Knockers.nearest(p, 20) : null;
            if (k != null && !k.isBusy() && k.mode.isEmpty()) {
                c.on = true;
                if (k.getState() != (sn ? 1 : 0)) {
                    k.setState(sn ? 1 : 0);
                    k.stateUntil = 0;
                }
            } else if (c.on) {
                c.on = false;
                KnockerEntity n = Knockers.nearest(p, 20);
                if (n != null && n.getState() == 1 && n.stateUntil == 0) n.setState(0);
            }
        }
    }

    private static void returnStolen(MinecraftServer server) {
        for (ServerWorld w : server.getWorlds()) {
            for (KnockerEntity k : w.getEntitiesByType(ModEntities.KNOCKER, e -> !e.stolen.isEmpty() && e.mode.isEmpty())) {
                if (!(w.getClosestPlayer(k, 16) instanceof ServerPlayerEntity p) || BondState.tier(p) < 2) continue;
                k.drops.addAll(k.stolen);
                k.stolen.clear();
                k.mineOwner = p.getUuid();
            }
        }
    }

    public static boolean isDoor(BlockState s) {
        return s.getBlock() instanceof DoorBlock && !s.isOf(Blocks.IRON_DOOR) && s.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
    }

    public static boolean isWindow(BlockState s) {
        return s.getBlock() instanceof AbstractGlassBlock || (s.getBlock() instanceof PaneBlock && !s.isOf(Blocks.IRON_BARS));
    }

    private static boolean free(World w, BlockPos b) {
        return w.getBlockState(b).getCollisionShape(w, b).isEmpty() && w.getBlockState(b.up()).getCollisionShape(w, b.up()).isEmpty() && !w.getBlockState(b.down()).getCollisionShape(w, b.down()).isEmpty();
    }

    public static BlockPos stand(World w, BlockPos t) {
        for (Direction d : Direction.Type.HORIZONTAL) {
            BlockPos n = t.offset(d);
            if (free(w, n)) return n;
            if (free(w, n.down())) return n.down();
        }
        return null;
    }

    public static void line(ServerPlayerEntity p, String mode) {
        int tier = BondState.tier(p);
        JsonObject b = Dialogue.obj("BEH");
        List<JsonElement> pool = new ArrayList<>();
        switch (mode) {
            case "rush" -> {
                JsonObject r = b.getAsJsonObject("rush");
                r.getAsJsonArray("all").forEach(pool::add);
                if (tier >= 2) r.getAsJsonArray(String.valueOf(tier)).forEach(pool::add);
            }
            case "steal" -> b.getAsJsonArray("thief").get(tier).getAsJsonArray().forEach(pool::add);
            case "burn" -> b.getAsJsonArray("pyro").forEach(pool::add);
            default -> {
            }
        }
        if (!pool.isEmpty()) Dialogue.say(p, pool.get(Dialogue.RNG.nextInt(pool.size())).getAsString(), tier, 0);
    }
}
