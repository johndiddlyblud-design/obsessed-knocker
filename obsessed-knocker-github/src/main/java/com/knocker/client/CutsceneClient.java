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

    static double time(MinecraftClient mc) {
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

    public static double[] sample(JsonArray kf, double t) {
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

    private static final Map<ModelPart, float[]> BASE = new java.util.WeakHashMap<>();

    public static void reset(ModelPart... parts) {
        for (ModelPart p : parts) {
            float[] b = BASE.get(p);
            if (b == null) BASE.put(p, new float[]{p.pivotX, p.pivotY, p.pivotZ});
            else p.setPivot(b[0], b[1], b[2]);
            p.pitch = 0;
            p.yaw = 0;
            p.roll = 0;
        }
    }

    private static boolean legacy(JsonObject anim) {
        return anim.has("mode") && anim.get("mode").getAsString().equals("flat");
    }

    public static boolean apply(UUID id, ModelPart head, ModelPart body, ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg) {
        Active a = ACTIVE.get(id);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (a == null || mc.world == null || !anims.has(a.anim())) return false;
        double t = (time(mc) - a.start()) / 20.0;
        JsonObject anim = anims.getAsJsonObject(a.anim());
        JsonObject bones = anim.getAsJsonObject("bones");
        if (legacy(anim)) LegacyScenePose.apply(bones, t, head, body, rightArm, leftArm, rightLeg, leftLeg);
        else TreeScenePose.apply(bones, t, a.anim().contains("escena"), head, body, rightArm, leftArm, rightLeg, leftLeg);
        return true;
    }

    public static float[] legacyRoot(UUID id) {
        Active a = ACTIVE.get(id);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (a == null || mc.world == null || !anims.has(a.anim()) || !legacy(anims.getAsJsonObject(a.anim()))) return null;
        return LegacyScenePose.root(anims.getAsJsonObject(a.anim()).getAsJsonObject("bones"), (time(mc) - a.start()) / 20.0);
    }

    public static Float lockYaw(UUID id) {
        Active a = ACTIVE.get(id);
        return a == null ? null : a.yaw();
    }

    public static boolean localActive() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && ACTIVE.containsKey(mc.player.getUuid());
    }

    public static double zoom() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return 1;
        Active a = ACTIVE.get(mc.player.getUuid());
        int at = a == null ? -1 : a.anim().indexOf("escena");
        if (at < 0 || !com.knocker.Config.zoomScene(a.anim().charAt(at + 6) - '0')) return 1;
        double u = Math.min(1, Math.max(0, (time(mc) - a.start()) / a.length()));
        return 1 - 0.2 * Math.sin(Math.PI * u);
    }

    private static double shakeStart;
    private static double shakeLen;
    private static float shakeAmp;

    public static void shake(int ticks, float amp) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        shakeStart = time(mc);
        shakeLen = ticks;
        shakeAmp = amp;
    }

    public static float[] shakeOffset() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (shakeLen <= 0 || mc.world == null) return null;
        double t = time(mc) - shakeStart;
        if (t >= shakeLen) {
            shakeLen = 0;
            return null;
        }
        float k = (float) (1 - t / shakeLen) * shakeAmp;
        return new float[]{(float) Math.sin(t * 3.7) * k, (float) Math.cos(t * 4.9) * k};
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
