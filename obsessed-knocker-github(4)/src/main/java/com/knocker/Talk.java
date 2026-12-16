package com.knocker;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class Talk {
    private static final Map<String, Integer> GAIN = new HashMap<>();
    private static final double[] SIT_CHANCE = {0, 0.10, 0.30, 0.55};

    static {
        String g = "whoAreYou:1 goAway:0 areYouWatching:1 notScared:1 iLoveYou:2 whyMe:1 help:1 areYouReal:1 goodbye:1 sorry:1 dontGo:1 silence:1 iKnow:1 findMe:1 howLong:1 whatDoYouWant:1 doYouSleep:1 areYouFollowing:1 youreNotReal:1 pleaseLeave:0 iCanHearYou:1 stopWatching:1 comeCloser:1 iSeeYou:1 beenThinking:1 missedYou:2 stayWithMe:1 notYours:1 youScareMe:1 whatAreYou:1 doneBefore:1 caughtYou:1 pathetic:1 whereDay:1 tellTrue:1 wereYouHuman:1 whatDidTheyDo:1 whyChooseYou:1 whatHappenedAfter:1 hello:1 thankYou:1 yes:1 no:0 iMissYou:2 proveIt:1 needFood:1 goingMining:1 builtHouse:1 findVillage:1 findCave:1 rememberLooks:1 rememberName:1 customOpt1:0 customOpt2:1 customOpt3:1 thinkOfMe:1 afraidOf:1 whenNotHere:1 secret:1 goodNight:1 goodMorning:1 doYouRemember:1 beFriends:2 imSad:1 whatDoYouLike:1 romantic:2 compliment:1 poem:1 doYouLoveMe:2 howMuch:2 hug:2 kiss:1 q_yes:1 q_no:0 q_hello:1 q_watching:1 q_want:1 q_who:1 q_thanks:1 q_sorry:1 q_bye:0 q_come:1 q_shutup:0 q_ok:1";
        for (String s : g.split(" ")) {
            String[] kv = s.split(":");
            GAIN.put(kv[0], Integer.parseInt(kv[1]));
        }
    }

    public static void category(ServerPlayerEntity p, String cat) {
        int tier = BondState.tier(p);
        int gain = GAIN.getOrDefault(cat, 1);
        boolean custom = cat.startsWith("customOpt");
        if (!cat.equals("goAway") && !cat.equals("pleaseLeave") && !cat.equals("sorry") && !custom && BondState.has(p, "k_said_goaway")) {
            BondState.flag(p, "k_said_goaway", false);
            Dialogue.speakTier(p, "rememberGoAway", tier);
            if (gain > 0) BondState.add(p, gain);
            return;
        }
        if (!cat.equals("iLoveYou") && !custom && BondState.has(p, "k_said_iloveyou")) {
            BondState.flag(p, "k_said_iloveyou", false);
            if (Dialogue.RNG.nextDouble() < 0.4) {
                Dialogue.speakTier(p, "rememberILoveYou", tier);
                if (gain > 0) BondState.add(p, gain);
                return;
            }
        }
        if (cat.equals("goAway") || cat.equals("pleaseLeave")) BondState.flag(p, "k_said_goaway", true);
        if (cat.equals("iLoveYou")) BondState.flag(p, "k_said_iloveyou", true);
        if (cat.equals("findMe")) bring(p, 3);
        if (cat.equals("help")) {
            KnockerEntity helper = bring(p, 2);
            if (helper != null) Cutscenes.guardian(helper);
        }
        Dialogue.respond(p, cat, tier, gain);
        if (cat.equals("customOpt1")) {
            BondState.add(p, -5);
            if (tier == 0 && !BondState.has(p, "k_pacifist") && Dialogue.RNG.nextDouble() < 0.6) Cutscenes.aggravate(p);
        }
    }

    public static KnockerEntity bring(ServerPlayerEntity p, int offset) {
        ServerWorld w = p.getServerWorld();
        Vec3d pos = new Vec3d(Math.round(p.getX()) + offset, Math.round(p.getY()), Math.round(p.getZ()) + offset);
        KnockerEntity k = Knockers.any(p.server);
        if (k == null) {
            return ModEntities.KNOCKER.spawn(w, BlockPos.ofFloored(pos), SpawnReason.COMMAND);
        }
        BedSystem.wake(k);
        return Knockers.teleport(k, w, pos);
    }

    public static void order(ServerPlayerEntity p, String order) {
        int bond = BondState.bond(p);
        int tier = BondState.tier(bond);
        switch (order) {
            case "escenas" -> {
                if (bond < Cutscenes.SCENE_CHOICE_BOND) {
                    Knockers.msg(p, bond >= Cutscenes.SCENE_MIN_BOND ? "§7Scenes already happen automatically. You can turn them on or off when your bond reaches its maximum." : "§7Scenes begin at a bond of 201.");
                    return;
                }
                boolean off = BondState.has(p, "k_noescenas");
                BondState.flag(p, "k_noescenas", !off);
                Knockers.msg(p, off ? "§dScenes enabled. Crouch near him." : "§7Scenes disabled.");
            }
            case "follow" -> {
                boolean wasOff = BondState.has(p, "k_nofollow");
                BondState.flag(p, "k_nofollow", !wasOff);
                Dialogue.respond(p, wasOff ? "followOn" : "followOff", tier, 0);
                if (wasOff && tier < 3) Knockers.msg(p, "§7It will only follow you once your bond reaches Obsessed.");
            }
            case "sit", "stand" -> {
                KnockerEntity k = Knockers.nearest(p, 64);
                if (k == null) {
                    Knockers.msg(p, "§7There is nobody near who can hear you.");
                    return;
                }
                if (order.equals("sit")) {
                    if (Dialogue.RNG.nextDouble() < SIT_CHANCE[tier]) {
                        k.setSitting(true);
                        k.sitUntil = Scheduler.now + 2400;
                        Dialogue.respond(p, "sitObey", tier, 1);
                    } else {
                        Dialogue.respond(p, "sitRefuse", tier, 0);
                    }
                } else if (k.isSitting()) {
                    k.setSitting(false);
                    Dialogue.respond(p, "standUp", tier, 0);
                } else {
                    Dialogue.respond(p, "followOn", tier, 0);
                }
            }
            default -> {
            }
        }
    }

    public static void showBond(ServerPlayerEntity p) {
        int bond = BondState.bond(p);
        int tier = BondState.tier(bond);
        String[] labels = {"Stranger. He does not know you yet.", "Watched. He has noticed you.", "Familiar. He feels something for you.", "Obsessed. He will never let you go."};
        Knockers.msg(p, Dialogue.color(tier) + "Bond: " + bond + "/500  —  " + labels[tier]);
    }

    public static void redeem(ServerPlayerEntity p, String raw) {
        String code = raw.trim().toLowerCase().replaceFirst("^!", "");
        int pts = switch (code) {
            case "201_crep" -> 201;
            case "500_kuro" -> 500;
            case "100plus" -> 100;
            default -> 0;
        };
        if (pts == 0) {
            p.sendMessage(net.minecraft.text.Text.literal("§8[ Redeem ]  §cInvalid code."));
            return;
        }
        String flag = "k_code_" + code;
        if (BondState.has(p, flag)) {
            p.sendMessage(net.minecraft.text.Text.literal("§8[ Redeem ]  §7You have already redeemed this code."));
            return;
        }
        int before = BondState.bond(p);
        BondState.add(p, pts);
        int gained = BondState.bond(p) - before;
        BondState.flag(p, flag, true);
        p.sendMessage(net.minecraft.text.Text.literal(gained > 0 ? "§8[ Redeem ]  §aCode redeemed: +" + gained + " bond." : "§8[ Redeem ]  §7Code redeemed. Your bond is already at maximum."));
    }
}
