package com.knocker;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import net.minecraft.server.MinecraftServer;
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

    private static long busyUntil;

    public static int typing(String s) {
        int words = Math.max(1, s.trim().split("\\s+").length);
        return Math.max(4, (int) Math.round(words * 14 / 3.0));
    }

    public static int say(ServerPlayerEntity p, String msg, int tier, int delay) {
        MinecraftServer server = p.server;
        long at = Scheduler.now + Math.max(0, delay);
        for (String part : msg.replace("{name}", p.getName().getString()).split("\n")) {
            if (part.isBlank()) continue;
            long send = Math.max(at, busyUntil) + typing(part);
            busyUntil = send + 10;
            String text = "<The Knocker> " + part.trim();
            Scheduler.later((int) Math.max(1, send - Scheduler.now), () -> server.getPlayerManager().broadcast(Text.literal(text), false));
            at = send;
        }
        return (int) Math.max(0, at - Scheduler.now);
    }

    public static void speak(ServerPlayerEntity p, JsonElement line, int tier) {
        if (line.isJsonArray()) {
            JsonArray a = line.getAsJsonArray();
            say(p, a.get(0).getAsString(), tier, 0);
            say(p, a.get(1).getAsString(), tier, 0);
        } else {
            say(p, line.getAsString(), tier, 0);
        }
    }

    public static void speakTier(ServerPlayerEntity p, String cat, int tier) {
        JsonObject r = obj("R");
        JsonArray base = r.has(cat) ? r.getAsJsonArray(cat).get(tier).getAsJsonArray() : new JsonArray();
        JsonElement line = Config.pick(cat, tier, base);
        if (line != null) speak(p, line, tier);
    }

    public static void respond(ServerPlayerEntity p, String cat, int tier, int gain) {
        speakTier(p, cat, tier);
        if (gain > 0) BondState.add(p, gain);
    }

    public static void sayTier(ServerPlayerEntity p, String key, int tier) {
        say(p, pickStr(arr(key).get(tier).getAsJsonArray()), tier, 0);
    }
}
