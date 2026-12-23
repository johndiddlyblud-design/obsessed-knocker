package com.knocker;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Config {
    private static final Logger LOG = LoggerFactory.getLogger("knocker");

    private record Phrase(String id, List<String> say, String match, List<Pattern> regex, List<String> replies, Map<Integer, List<String>> tierReplies, List<String> actions, int bond, int minBond, int maxBond, int cooldown, boolean anywhere, boolean menu, String label) {}

    private record Edit(boolean replace, List<String> replies, Map<Integer, List<String>> tiers) {}

    private static List<Phrase> phrases = List.of();
    private static Map<String, Edit> overrides = Map.of();
    private static final Map<String, Long> COOLDOWN = new HashMap<>();
    private static long modified;
    private static Set<Integer> honey = Set.of(1);
    private static Set<Integer> zoom = Set.of(1);

    public static boolean honeyScene(int n) {
        return honey.contains(n);
    }

    public static boolean zoomScene(int n) {
        return zoom.contains(n);
    }

    private static Set<Integer> ints(JsonObject o, String k, Set<Integer> def) {
        if (!o.has(k) || !o.get(k).isJsonArray()) return def;
        Set<Integer> s = new HashSet<>();
        o.getAsJsonArray(k).forEach(e -> s.add(e.getAsInt()));
        return s;
    }

    private static double sForward;
    private static double sSide;
    private static double sUp;
    private static double sRotate;
    private static double iX;
    private static double iY = -0.1;
    private static double iZ;
    private static double iPitch = -90;
    private static boolean hauntAuto = true;

    public static double sceneForward() {
        return sForward;
    }

    public static double sceneSide() {
        return sSide;
    }

    public static double sceneUp() {
        return sUp;
    }

    public static double sceneRotate() {
        return sRotate;
    }

    public static double itemX() {
        return iX;
    }

    public static double itemY() {
        return iY;
    }

    public static double itemZ() {
        return iZ;
    }

    public static double itemPitch() {
        return iPitch;
    }

    private static double num(JsonObject o, String k, double def) {
        return o.has(k) ? o.get(k).getAsDouble() : def;
    }

    public static JsonObject readRoot() {
        load();
        try {
            return JsonParser.parseString(Files.readString(file())).getAsJsonObject();
        } catch (Exception e) {
            return new JsonObject();
        }
    }

    public static void save(JsonObject root) {
        try {
            Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(root));
        } catch (IOException e) {
            LOG.warn("Could not save Knocker config: {}", e.toString());
        }
        load();
    }
    private static int hauntGap = 1800;

    public static boolean hauntAuto() {
        return hauntAuto;
    }

    public static int hauntGap() {
        return hauntGap;
    }

    private static final String DEFAULT = """
            {
              "_help": "Edit and save this file while the game runs; it reloads on its own (or use /knocker reload). Keys starting with _ are ignored.",
              "haunting": {"auto": true, "gap": 1800},
              "scenes": {"forward": 0.0, "side": 0.0, "up": 0.0, "rotate": 0.0, "honey": [1], "zoom": [1]},
              "render": {"itemX": 0.0, "itemY": -0.1, "itemZ": 0.0, "itemPitch": -90.0},
              "phrases": [],
              "overrides": {},
              "_examples": {
                "phrases": [
                  {
                    "id": "take_a_break",
                    "say": ["take a break", "rest for a bit"],
                    "match": "contains",
                    "replies": ["Fine. Just for a moment."],
                    "tierReplies": {"3": ["Anything for you, {name}."]},
                    "actions": ["sit", "bond:1"],
                    "minBond": 0,
                    "maxBond": 500,
                    "cooldown": 100,
                    "anywhere": false,
                    "menu": true,
                    "label": "Take a break",
                    "enabled": true
                  }
                ],
                "overrides": {
                  "whoAreYou": {"mode": "add", "replies": ["Someone who has been waiting for you."], "tiers": {"3": ["Yours, {name}."]}}
                },
                "_match": "contains (default) = the phrase appears as whole words in your message; exact = the whole message equals it; regex = Java regex tested against your lowercase message without punctuation.",
                "_actions": "sit, stand, follow, stopfollow, come, guard, hug, pet, hand, dance, wait, scene or scene:1/2/3, lie, blackbed, jump, swing, stalk, rush, steal, burn, sneak, crawl, standup, calm, category:NAME, say:TEXT, bond:+N, command:SERVER_COMMAND",
                "_notes": "replies and say accept a single string or a list. tierReplies keys are bond tiers 0-3 and override replies for that tier. overrides mode add = extra lines mixed into the built-in ones, replace = only your lines. Text in replies can use {name}. Actions run after his reply finishes typing. command: runs with full permissions."
              }
            }
            """;

    public static void init() {
        load();
        Scheduler.every(100, server -> {
            try {
                if (Files.getLastModifiedTime(file()).toMillis() != modified) {
                    String err = load();
                    if (err != null) LOG.warn("Knocker config not reloaded: {}", err);
                }
            } catch (IOException ignored) {
            }
        });
        CommandRegistrationCallback.EVENT.register((d, ra, env) -> d.register(CommandManager.literal("knocker")
                .then(CommandManager.literal("reload").executes(ctx -> {
                    String err = load();
                    ctx.getSource().sendFeedback(() -> Text.literal(err == null ? "Knocker config reloaded." : "Knocker config error: " + err), false);
                    return 1;
                }))
                .then(CommandManager.literal("config").executes(ctx -> {
                    String v = FabricLoader.getInstance().getModContainer("knocker").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
                    ctx.getSource().sendFeedback(() -> Text.literal("Obsessed Knocker " + v + " | config file: " + file().toAbsolutePath()), false);
                    if (ctx.getSource().getEntity() instanceof ServerPlayerEntity sp) ServerPlayNetworking.send(sp, Net.CONFIG_OPEN, PacketByteBufs.create());
                    return 1;
                }))));
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("knocker.json");
    }

    private static List<String> strings(JsonElement e) {
        List<String> l = new ArrayList<>();
        if (e == null || e.isJsonNull()) return l;
        if (e.isJsonArray()) e.getAsJsonArray().forEach(x -> l.add(x.getAsString()));
        else l.add(e.getAsString());
        return l;
    }

    private static Map<Integer, List<String>> tiers(JsonElement e) {
        Map<Integer, List<String>> m = new HashMap<>();
        if (e != null && e.isJsonObject()) e.getAsJsonObject().entrySet().forEach(en -> m.put(Integer.parseInt(en.getKey()), strings(en.getValue())));
        return m;
    }

    public static String load() {
        try {
            Path f = file();
            if (!Files.exists(f)) {
                Files.createDirectories(f.getParent());
                Files.writeString(f, DEFAULT);
            }
            modified = Files.getLastModifiedTime(f).toMillis();
            JsonObject root = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            List<Phrase> ps = new ArrayList<>();
            int n = 0;
            if (root.has("phrases")) {
                for (JsonElement e : root.getAsJsonArray("phrases")) {
                    JsonObject o = e.getAsJsonObject();
                    n++;
                    if (o.has("enabled") && !o.get("enabled").getAsBoolean()) continue;
                    String match = o.has("match") ? o.get("match").getAsString().toLowerCase() : "contains";
                    List<String> say = new ArrayList<>();
                    List<Pattern> regex = new ArrayList<>();
                    for (String s : strings(o.get("say"))) {
                        if (match.equals("regex")) regex.add(Pattern.compile(s));
                        else say.add(ChatHandler.norm(s));
                    }
                    String id = o.has("id") ? o.get("id").getAsString() : "phrase" + n;
                    String label = o.has("label") ? o.get("label").getAsString() : id;
                    ps.add(new Phrase(id, say, match, regex, strings(o.get("replies")), tiers(o.get("tierReplies")), strings(o.get("actions")),
                            o.has("bond") ? o.get("bond").getAsInt() : 0, o.has("minBond") ? o.get("minBond").getAsInt() : 0, o.has("maxBond") ? o.get("maxBond").getAsInt() : 500,
                            o.has("cooldown") ? o.get("cooldown").getAsInt() : 0, o.has("anywhere") && o.get("anywhere").getAsBoolean(), o.has("menu") && o.get("menu").getAsBoolean(), label));
                }
            }
            Map<String, Edit> ov = new HashMap<>();
            if (root.has("overrides")) {
                root.getAsJsonObject("overrides").entrySet().forEach(en -> {
                    JsonObject o = en.getValue().getAsJsonObject();
                    ov.put(en.getKey(), new Edit(o.has("mode") && o.get("mode").getAsString().equalsIgnoreCase("replace"), strings(o.get("replies")), tiers(o.get("tiers"))));
                });
            }
            JsonObject hg = root.has("haunting") ? root.getAsJsonObject("haunting") : new JsonObject();
            hauntAuto = !hg.has("auto") || hg.get("auto").getAsBoolean();
            hauntGap = hg.has("gap") ? hg.get("gap").getAsInt() : 1800;
            JsonObject sc = root.has("scenes") ? root.getAsJsonObject("scenes") : new JsonObject();
            sForward = num(sc, "forward", 0);
            sSide = num(sc, "side", 0);
            sUp = num(sc, "up", 0);
            sRotate = num(sc, "rotate", 0);
            honey = ints(sc, "honey", Set.of(1));
            zoom = ints(sc, "zoom", Set.of(1));
            JsonObject rn = root.has("render") ? root.getAsJsonObject("render") : new JsonObject();
            iX = num(rn, "itemX", 0);
            iY = num(rn, "itemY", -0.1);
            iZ = num(rn, "itemZ", 0);
            iPitch = num(rn, "itemPitch", -90);
            phrases = ps;
            overrides = ov;
            return null;
        } catch (Exception e) {
            return e.getMessage() == null ? e.toString() : e.getMessage();
        }
    }

    public static JsonElement pick(String cat, int tier, JsonArray base) {
        Edit o = overrides.get(cat);
        List<JsonElement> pool = new ArrayList<>();
        if (o == null || !o.replace()) base.forEach(pool::add);
        if (o != null) {
            List<String> extra = o.tiers().getOrDefault(tier, o.replies());
            extra.forEach(s -> pool.add(new JsonPrimitive(s)));
            if (o.replace() && pool.isEmpty()) base.forEach(pool::add);
        }
        return pool.isEmpty() ? null : pool.get(Dialogue.RNG.nextInt(pool.size()));
    }

    public static List<String[]> menuEntries() {
        List<String[]> l = new ArrayList<>();
        for (Phrase p : phrases) if (p.menu()) l.add(new String[]{p.label(), p.id()});
        return l;
    }

    private static boolean matches(Phrase ph, String text) {
        if (ph.match().equals("regex")) return ph.regex().stream().anyMatch(r -> r.matcher(text).find());
        for (String s : ph.say()) {
            if (s.isEmpty()) continue;
            if (ph.match().equals("exact") ? text.equals(s) : (" " + text + " ").contains(" " + s + " ")) return true;
        }
        return false;
    }

    public static boolean dispatch(ServerPlayerEntity p, String text, boolean near) {
        for (Phrase ph : phrases) {
            if ((!near && !ph.anywhere()) || !matches(ph, text)) continue;
            if (check(p, ph)) {
                run(p, ph);
                return true;
            }
        }
        return false;
    }

    private static boolean check(ServerPlayerEntity p, Phrase ph) {
        int b = BondState.bond(p);
        if (b < ph.minBond() || b > ph.maxBond()) return false;
        String key = p.getUuid() + ph.id();
        if (Scheduler.now < COOLDOWN.getOrDefault(key, 0L)) return false;
        COOLDOWN.put(key, Scheduler.now + ph.cooldown());
        return true;
    }

    public static void runById(ServerPlayerEntity p, String id) {
        for (Phrase ph : phrases) {
            if (ph.id().equals(id) && check(p, ph)) {
                run(p, ph);
                return;
            }
        }
    }

    private static void run(ServerPlayerEntity p, Phrase ph) {
        int tier = BondState.tier(p);
        List<String> pool = ph.tierReplies().getOrDefault(tier, ph.replies());
        int delay = pool.isEmpty() ? 0 : Dialogue.say(p, pool.get(Dialogue.RNG.nextInt(pool.size())), tier, 0);
        if (ph.bond() != 0) BondState.add(p, ph.bond());
        if (!ph.actions().isEmpty()) Scheduler.later(Math.max(1, delay), () -> ph.actions().forEach(a -> action(p, a)));
    }

    private static void action(ServerPlayerEntity p, String raw) {
        int i = raw.indexOf(':');
        String name = (i < 0 ? raw : raw.substring(0, i)).trim().toLowerCase();
        String arg = i < 0 ? "" : raw.substring(i + 1).trim();
        KnockerEntity k = Knockers.nearest(p, 64);
        try {
            switch (name) {
                case "sit" -> {
                    if (k != null) {
                        k.setSitting(true);
                        k.sitUntil = Scheduler.now + 2400;
                    }
                }
                case "stand" -> {
                    if (k != null) k.setSitting(false);
                }
                case "follow" -> BondState.flag(p, "k_nofollow", false);
                case "stopfollow" -> BondState.flag(p, "k_nofollow", true);
                case "come" -> Talk.bring(p, 3);
                case "guard" -> {
                    KnockerEntity g = Talk.bring(p, 2);
                    if (g != null) Cutscenes.guardian(g);
                }
                case "hug", "pet", "hand", "dance", "wait" -> Cutscenes.run(p, name);
                case "scene" -> Cutscenes.runScene(p, arg.isEmpty() ? -1 : Integer.parseInt(arg) - 1);
                case "stalk", "rush", "steal", "burn" -> {
                    if (k != null) Behaviors.start(k, p, name);
                }
                case "sneak", "crawl", "standup" -> {
                    if (k != null) {
                        k.setState(name.equals("sneak") ? 1 : name.equals("crawl") ? 2 : 0);
                        k.stateUntil = 0;
                    }
                }
                case "calm" -> {
                    if (k != null) k.mode = "";
                }
                case "lie" -> BedSystem.sendToBed(p);
                case "blackbed" -> BedSystem.placeBlackBed(p, false);
                case "jump" -> {
                    if (k != null && k.isOnGround()) k.setVelocity(k.getVelocity().x, 0.42, k.getVelocity().z);
                }
                case "swing" -> {
                    if (k != null) k.swingHand(Hand.MAIN_HAND);
                }
                case "category" -> Talk.category(p, arg);
                case "say" -> Dialogue.say(p, arg, BondState.tier(p), 0);
                case "bond" -> BondState.add(p, Integer.parseInt(arg.replace("+", "")));
                case "command" -> p.server.getCommandManager().executeWithPrefix(p.getCommandSource().withLevel(4).withSilent(), arg.startsWith("/") ? arg.substring(1) : arg);
                default -> LOG.warn("Unknown Knocker action: {}", raw);
            }
        } catch (Exception e) {
            LOG.warn("Knocker action failed ({}): {}", raw, e.toString());
        }
    }
}
