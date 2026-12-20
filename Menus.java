package com.knocker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;

public class Menus {
    private record Entry(String label, String action) {}

    private static final Map<UUID, List<Entry>> OPEN = new HashMap<>();

    private static List<Entry> list(String... kv) {
        List<Entry> l = new ArrayList<>();
        for (int i = 0; i < kv.length; i += 2) l.add(new Entry(kv[i], kv[i + 1]));
        return l;
    }

    public static void init() {
        ServerPlayNetworking.registerGlobalReceiver(Net.MENU_CLICK, (server, player, handler, buf, sender) -> {
            int idx = buf.readVarInt();
            server.execute(() -> click(player, idx));
        });
        ServerPlayNetworking.registerGlobalReceiver(Net.CODE_SUBMIT, (server, player, handler, buf, sender) -> {
            String code = buf.readString(64);
            server.execute(() -> Talk.redeem(player, code));
        });
    }

    public static void open(ServerPlayerEntity p, String id) {
        int bond = BondState.bond(p);
        String title = "§8Knocker";
        String body = "§7What will you say to him?";
        List<Entry> e;
        switch (id) {
            case "m2" -> e = list("§f◄", "p:m1", "§f►", "p:m3", "Go away", "c:goAway", "I'm not afraid of you", "c:notScared", "I know you are here", "c:iKnow", "I love you", "c:iLoveYou", "Don't go", "c:dontGo", "Sorry", "c:sorry", "Hello", "c:hello", "Goodbye", "c:goodbye", "You're not real", "c:youreNotReal", "Do you ever sleep?", "c:doYouSleep", "Are you following me?", "c:areYouFollowing", "Thank you", "c:thankYou", "Yes", "c:yes", "No", "c:no", "I miss you", "c:iMissYou", "If you like me so much, prove it", "c:proveIt");
            case "m3" -> e = list("§f◄", "p:m2", "§f►", "p:m4", "...", "c:silence", "Please leave me alone", "c:pleaseLeave", "I can hear you breathing", "c:iCanHearYou", "Stop watching me", "c:stopWatching", "Come closer", "c:comeCloser", "I see you", "c:iSeeYou", "I thought about you", "c:beenThinking", "I need to find food.", "c:needFood", "I'm going mining.", "c:goingMining", "I built a house.", "c:builtHouse");
            case "m4" -> e = list("§f◄", "p:m3", "I missed you", "c:missedYou", "Stay with me", "c:stayWithMe", "I'm not yours", "c:notYours", "You scare me", "c:youScareMe", "Who are you?", "c:whatAreYou", "Have you done this before?", "c:doneBefore", "I caught you", "c:caughtYou", "You're a little pathetic", "c:pathetic", "Where do you go during the day?", "c:whereDay", "Tell me something true", "c:tellTrue", "I need to find a village.", "c:findVillage", "I'm going to look for a cave.", "c:findCave");
            case "event" -> {
                title = "§8Story Event";
                body = "§7There are things he does not like to talk about easily.\n§8Choose your questions carefully.";
                e = list("Were you ever human?", "c:wereYouHuman", "What did they do to you?", "c:whatDidTheyDo", "Do you know why they chose you?", "c:whyChooseYou", "What happened next?", "c:whatHappenedAfter", "Do you remember what you looked like?", "c:rememberLooks", "Do you remember your name?", "c:rememberName", "§f◄", "p:m1");
            }
            case "bondp" -> {
                int t = BondState.tier(bond);
                String[] labels = {"Stranger. He does not know you yet.", "Watched. He has noticed you.", "Familiar. He feels something for you.", "Obsessed. He will never let you go."};
                title = "§8Bond";
                body = Dialogue.color(t) + "Bond: " + bond + "/500\n" + labels[t];
                e = list(BondState.has(p, "k_pacifist") ? "§aCombat: OFF (he will not rush you)" : "§cCombat: ON (he may rush you)", "x:combat", "§f◄", "p:m1");
            }
            case "phrases" -> {
                title = "§8Phrases";
                e = list("Go to hell", "c:customOpt1", "Lick me", "c:customOpt2", "Make me yours.", "c:customOpt3");
                if (!Config.menuEntries().isEmpty()) e.add(new Entry("§dCustom phrases", "p:custom"));
                e.add(new Entry("§f◄", "p:m1"));
            }
            case "custom" -> {
                title = "§8Custom phrases";
                e = new ArrayList<>();
                for (String[] m : Config.menuEntries()) e.add(new Entry(m[0], "u:" + m[1]));
                e.add(new Entry("§f◄", "p:phrases"));
            }
            case "actions" -> {
                title = "§8Actions";
                body = "§7Choose an action for the Knocker:";
                e = list("Lie on the bed", "x:lie", "Pet", "x:pet", "Hug", "x:hug", "Wait / Come here", "x:wait", "Dance", "x:dance", "High five / Fist bump", "x:hand", "§f◄", "p:m1");
            }
            case "soc5" -> {
                title = "§8The Knocker";
                body = "§7What do you say to him?";
                e = list("What do you think of me?", "c:thinkOfMe", "Are you afraid of anything?", "c:afraidOf", "What do you do when I am not here?", "c:whenNotHere", "Tell me a secret", "c:secret", "Good night", "c:goodNight", "Good morning", "c:goodMorning", "Do you remember me?", "c:doYouRemember", "Do you want to be my friend?", "c:beFriends", "I am sad", "c:imSad", "What do you like?", "c:whatDoYouLike", "§8[ Next page ]", "p:soc6", "§8[ Back ]", "p:m1");
            }
            case "soc6" -> {
                title = "§8The Knocker";
                body = "§7Sweet words and commands.";
                String follow = BondState.has(p, "k_nofollow") ? "§7Follow me: OFF (tap to enable)" : "§aFollow me: ON (tap to disable)";
                String scenes = bond < Cutscenes.SCENE_MIN_BOND ? "§8Scenes: locked (requires bond 201)" : bond < Cutscenes.SCENE_CHOICE_BOND ? "§dScenes: AUTO (choose at 500/500)" : BondState.has(p, "k_noescenas") ? "§7Scenes: OFF (tap to enable)" : "§dScenes: ON (tap to disable)";
                e = list("§dSay something romantic", "c:romantic", "§dGive me a compliment", "c:compliment", "§dWrite me a poem", "c:poem", "§dDo you love me?", "c:doYouLoveMe", "§dHow much do you love me?", "c:howMuch", "§dHug me", "c:hug", "§dGive me a kiss", "c:kiss", "§bSit down", "o:sit", "§bStand up", "o:stand", follow, "o:follow", scenes, "o:escenas", "§5Black bed (ask him to play his own)", "x:blackbed", "§8[ Next page ]", "p:soc7", "§8[ Back ]", "p:soc5");
            }
            case "soc7" -> {
                title = "§8The Knocker";
                body = "§7Quick replies.";
                e = list("Yes", "c:q_yes", "No", "c:q_no", "Hello", "c:q_hello", "What are you looking at?", "c:q_watching", "What are you looking for here?", "c:q_want", "What is your name?", "c:q_who", "Thank you", "c:q_thanks", "Sorry", "c:q_sorry", "See you later", "c:q_bye", "Come here", "c:q_come", "Shut up", "c:q_shutup", "All good", "c:q_ok", "§8[ Back ]", "p:soc6");
            }
            default -> e = list("§f►", "p:m2", "Who are you?", "c:whoAreYou", "Are you watching me?", "c:areYouWatching", "Are you real?", "c:areYouReal", "Why me?", "c:whyMe", "How long have you been here?", "c:howLong", "What do you want?", "c:whatDoYouWant", "§cFind me", "c:findMe", "Help", "c:help", "§6View bond", "x:bond", "§8Story Event", "p:event", "§bActions", "p:actions", "§dPhrases", "p:phrases", "§eRedeem codes", "x:code", "§5Social", "p:soc5", "§7Mod settings", "x:config");
        }
        OPEN.put(p.getUuid(), e);
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(title);
        buf.writeString(body);
        buf.writeVarInt(e.size());
        e.forEach(en -> buf.writeString(en.label()));
        ServerPlayNetworking.send(p, Net.MENU, buf);
    }

    private static void click(ServerPlayerEntity p, int idx) {
        List<Entry> e = OPEN.remove(p.getUuid());
        if (e == null || idx < 0 || idx >= e.size()) return;
        String a = e.get(idx).action();
        String arg = a.substring(2);
        switch (a.charAt(0)) {
            case 'c' -> Talk.category(p, arg);
            case 'p' -> open(p, arg);
            case 'o' -> Talk.order(p, arg);
            case 'u' -> Config.runById(p, arg);
            default -> special(p, arg);
        }
    }

    private static void special(ServerPlayerEntity p, String what) {
        switch (what) {
            case "config" -> ServerPlayNetworking.send(p, Net.CONFIG_OPEN, PacketByteBufs.create());
            case "bond" -> open(p, "bondp");
            case "combat" -> {
                BondState.flag(p, "k_pacifist", !BondState.has(p, "k_pacifist"));
                open(p, "bondp");
            }
            case "code" -> ServerPlayNetworking.send(p, Net.CODE_OPEN, PacketByteBufs.create());
            case "blackbed" -> BedSystem.placeBlackBed(p, false);
            case "lie" -> Cutscenes.lieAction(p);
            case "pet" -> Cutscenes.petAction(p);
            case "hug" -> Cutscenes.hugAction(p);
            case "wait" -> Cutscenes.waitAction(p);
            case "dance" -> Cutscenes.danceAction(p);
            case "hand" -> Cutscenes.handAction(p);
            default -> {
            }
        }
    }
}
