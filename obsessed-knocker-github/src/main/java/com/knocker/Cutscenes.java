package com.knocker;

import com.google.gson.JsonArray;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.StopSoundS2CPacket;
import net.minecraft.world.GameMode;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class Cutscenes {
    public static final int SCENE_MIN_BOND = 201;
    public static final int SCENE_CHOICE_BOND = 500;
    private static final int[] SCENE_TICKS = {200, 220, 140};
    private static final double[] SCENE_ROOT_Z = {7, 2, 6};

    private static class Lock {
        Vec3d p;
        float pyaw;
        Vec3d k;
        float kyaw;
        long until;
        UUID knocker;
    }

    private static class Dance {
        Vec3d origin;
        Vec3d target;
        long until;
    }

    private static class Wait {
        UUID player;
        long until;
    }

    private static final Map<UUID, Lock> LOCKS = new HashMap<>();
    private static final Map<UUID, Long> SCENE_CD = new HashMap<>();
    private static final Map<UUID, Dance> DANCES = new HashMap<>();
    private static final Map<UUID, Wait> WAITS = new HashMap<>();
    private static final Map<UUID, Boolean> SNEAKING = new HashMap<>();
    private static final Map<UUID, Long> FLOP = new HashMap<>();
    private static final Map<UUID, Integer> EXEC_BONUS = new HashMap<>();

    public static void init() {
        Scheduler.every(1, Cutscenes::tick);
        Scheduler.every(10, Cutscenes::sceneScan);
        Scheduler.every(1, Cutscenes::sneakEdge);
    }

    public static boolean busy(ServerPlayerEntity p) {
        return LOCKS.containsKey(p.getUuid());
    }

    private static void tick(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Lock>> it = LOCKS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Lock> en = it.next();
            Lock l = en.getValue();
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(en.getKey());
            KnockerEntity k = Knockers.byUuid(server, l.knocker);
            if (p == null || Scheduler.now >= l.until) {
                it.remove();
                if (k != null) {
                    k.setAnim("");
                    k.setLocked(false);
                }
                continue;
            }
            if (p.getPos().squaredDistanceTo(l.p) > 0.0004) p.networkHandler.requestTeleport(l.p.x, l.p.y, l.p.z, l.pyaw, 0);
            if (k != null) {
                k.refreshPositionAndAngles(l.k.x, l.k.y, l.k.z, l.kyaw, 0);
                k.setHeadYaw(l.kyaw);
                k.setBodyYaw(l.kyaw);
                k.setVelocity(Vec3d.ZERO);
            }
        }
        for (Iterator<Map.Entry<UUID, Dance>> it = DANCES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Dance> en = it.next();
            Dance d = en.getValue();
            KnockerEntity k = Knockers.byUuid(server, en.getKey());
            if (k == null || Scheduler.now >= d.until) {
                it.remove();
                if (k != null) {
                    k.setAnim("");
                    k.setLocked(false);
                }
                continue;
            }
            if (Scheduler.now % 12 == 0 || d.target == null) {
                double a = Dialogue.RNG.nextDouble() * Math.PI * 2;
                double r = Dialogue.RNG.nextDouble() * 2;
                d.target = d.origin.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            }
            Vec3d dir = d.target.subtract(k.getPos());
            Vec3d flat = new Vec3d(dir.x, 0, dir.z);
            if (flat.length() > 0.2) flat = flat.normalize().multiply(0.14);
            else flat = Vec3d.ZERO;
            double vy = k.isOnGround() && Scheduler.now % 8 == 0 ? 0.37 : k.getVelocity().y;
            k.setVelocity(flat.x, vy, flat.z);
            float yaw = k.getYaw() + 22.5f;
            k.setYaw(yaw);
            k.setBodyYaw(yaw);
            k.setHeadYaw(yaw);
        }
        for (Iterator<Map.Entry<UUID, Wait>> it = WAITS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Wait> en = it.next();
            Wait w = en.getValue();
            KnockerEntity k = Knockers.byUuid(server, en.getKey());
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(w.player);
            if (k == null || p == null || Scheduler.now >= w.until) {
                it.remove();
                if (k != null) k.setLocked(false);
                continue;
            }
            k.getLookControl().lookAt(p);
        }
    }

    private static void sneakEdge(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            UUID id = p.getUuid();
            boolean was = SNEAKING.getOrDefault(id, false);
            SNEAKING.put(id, p.isSneaking());
            if (!p.isSneaking() || was || busy(p) || Scheduler.now >= SCENE_CD.getOrDefault(id, 0L) || Scheduler.now < FLOP.getOrDefault(id, 0L)) continue;
            KnockerEntity k = Knockers.nearest(p, 3.5);
            if (k == null || k.isBusy()) continue;
            FLOP.put(id, Scheduler.now + 20);
            ServerWorld w = p.getServerWorld();
            Vec3d mid = p.getPos().add(k.getPos()).multiply(0.5).add(p.getRotationVec(1f).multiply(1, 0, 1).normalize().multiply(0.8));
            sound(w, mid, SoundEvents.ENTITY_TROPICAL_FISH_FLOP, 1f, 1f);
            w.spawnParticles(ParticleTypes.HEART, mid.x, mid.y + 1.3, mid.z, 8, 0.4, 0.3, 0.4, 0.02);
            BondState.add(p, 20);
        }
    }

    private static void sceneScan(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.isSneaking() || busy(p)) continue;
            int bond = BondState.bond(p);
            if (bond < SCENE_MIN_BOND) continue;
            if (bond >= SCENE_CHOICE_BOND && BondState.has(p, "k_noescenas")) continue;
            if (Scheduler.now < SCENE_CD.getOrDefault(p.getUuid(), 0L)) continue;
            KnockerEntity k = Knockers.nearest(p, 3.5);
            if (k == null || k.isBusy()) continue;
            scene(p, k, -1);
        }
    }

    private static void begin(ServerPlayerEntity p, KnockerEntity k, Vec3d pPos, float pYaw, Vec3d kPos, float kYaw, int ticks, String pAnim, String kAnim) {
        Lock l = new Lock();
        l.p = pPos;
        l.pyaw = pYaw;
        l.k = kPos;
        l.kyaw = kYaw;
        l.until = Scheduler.now + ticks;
        l.knocker = k.getUuid();
        LOCKS.put(p.getUuid(), l);
        p.networkHandler.requestTeleport(pPos.x, pPos.y, pPos.z, pYaw, 0);
        k.setLocked(true);
        k.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, net.minecraft.item.ItemStack.EMPTY);
        k.setAnim(kAnim);
        send(p, p, pAnim, ticks, pYaw);
        for (ServerPlayerEntity o : PlayerLookup.tracking(p)) send(o, p, pAnim, ticks, pYaw);
    }

    private static void send(ServerPlayerEntity to, ServerPlayerEntity subject, String anim, int ticks, float yaw) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeUuid(subject.getUuid());
        buf.writeString(anim);
        buf.writeVarInt(ticks);
        buf.writeFloat(yaw);
        ServerPlayNetworking.send(to, Net.CUTSCENE, buf);
    }

    private static Vec3d dirTo(KnockerEntity k, ServerPlayerEntity p) {
        Vec3d d = new Vec3d(p.getX() - k.getX(), 0, p.getZ() - k.getZ());
        return d.length() < 0.05 ? new Vec3d(0, 0, 1) : d.normalize();
    }

    private static void sound(ServerWorld w, Vec3d pos, SoundEvent s, float vol, float pitch) {
        w.playSound(null, BlockPos.ofFloored(pos), s, SoundCategory.NEUTRAL, vol, pitch);
    }

    private static void hearts(ServerWorld w, Vec3d pos, int n) {
        w.spawnParticles(ParticleTypes.HEART, pos.x, pos.y + 1.8, pos.z, n, 0.4, 0.4, 0.4, 0.02);
    }

    private static void sayTooFar(ServerPlayerEntity p, int tier) {
        Dialogue.say(p, tier >= 2 ? "Come a little closer." : tier == 1 ? "What are you doing?" : "?", tier, 0);
    }

    private static KnockerEntity reach(ServerPlayerEntity p, double r) {
        KnockerEntity k = Knockers.nearest(p, r);
        if (k == null) sayTooFar(p, BondState.tier(p));
        return k;
    }

    public static void aggravate(ServerPlayerEntity p) {
        KnockerEntity k = Knockers.any(p.server);
        if (k == null) return;
        Knockers.teleport(k, p.getServerWorld(), p.getPos().add(2, 0, 0));
        smack(p, k, 2, 0.85, 10);
    }

    private static void smack(ServerPlayerEntity p, KnockerEntity k, float dmg, double kb, int delay) {
        Vec3d d = dirTo(k, p);
        k.refreshPositionAndAngles(k.getX(), k.getY(), k.getZ(), Knockers.yaw(d.x, d.z), 0);
        k.attackSwing();
        Scheduler.later(delay, () -> {
            p.damage(p.getDamageSources().mobAttack(k), dmg);
            p.takeKnockback(kb, -d.x, -d.z);
        });
    }

    public static void lieAction(ServerPlayerEntity p) {
        int tier = BondState.tier(p);
        Dialogue.respond(p, "lieOnBed", tier, tier >= 2 ? 1 : 0);
        if (tier >= 2) BedSystem.sendToBed(p);
    }

    public static void hugAction(ServerPlayerEntity p) {
        int tier = BondState.tier(p);
        KnockerEntity k = reach(p, 3.0);
        if (k == null || busy(p)) return;
        Dialogue.respond(p, "hugKnocker", tier, tier >= 2 ? 2 : tier == 1 ? 1 : 0);
        if (tier == 0) smack(p, k, 3, 1.3, 1);
        else hug(p, k, tier);
    }

    public static void petAction(ServerPlayerEntity p) {
        int tier = BondState.tier(p);
        KnockerEntity k = reach(p, 3.5);
        if (k == null || busy(p)) return;
        Dialogue.respond(p, "petKnocker", tier, tier >= 2 ? 2 : tier == 1 ? 1 : 0);
        if (tier > 0) {
            pet(p, k, tier);
            return;
        }
        int bonus = EXEC_BONUS.getOrDefault(p.getUuid(), 0);
        if (Dialogue.RNG.nextInt(100) < Math.min(100, 25 + bonus)) {
            EXEC_BONUS.put(p.getUuid(), 0);
            execute(p, k);
        } else {
            EXEC_BONUS.put(p.getUuid(), Math.min(75, bonus + 10));
            smack(p, k, 2, 0.85, 4);
        }
    }

    public static void handAction(ServerPlayerEntity p) {
        KnockerEntity k = reach(p, 3.5);
        if (k == null || busy(p)) return;
        hand(p, k, BondState.tier(p));
    }

    public static void danceAction(ServerPlayerEntity p) {
        int tier = BondState.tier(p);
        KnockerEntity k = Knockers.nearest(p, 64);
        if (k == null) {
            Dialogue.say(p, "I am too far away.", tier, 0);
            return;
        }
        if (tier == 0) {
            Dialogue.say(p, "I already danced.", tier, 0);
            return;
        }
        startDance(k);
    }

    private static void startDance(KnockerEntity k) {
        Dance d = new Dance();
        d.origin = k.getPos();
        d.until = Scheduler.now + 160;
        DANCES.put(k.getUuid(), d);
        k.setLocked(true);
        k.setAnim("animation.knocker.dance_full");
        sound((ServerWorld) k.getWorld(), k.getPos(), ModSounds.SCARY_KNOCKER_DANCE_MUSIC, 1f, 1f);
    }

    private static void startWait(ServerPlayerEntity p, KnockerEntity k) {
        Wait w = new Wait();
        w.player = p.getUuid();
        w.until = Scheduler.now + 160;
        WAITS.put(k.getUuid(), w);
        k.setLocked(true);
    }

    public static void run(ServerPlayerEntity p, String what) {
        int tier = BondState.tier(p);
        KnockerEntity k = Knockers.nearest(p, what.equals("dance") || what.equals("wait") ? 64 : 3.5);
        if (k == null || busy(p)) return;
        switch (what) {
            case "hug" -> {
                if (tier == 0) smack(p, k, 3, 1.3, 1);
                else hug(p, k, tier);
            }
            case "pet" -> {
                if (tier == 0) smack(p, k, 2, 0.85, 4);
                else pet(p, k, tier);
            }
            case "hand" -> hand(p, k, tier);
            case "dance" -> {
                if (tier > 0) startDance(k);
            }
            case "wait" -> startWait(p, k);
            case "scene" -> {
                if (!k.isBusy()) scene(p, k, -1);
            }
            default -> {
            }
        }
    }

    public static void waitAction(ServerPlayerEntity p) {
        int tier = BondState.tier(p);
        KnockerEntity k = Knockers.nearest(p, 64);
        if (k == null) return;
        if (WAITS.remove(k.getUuid()) != null) {
            k.setLocked(false);
            Dialogue.say(p, Dialogue.pickStr(waitLines()), tier, 0);
            return;
        }
        Dialogue.respond(p, "waitKnocker", tier, 0);
        startWait(p, k);
    }

    private static JsonArray waitLines() {
        JsonArray a = new JsonArray();
        a.add("On my way.");
        a.add("Good.");
        a.add("It’s okay.");
        return a;
    }

    private static void hug(ServerPlayerEntity p, KnockerEntity k, int tier) {
        Vec3d d = dirTo(k, p);
        Vec3d kp = k.getPos();
        ServerWorld w = p.getServerWorld();
        begin(p, k, kp.add(d.multiply(0.7)), Knockers.yaw(-d.x, -d.z), kp, Knockers.yaw(d.x, d.z), 72, "animation.player.hug_pat", "animation.knocker.hug_hide_head");
        for (int t : new int[]{16, 27, 38}) Scheduler.later(t, () -> sound(w, kp, SoundEvents.BLOCK_WOOL_STEP, 0.9f, 0.9f));
        if (tier >= 2) {
            Scheduler.later(24, () -> hearts(w, kp, 5));
            Scheduler.later(50, () -> hearts(w, kp, 5));
        }
    }

    private static void pet(ServerPlayerEntity p, KnockerEntity k, int tier) {
        Vec3d d = dirTo(k, p);
        Vec3d kp = k.getPos();
        ServerWorld w = p.getServerWorld();
        begin(p, k, kp.add(d.multiply(0.85)), Knockers.yaw(-d.x, -d.z), kp, Knockers.yaw(d.x, d.z), 74, "animation.player.pet_knocker", "animation.knocker.pet_react");
        for (int t : new int[]{17, 30, 44}) Scheduler.later(t, () -> sound(w, kp, SoundEvents.BLOCK_WOOL_STEP, 0.7f, 1.1f));
        Scheduler.later(20, () -> hearts(w, kp, 4));
    }

    private static void hand(ServerPlayerEntity p, KnockerEntity k, int tier) {
        Vec3d d = dirTo(k, p);
        Vec3d kp = k.getPos();
        ServerWorld w = p.getServerWorld();
        boolean fist = Dialogue.RNG.nextBoolean();
        String kind = fist ? "fistbump" : "highfive";
        String level = tier == 0 ? "low" : tier == 1 ? "mid" : "high";
        String ka = tier == 0 ? "animation.knocker.reject_hand" : "animation.knocker." + kind + "_" + level;
        int end = tier >= 2 ? 80 : 66;
        float kyaw = Knockers.yaw(d.x, d.z);
        begin(p, k, kp.add(d.multiply(1.18)), Knockers.yaw(-d.x, -d.z), kp, kyaw, end, "animation.player." + kind + "_" + level, ka);
        UUID id = p.getUuid();
        if (tier == 0) {
            for (int step = 1; step <= 20; step++) {
                int s = step;
                Scheduler.later(29 + s, () -> {
                    Lock l = LOCKS.get(id);
                    if (l == null) return;
                    l.kyaw = kyaw + 180;
                    l.k = kp.subtract(d.multiply(2.4 * s / 20.0));
                });
            }
            return;
        }
        BondState.add(p, tier >= 2 ? 2 : 1);
        int hit = tier >= 2 ? (fist ? 17 : 16) : (fist ? 25 : 21);
        float pitch = tier >= 2 ? 1.12f : 1.08f;
        Scheduler.later(hit, () -> {
            if (fist) {
                sound(w, kp, SoundEvents.BLOCK_WOOD_STEP, 0.9f, 0.78f);
                sound(w, kp, ModSounds.SCARY_KNOCKER_HAND_CLAP, 0.35f, 0.65f);
            } else {
                sound(w, kp, ModSounds.SCARY_KNOCKER_HAND_CLAP, 1f, pitch);
            }
            if (tier >= 2) hearts(w, kp, 5);
        });
        if (tier >= 2) {
            Scheduler.later(fist ? 29 : 28, () -> {
                sound(w, kp, ModSounds.SCARY_KNOCKER_HAND_CLAP, 1f, 0.88f);
                hearts(w, kp, 5);
            });
        }
    }

    private static void vignette(ServerPlayerEntity p, int ticks) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(ticks);
        ServerPlayNetworking.send(p, Net.VIGNETTE, buf);
    }

    private static void execute(ServerPlayerEntity p, KnockerEntity k) {
        Vec3d d = dirTo(k, p);
        Vec3d kp = k.getPos();
        ServerWorld w = p.getServerWorld();
        UUID id = p.getUuid();
        Vec3d start = kp.add(d.multiply(1.10));
        Vec3d fall = kp.add(d.multiply(2.15));
        Vec3d kneel = kp.add(d.multiply(1.38));
        begin(p, k, start, Knockers.yaw(-d.x, -d.z), kp, Knockers.yaw(d.x, d.z), 252, "animation.player.pet_execute_victim", "animation.knocker.pet_execute");
        Scheduler.later(5, () -> {
            Dialogue.say(p, "Don't mess with me.", 0, 0);
            sound(w, p.getPos(), SoundEvents.ENTITY_PLAYER_HURT, 1f, 0.85f);
            sound(w, kp, SoundEvents.ENTITY_IRON_GOLEM_ATTACK, 0.9f, 0.8f);
            for (int step = 1; step <= 6; step++) {
                double u = 1 - Math.pow(1 - step / 6.0, 3);
                Scheduler.later(step, () -> {
                    Lock l = LOCKS.get(id);
                    if (l != null) l.p = start.add(fall.subtract(start).multiply(u));
                });
            }
        });
        Scheduler.later(12, () -> sound(w, fall, SoundEvents.ENTITY_GENERIC_BIG_FALL, 1f, 0.78f));
        Scheduler.later(18, () -> {
            for (int step = 1; step <= 21; step++) {
                double s = 0.5 - 0.5 * Math.cos(Math.PI * step / 21.0);
                Scheduler.later(step, () -> {
                    Lock l = LOCKS.get(id);
                    if (l != null) l.k = kp.add(kneel.subtract(kp).multiply(s));
                });
            }
        });
        Scheduler.later(24, () -> sound(w, kneel, SoundEvents.BLOCK_STONE_STEP, 0.85f, 0.7f));
        Scheduler.later(33, () -> sound(w, kneel, SoundEvents.BLOCK_STONE_STEP, 0.9f, 0.65f));
        Scheduler.later(45, () -> {
            sound(w, kneel, SoundEvents.BLOCK_WOOL_STEP, 0.95f, 0.72f);
            sound(w, kneel, SoundEvents.BLOCK_STONE_STEP, 0.55f, 0.6f);
        });
        Scheduler.later(51, () -> {
            sound(w, p.getPos(), SoundEvents.ENTITY_PLAYER_HURT, 0.8f, 0.68f);
            sound(w, kneel, SoundEvents.ENTITY_PLAYER_HURT_DROWN, 1f, 1f);
            vignette(p, 176);
        });
        Scheduler.later(227, () -> p.networkHandler.sendPacket(new StopSoundS2CPacket(SoundEvents.ENTITY_PLAYER_HURT_DROWN.getId(), SoundCategory.NEUTRAL)));
        Scheduler.later(232, () -> {
            if (p.interactionManager.getGameMode() == GameMode.CREATIVE) {
                BondState.flag(p, "k_restore_creative", true);
                p.changeGameMode(GameMode.SURVIVAL);
            }
            p.kill();
        });
        Scheduler.later(242, () -> vignette(p, 0));
    }

    public static void guardian(KnockerEntity k) {
        k.guardianUntil = Scheduler.now + 400;
    }

    public static void runScene(ServerPlayerEntity p, int n) {
        KnockerEntity k = Knockers.nearest(p, 16);
        if (k == null || busy(p) || k.isBusy()) return;
        scene(p, k, n);
    }

    private static void slimes(ServerWorld w, UUID id, Vec3d pos, int delay) {
        Lock l = LOCKS.get(id);
        if (l == null || Scheduler.now >= l.until) return;
        sound(w, pos, SoundEvents.ENTITY_SLIME_ATTACK, 1f, 1f);
        ServerPlayerEntity sp = w.getServer().getPlayerManager().getPlayer(id);
        if (sp != null) {
            PacketByteBuf shake = PacketByteBufs.create();
            shake.writeVarInt(6);
            shake.writeFloat(1.3f);
            ServerPlayNetworking.send(sp, Net.SHAKE, shake);
        }
        Scheduler.later(delay, () -> slimes(w, id, pos, Math.max(3, (int) (delay * 0.85))));
    }

    private static void scene(ServerPlayerEntity p, KnockerEntity k, int forced) {
        int n = forced >= 0 && forced < 3 ? forced : Dialogue.RNG.nextInt(3);
        int dur = SCENE_TICKS[n];
        float yaw = k.getYaw();
        double rad = Math.toRadians(yaw);
        double fx = -Math.sin(rad);
        double fz = Math.cos(rad);
        Vec3d o = k.getPos();
        Vec3d c = o.add(fx * 0.5, 0, fz * 0.5);
        double sep = 0.88 - SCENE_ROOT_Z[n] / 16.0;
        Vec3d kPos = c.add(-fx * sep / 2, 0, -fz * sep / 2);
        Vec3d spot = kPos.add(fx * 0.88 + fx * Config.sceneForward() - Math.cos(rad) * Config.sceneSide(), 0, fz * 0.88 + fz * Config.sceneForward() - Math.sin(rad) * Config.sceneSide());
        ServerWorld w = p.getServerWorld();
        for (Vec3d v : new Vec3d[]{kPos, spot}) {
            BlockPos b = BlockPos.ofFloored(v);
            if (!w.getBlockState(b).getCollisionShape(w, b).isEmpty() || !w.getBlockState(b.up()).getCollisionShape(w, b.up()).isEmpty()) return;
        }
        SCENE_CD.put(p.getUuid(), Scheduler.now + dur + 1200);
        begin(p, k, spot, yaw + (float) Config.sceneRotate(), kPos, yaw, dur, "animation.knocker_social.escena" + (n + 1) + "_jugador", "animation.knocker_social.escena" + (n + 1) + "_knocker");
        UUID id = p.getUuid();
        if (n == 1) slimes(w, id, spot, 36);
        if (Config.honeyScene(n + 1)) Scheduler.later(dur / 2, () -> sound(w, spot, SoundEvents.ITEM_HONEY_BOTTLE_DRINK, 1f, 1f));
        Scheduler.later(dur, () -> {
            p.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(ModEffects.LOVE, 3600));
            if (n == 1) {
                StopSoundS2CPacket stop = new StopSoundS2CPacket(SoundEvents.ENTITY_SLIME_ATTACK.getId(), SoundCategory.NEUTRAL);
                p.networkHandler.sendPacket(stop);
                for (ServerPlayerEntity near : PlayerLookup.tracking(p)) near.networkHandler.sendPacket(stop);
                sound(w, spot, SoundEvents.ENTITY_SLIME_JUMP, 1f, 1f);
                Scheduler.later(8, () -> sound(w, spot, SoundEvents.ENTITY_SLIME_SQUISH, 1f, 1f));
            }
            Dialogue.speak(p, Dialogue.pick(Dialogue.obj("R").getAsJsonArray("romantic").get(3).getAsJsonArray()), 3);
        });
    }
}
