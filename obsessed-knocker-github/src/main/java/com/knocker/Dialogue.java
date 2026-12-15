package com.knocker;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class Dialogue {
    public static final Random RNG = new Random();
    private static JsonObject root;

    public static void load() {
        try (InputStreamReader r = new InputStreamReader(Dialogue.class.getResourceAsStream("/knocker_dialogue.json"), StandardCharsets.UTF_8)) {
            root = JsonParser.parseReader(r).getAsJsonObject();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static JsonObject obj(String key) {
        return root.getAsJsonObject(key);
    }

    public static JsonArray arr(String key) {
        return root.getAsJsonArray(key);
    }

    public static String str(String key) {
        return root.get(key).getAsString();
    }

    public static JsonElement pick(JsonArray a) {
        return a.get(RNG.nextInt(a.size()));
    }

    public static String pickStr(JsonArray a) {
        return pick(a).getAsString();
    }

    public static String color(int tier) {
        return new String[]{"§7", "§6", "§d", "§4"}[tier];
    }

    public static void say(ServerPlayerEntity p, String msg, int tier, int delay) {
        String line = msg.replace("{name}", p.getName().getString());
        Runnable send = () -> {
            boolean human = BondState.bond(p) >= 222 && RNG.nextDouble() < 0.4;
            String text = human ? "<Knocker> " + line : "§8[ The Knocker ]  " + color(tier) + line;
            p.server.getPlayerManager().broadcast(Text.literal(text), false);
        };
        if (delay <= 0) send.run();
        else Scheduler.later(delay, send);
    }

    public static void speak(ServerPlayerEntity p, JsonElement line, int tier) {
        if (line.isJsonArray()) {
            JsonArray a = line.getAsJsonArray();
            say(p, a.get(0).getAsString(), tier, 0);
            say(p, a.get(1).getAsString(), tier, 45);
        } else {
            say(p, line.getAsString(), tier, 0);
        }
    }

    public static void speakTier(ServerPlayerEntity p, String cat, int tier) {
        JsonObject r = obj("R");
        if (r.has(cat)) speak(p, pick(r.getAsJsonArray(cat).get(tier).getAsJsonArray()), tier);
    }

    public static void respond(ServerPlayerEntity p, String cat, int tier, int gain) {
        speakTier(p, cat, tier);
        if (gain > 0) BondState.add(p, gain);
    }

    public static void sayTier(ServerPlayerEntity p, String key, int tier) {
        say(p, pickStr(arr(key).get(tier).getAsJsonArray()), tier, 0);
    }
}
