package com.knocker.client;

import com.google.gson.JsonObject;
import com.knocker.Config;
import net.minecraft.client.model.ModelPart;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class TreeScenePose {
    private static final double[] ZERO = {0, 0, 0};
    private static final float RAD = (float) (Math.PI / 180);

    private static Matrix4f local(JsonObject bones, String name, double t, float px, float py, float pz) {
        double[] r = bones.has(name) ? CutsceneClient.sample(bones.getAsJsonArray(name), t) : ZERO;
        double[] p = bones.has(name + "Pos") ? CutsceneClient.sample(bones.getAsJsonArray(name + "Pos"), t) : ZERO;
        return new Matrix4f().translate(px + (float) p[0], py - (float) p[1], pz + (float) p[2])
                .rotateZYX((float) r[2] * RAD * CutsceneClient.SIGN_Z, (float) r[1] * RAD * CutsceneClient.SIGN_Y, (float) r[0] * RAD * CutsceneClient.SIGN_X)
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

    static void apply(JsonObject bones, double t, boolean scene, ModelPart head, ModelPart body, ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg) {
        Matrix4f root = local(bones, "root", t, 0, 24, 0);
        if (scene) root = new Matrix4f().translate(0, -(float) (Config.sceneUp() * 16), 0).mul(root);
        Matrix4f torso = new Matrix4f(root).mul(local(bones, "waist", t, 0, 12, 0)).mul(local(bones, "body", t, 0, 0, 0));
        place(body, torso, 0, 0, 0);
        place(head, new Matrix4f(torso).mul(local(bones, "head", t, 0, 0, 0)), 0, 0, 0);
        place(rightArm, new Matrix4f(torso).mul(local(bones, "rightArm", t, -5, 2, 0)), -5, 2, 0);
        place(leftArm, new Matrix4f(torso).mul(local(bones, "leftArm", t, 5, 2, 0)), 5, 2, 0);
        place(rightLeg, new Matrix4f(root).mul(local(bones, "rightLeg", t, -1.9f, 12, 0)), -1.9f, 12, 0);
        place(leftLeg, new Matrix4f(root).mul(local(bones, "leftLeg", t, 1.9f, 12, 0)), 1.9f, 12, 0);
    }
}
