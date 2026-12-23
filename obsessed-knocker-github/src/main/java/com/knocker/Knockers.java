package com.knocker;

import net.fabricmc.fabric.api.dimension.v1.FabricDimensions;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.TeleportTarget;

public class Knockers {
    public static KnockerEntity nearest(ServerPlayerEntity p, double r) {
        KnockerEntity best = null;
        for (KnockerEntity k : p.getServerWorld().getEntitiesByType(ModEntities.KNOCKER, p.getBoundingBox().expand(r), e -> e.isAlive())) {
            if (best == null || k.squaredDistanceTo(p) < best.squaredDistanceTo(p)) best = k;
        }
        return best != null && best.distanceTo(p) <= r ? best : null;
    }

    public static KnockerEntity any(MinecraftServer server) {
        for (ServerWorld w : server.getWorlds()) {
            for (KnockerEntity k : w.getEntitiesByType(ModEntities.KNOCKER, e -> e.isAlive())) return k;
        }
        return null;
    }

    public static int[] sleepCount(java.util.List<ServerPlayerEntity> players) {
        int total = 0;
        int asleep = 0;
        for (KnockerEntity k : players.get(0).getServerWorld().getEntitiesByType(ModEntities.KNOCKER, e -> e.isAlive())) {
            boolean near = false;
            for (ServerPlayerEntity p : players) {
                if (!p.isSpectator() && p.squaredDistanceTo(k) < 4096 && BondState.tier(p) >= 2) near = true;
            }
            if (!near) continue;
            total++;
            if (k.lyingBed != null) asleep++;
        }
        return new int[]{total, asleep};
    }

    public static KnockerEntity byUuid(MinecraftServer server, java.util.UUID id) {
        for (ServerWorld w : server.getWorlds()) {
            if (w.getEntity(id) instanceof KnockerEntity k) return k;
        }
        return null;
    }

    public static KnockerEntity ensure(ServerPlayerEntity p, int offset) {
        ServerWorld w = p.getServerWorld();
        Vec3d pos = new Vec3d(Math.round(p.getX()) + offset, Math.round(p.getY()), Math.round(p.getZ()) + offset);
        KnockerEntity k = any(p.server);
        if (k == null) return ModEntities.KNOCKER.spawn(w, BlockPos.ofFloored(pos), SpawnReason.COMMAND);
        teleport(k, w, pos);
        return k;
    }

    public static KnockerEntity teleport(KnockerEntity k, ServerWorld w, Vec3d pos) {
        if (k.getWorld() != w) {
            KnockerEntity moved = FabricDimensions.teleport(k, w, new TeleportTarget(pos, Vec3d.ZERO, k.getYaw(), 0));
            return moved == null ? k : moved;
        }
        k.requestTeleport(pos.x, pos.y, pos.z);
        return k;
    }

    public static void msg(ServerPlayerEntity p, String text) {
        p.sendMessage(Text.literal("§8[ The Knocker ]  " + text));
    }

    public static float yaw(double dx, double dz) {
        return (float) (Math.atan2(-dx, dz) * 180 / Math.PI);
    }
}
