package com.knocker;

import com.google.gson.JsonElement;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.server.network.ServerPlayerEntity;

public class ChatHandler {
    private record Trigger(Pattern re, String action, boolean anywhere) {}

    private static final List<Trigger> TRIGGERS = new ArrayList<>();
    private static final Map<UUID, Long> LAST = new HashMap<>();

    public static void init() {
        for (JsonElement e : Dialogue.arr("CHAT_TRIGGERS")) {
            var o = e.getAsJsonObject();
            TRIGGERS.add(new Trigger(Pattern.compile(o.get("re").getAsString()), o.get("action").getAsString(), o.get("anywhere").getAsBoolean()));
        }
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            String raw = message.getSignedContent().trim();
            if (!raw.startsWith(".bond")) return true;
            sender.server.execute(() -> bondCommand(sender, raw));
            return false;
        });
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            String raw = message.getSignedContent();
            sender.server.execute(() -> dispatch(sender, raw));
        });
    }

    public static String norm(String s) {
        return Normalizer.normalize(s.toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").replaceAll("['’]", "").replaceAll("[¿?¡!.,;:()\"*_~-]", " ").replaceAll("\\s+", " ").trim();
    }

    private static void bondCommand(ServerPlayerEntity p, String msg) {
        String[] parts = msg.split("\\s+");
        String[] labels = {"Stranger", "Watched", "Familiar", "Obsessed"};
        if (parts.length > 1) {
            try {
                int n = Integer.parseInt(parts[1].replace("+", ""));
                BondState.set(p, parts[1].startsWith("+") || parts[1].startsWith("-") ? BondState.bond(p) + n : n);
            } catch (NumberFormatException e) {
                Knockers.msg(p, "§cUsage: .bond <value>  or  .bond +<amount>");
                return;
            }
        }
        int bond = BondState.bond(p);
        int tier = BondState.tier(bond);
        Knockers.msg(p, Dialogue.color(tier) + "Bond: " + bond + "/500 — " + labels[tier]);
    }

    private static void dispatch(ServerPlayerEntity p, String message) {
        String raw = message.trim();
        if (raw.isEmpty() || raw.startsWith("/") || raw.startsWith("!") || raw.startsWith(".") || Cutscenes.busy(p)) return;
        if (Scheduler.now < LAST.getOrDefault(p.getUuid(), 0L)) return;
        String text = norm(raw);
        if (text.isEmpty()) return;
        boolean near = Knockers.nearest(p, 24) != null;
        String action = null;
        boolean anywhere = false;
        if (Config.dispatch(p, text, near)) {
            LAST.put(p.getUuid(), Scheduler.now + 30);
            return;
        }
        if (text.matches("^(yes|yeah|yep|yup|sure|ok|okay|of course|alright)$")) action = "q_yes";
        else if (text.matches("^(no|nope|nah|not at all)$")) action = "q_no";
        else {
            for (Trigger t : TRIGGERS) {
                if (t.re().matcher(text).find()) {
                    action = t.action();
                    anywhere = t.anywhere();
                    break;
                }
            }
        }
        if (!near && !anywhere) return;
        LAST.put(p.getUuid(), Scheduler.now + 30);
        int tier = BondState.tier(p);
        if (action == null) {
            if (Dialogue.RNG.nextDouble() < 0.5) Dialogue.say(p, Dialogue.pickStr(Dialogue.arr("CHAT_FALLBACK").get(tier).getAsJsonArray()), tier, 20);
            return;
        }
        int i = action.indexOf(':');
        String kind = i < 0 ? action : action.substring(0, i);
        String arg = i < 0 ? "" : action.substring(i + 1);
        switch (kind) {
            case "order" -> Talk.order(p, arg);
            case "follow" -> {
                boolean on = arg.equals("true");
                if (BondState.has(p, "k_nofollow") == on) Talk.order(p, "follow");
            }
            case "bed" -> BedSystem.placeBlackBed(p, false);
            case "special" -> Events.special(p, arg);
            default -> Talk.category(p, action);
        }
    }
}
