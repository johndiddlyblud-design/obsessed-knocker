package com.knocker.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.knocker.Config;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;

public class ConfigScreen extends FormScreen {
    public ConfigScreen(Screen parent) {
        this(parent, Config.readRoot());
    }

    private ConfigScreen(Screen parent, JsonObject root) {
        super("Obsessed Knocker", parent, s -> main(s, root));
    }

    private static void main(FormScreen s, JsonObject root) {
        JsonObject h = obj(root, "haunting");
        s.toggle("Night behaviours", () -> bool(h, "auto", true), v -> h.addProperty("auto", v));
        s.field("Minimum ticks between behaviours", number(h, "gap", 1800), numberSetter(h, "gap", true));
        JsonObject sc = obj(root, "scenes");
        s.field("Scene: player forward offset (blocks)", number(sc, "forward", 0), numberSetter(sc, "forward", false));
        s.field("Scene: player sideways offset (blocks)", number(sc, "side", 0), numberSetter(sc, "side", false));
        s.field("Scene: player height offset (blocks)", number(sc, "up", 0), numberSetter(sc, "up", false));
        s.field("Scene: player turn (degrees)", number(sc, "rotate", 0), numberSetter(sc, "rotate", false));
        s.cycle("Scene 1 and 3 pose", List.of("tree", "flat"), () -> str(sc, "pose", "tree"), v -> sc.addProperty("pose", v));
        JsonObject r = obj(root, "render");
        s.field("Held item: sideways", number(r, "itemX", 0), numberSetter(r, "itemX", false));
        s.field("Held item: up/down", number(r, "itemY", -0.1), numberSetter(r, "itemY", false));
        s.field("Held item: forward/back", number(r, "itemZ", 0), numberSetter(r, "itemZ", false));
        s.field("Held item: tilt (degrees)", number(r, "itemPitch", -90), numberSetter(r, "itemPitch", false));
        s.button("Custom phrases (" + arr(root, "phrases").size() + ")", () -> s.open(new FormScreen("Custom phrases", s, p -> phrases(p, root))));
        s.button("Edit his built-in replies (" + obj(root, "overrides").size() + ")", () -> s.open(new FormScreen("Built-in replies", s, p -> overrides(p, root))));
        s.button("Save and close", () -> {
            Config.save(root);
            s.close();
        });
        s.button("Cancel", s::close);
    }

    private static void phrases(FormScreen p, JsonObject root) {
        JsonArray a = arr(root, "phrases");
        for (int i = 0; i < a.size(); i++) {
            JsonObject ph = a.get(i).getAsJsonObject();
            String say = join(ph, "say");
            p.button(str(ph, "id", "phrase") + "  -  " + (say.length() > 30 ? say.substring(0, 30) + "..." : say), () -> p.open(new FormScreen("Edit phrase", p, e -> phrase(e, a, ph))));
        }
        p.button("+ Add new phrase", () -> {
            JsonObject n = new JsonObject();
            n.addProperty("id", "phrase" + (a.size() + 1));
            n.add("say", new JsonArray());
            n.add("replies", new JsonArray());
            n.add("actions", new JsonArray());
            a.add(n);
            p.open(new FormScreen("Edit phrase", p, e -> phrase(e, a, n)));
        });
        p.button("Back", p::close);
    }

    private static void phrase(FormScreen e, JsonArray a, JsonObject ph) {
        e.field("Name (unique id)", str(ph, "id", ""), v -> ph.addProperty("id", v));
        e.toggle("Enabled", () -> bool(ph, "enabled", true), v -> ph.addProperty("enabled", v));
        e.field("When you say (separate with |)", join(ph, "say"), v -> setList(ph, "say", v));
        e.cycle("Match", List.of("contains", "exact", "regex"), () -> str(ph, "match", "contains"), v -> ph.addProperty("match", v));
        e.field("He replies (separate with |)", join(ph, "replies"), v -> setList(ph, "replies", v));
        e.field("He does (separate with |, see README)", join(ph, "actions"), v -> setList(ph, "actions", v));
        e.field("Bond change", number(ph, "bond", 0), numberSetter(ph, "bond", true));
        e.field("Minimum bond", number(ph, "minBond", 0), numberSetter(ph, "minBond", true));
        e.field("Maximum bond", number(ph, "maxBond", 500), numberSetter(ph, "maxBond", true));
        e.field("Cooldown (ticks)", number(ph, "cooldown", 0), numberSetter(ph, "cooldown", true));
        e.toggle("Works from anywhere", () -> bool(ph, "anywhere", false), v -> ph.addProperty("anywhere", v));
        e.toggle("Show in his menu", () -> bool(ph, "menu", false), v -> ph.addProperty("menu", v));
        e.field("Menu button text", str(ph, "label", ""), v -> ph.addProperty("label", v));
        e.button("Delete this phrase", () -> {
            for (int i = 0; i < a.size(); i++) {
                if (a.get(i) == ph) {
                    a.remove(i);
                    break;
                }
            }
            e.close();
        });
        e.button("Done", e::close);
    }

    private static void overrides(FormScreen p, JsonObject root) {
        JsonObject ov = obj(root, "overrides");
        for (String key : new ArrayList<>(ov.keySet())) p.button(key, () -> p.open(new FormScreen("Replies: " + key, p, e -> override(e, ov, key))));
        p.button("+ Add category", () -> {
            String key = "category" + (ov.size() + 1);
            JsonObject n = new JsonObject();
            n.addProperty("mode", "add");
            n.add("replies", new JsonArray());
            ov.add(key, n);
            p.open(new FormScreen("Replies: " + key, p, e -> override(e, ov, key)));
        });
        p.button("Back", p::close);
    }

    private static void override(FormScreen e, JsonObject ov, String key) {
        JsonObject o = obj(ov, key);
        String[] name = {key};
        e.field("Category name (see README for the list)", key, v -> name[0] = v.trim());
        e.cycle("Mode", List.of("add", "replace"), () -> str(o, "mode", "add"), v -> o.addProperty("mode", v));
        e.field("Replies (separate with |)", join(o, "replies"), v -> setList(o, "replies", v));
        e.button("Delete", () -> {
            ov.remove(key);
            e.close();
        });
        e.button("Done", () -> {
            if (!name[0].isBlank() && !name[0].equals(key)) ov.add(name[0], ov.remove(key));
            e.close();
        });
    }
}
