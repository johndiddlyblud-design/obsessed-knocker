package com.knocker.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.option.Perspective;

public class CutsceneClient {
    public static final float SIGN_X = 1f;
    public static final float SIGN_Y = 1f;
    public static final float SIGN_Z = 1f;

    private record Active(String anim, double start, double length, float yaw) {}

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();
    private static JsonObject anims;
    private static Perspective saved;

    public static void load() {
        try (InputStreamReader r = new InputStreamReader(CutsceneClient.class.getResourceAsStream("/assets/knocker/player_anims.json"), StandardCharsets.UTF_8)) {
            anims = JsonParser.parseReader(r).getAsJsonObject();
        } catch (Exception e) {
            anims = new JsonObject();
        }
    }

    private static double time(MinecraftClient mc) {
        return mc.world.getTime() + mc.getTickDelta();
    }

    public static void start(UUID id, String anim, int ticks, float yaw) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        ACTIVE.put(id, new Active(anim, time(mc), ticks, yaw));
        if (mc.player != null && mc.player.getUuid().equals(id) && saved == null) {
            saved = mc.options.getPerspective();
            mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
        }
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world == null) {
            ACTIVE.clear();
            return;
        }
        double now = time(mc);
        for (Iterator<Map.Entry<UUID, Active>> it = ACTIVE.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Active> en = it.next();
            if (now >= en.getValue().start() + en.getValue().length()) {
                it.remove();
                if (mc.player != null && mc.player.getUuid().equals(en.getKey()) && saved != null) {
                    mc.options.setPerspective(saved);
                    saved = null;
                }
            }
        }
    }

    private static double[] sample(JsonArray kf, double t) {
        double[] a = null;
        double[] b = null;
        double ta = 0;
        double tb = 0;
        for (JsonElement e : kf) {
            JsonArray k = e.getAsJsonArray();
            double kt = k.get(0).getAsDouble();
            double[] v = {k.get(1).getAsDouble(), k.get(2).getAsDouble(), k.get(3).getAsDouble()};
            if (kt <= t) {
                a = v;
                ta = kt;
            } else if (b == null) {
                b = v;
                tb = kt;
            }
        }
        if (a == null) return b;
        if (b == null) return a;
        double f = (t - ta) / (tb - ta);
        return new double[]{a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f};
    }

    private static void pose(ModelPart part, JsonObject bones, String name, double t) {
        if (part == null) return;
        double[] r = bones.has(name) ? sample(bones.getAsJsonArray(name), t) : new double[]{0, 0, 0};
        if (!bones.has(name) && !name.equals("head")) return;
        part.pitch = (float) Math.toRadians(r[0]) * SIGN_X;
        part.yaw = (float) Math.toRadians(r[1]) * SIGN_Y;
        part.roll = (float) Math.toRadians(r[2]) * SIGN_Z;
    }

    public static boolean apply(UUID id, ModelPart head, ModelPart body, ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg) {
        Active a = ACTIVE.get(id);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (a == null || mc.world == null || !anims.has(a.anim())) return false;
        double t = (time(mc) - a.start()) / 20.0;
        JsonObject bones = anims.getAsJsonObject(a.anim()).getAsJsonObject("bones");
        pose(head, bones, "head", t);
        pose(body, bones, "body", t);
        pose(rightArm, bones, "rightArm", t);
        pose(leftArm, bones, "leftArm", t);
        pose(rightLeg, bones, "rightLeg", t);
        pose(leftLeg, bones, "leftLeg", t);
        return true;
    }

    public static float[] root(UUID id) {
        Active a = ACTIVE.get(id);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (a == null || mc.world == null || !anims.has(a.anim())) return null;
        double t = (time(mc) - a.start()) / 20.0;
        JsonObject bones = anims.getAsJsonObject(a.anim()).getAsJsonObject("bones");
        if (!bones.has("root") && !bones.has("rootPos")) return null;
        double[] r = bones.has("root") ? sample(bones.getAsJsonArray("root"), t) : new double[]{0, 0, 0};
        double[] p = bones.has("rootPos") ? sample(bones.getAsJsonArray("rootPos"), t) : new double[]{0, 0, 0};
        return new float[]{(float) p[0], (float) p[1], (float) p[2], (float) r[0], (float) r[1], (float) r[2]};
    }

    public static Float lockYaw(UUID id) {
        Active a = ACTIVE.get(id);
        return a == null ? null : a.yaw();
    }

    public static boolean localActive() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && ACTIVE.containsKey(mc.player.getUuid());
    }

    private static double vignetteStart;
    private static double vignetteLen;

    public static void vignette(int ticks) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        vignetteStart = time(mc);
        vignetteLen = ticks;
    }

    public static void hud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (vignetteLen <= 0 || mc.world == null) return;
        double u = Math.min(1, (time(mc) - vignetteStart) / vignetteLen);
        double alpha = u >= 1 ? 1 : 0.92 * u * u;
        ctx.fill(0, 0, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), ((int) (alpha * 255) << 24));
    }
}
