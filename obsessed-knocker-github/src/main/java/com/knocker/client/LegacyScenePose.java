package com.knocker.client;

import com.google.gson.JsonObject;
import net.minecraft.client.model.ModelPart;

final class LegacyScenePose {
    private static final double[] ZERO = {0, 0, 0};

    private static void pose(ModelPart part, JsonObject bones, String name, double t) {
        if (!bones.has(name) && !name.equals("head")) return;
        double[] r = bones.has(name) ? CutsceneClient.sample(bones.getAsJsonArray(name), t) : ZERO;
        part.pitch = (float) Math.toRadians(r[0]) * CutsceneClient.SIGN_X;
        part.yaw = (float) Math.toRadians(r[1]) * CutsceneClient.SIGN_Y;
        part.roll = (float) Math.toRadians(r[2]) * CutsceneClient.SIGN_Z;
    }

    static void apply(JsonObject bones, double t, ModelPart head, ModelPart body, ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg) {
        pose(head, bones, "head", t);
        pose(body, bones, "body", t);
        pose(rightArm, bones, "rightArm", t);
        pose(leftArm, bones, "leftArm", t);
        pose(rightLeg, bones, "rightLeg", t);
        pose(leftLeg, bones, "leftLeg", t);
    }

    static float[] root(JsonObject bones, double t) {
        if (!bones.has("root") && !bones.has("rootPos")) return null;
        double[] r = bones.has("root") ? CutsceneClient.sample(bones.getAsJsonArray("root"), t) : ZERO;
        double[] p = bones.has("rootPos") ? CutsceneClient.sample(bones.getAsJsonArray("rootPos"), t) : ZERO;
        return new float[]{(float) p[0], (float) p[1], (float) p[2], (float) r[0], (float) r[1], (float) r[2]};
    }
}
