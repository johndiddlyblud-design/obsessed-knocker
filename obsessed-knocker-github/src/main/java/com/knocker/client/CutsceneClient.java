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
import com.knocker.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.option.Perspective;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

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

    private static final java.util.Map<ModelPart, float[]> BASE = new java.util.WeakHashMap<>();
    private static final double[] ZERO = {0, 0, 0};

    public static void reset(ModelPart... parts) {
        for (ModelPart p : parts) {
            float[] b = BASE.get(p);
            if (b == null) BASE.put(p, new float[]{p.pivotX, p.pivotY, p.pivotZ});
            else p.setPivot(b[0], b[1], b[2]);
        }
    }
    private static final float RAD = (float) (Math.PI / 180);

    private static Matrix4f local(JsonObject bones, String name, double t, float px, float py, float pz, boolean pos) {
        double[] r = bones.has(name) ? sample(bones.getAsJsonArray(name), t) : ZERO;
        double[] p = pos && bones.has(name + "Pos") ? sample(bones.getAsJsonArray(name + "Pos"), t) : ZERO;
        return new Matrix4f().translate(px + (float) p[0], py - (float) p[1], pz + (float) p[2])
                .rotateZYX((float) r[2] * RAD * SIGN_Z, (float) r[1] * RAD * SIGN_Y, (float) r[0] * RAD * SIGN_X)
                .translate(-px, -py, -pz);
    }

    private static void place(ModelPart part, Matrix4f w, float px, float py, float pz) {
        Vector3f p = w.transformPosition(new Vector3f(px, py, pz));
        Vector3f e = w.getNormalizedRotation(new Quaternionf()).getEulerAnglesZYX(new Vector3f());
        part.setPivot(p.x, p.y, p.z);
        part.pitch = e.x;
        part.yaw = e.y;
        part.roll = e.z;
    }

    public static boolean apply(UUID id, ModelPart head, ModelPart body, ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg) {
        Active a = ACTIVE.get(id);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (a == null || mc.world == null || !anims.has(a.anim())) return false;
        double t = (time(mc) - a.start()) / 20.0;
        JsonObject anim = anims.getAsJsonObject(a.anim());
        JsonObject bones = anim.getAsJsonObject("bones");
        boolean tree = !anim.has("mode") || !Config.scenePose().equals("flat");
        Matrix4f root = local(bones, "root", t, 0, 24, 0, true);
        if (a.anim().contains("escena")) root = new Matrix4f().translate(0, -(float) (Config.sceneUp() * 16), 0).mul(root);
        Matrix4f waist = tree ? new Matrix4f(root).mul(local(bones, "waist", t, 0, 12, 0, true)) : root;
        Matrix4f torso = tree ? new Matrix4f(waist).mul(local(bones, "body", t, 0, 0, 0, true)) : new Matrix4f(root).mul(local(bones, "body", t, 0, 0, 0, false));
        Matrix4f upper = tree ? torso : root;
        place(body, torso, 0, 0, 0);
        place(head, new Matrix4f(upper).mul(local(bones, "head", t, 0, 0, 0, tree)), 0, 0, 0);
        place(rightArm, new Matrix4f(upper).mul(local(bones, "rightArm", t, -5, 2, 0, tree)), -5, 2, 0);
        place(leftArm, new Matrix4f(upper).mul(local(bones, "leftArm", t, 5, 2, 0, tree)), 5, 2, 0);
        place(rightLeg, new Matrix4f(root).mul(local(bones, "rightLeg", t, -1.9f, 12, 0, tree)), -1.9f, 12, 0);
        place(leftLeg, new Matrix4f(root).mul(local(bones, "leftLeg", t, 1.9f, 12, 0, tree)), 1.9f, 12, 0);
        return true;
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
