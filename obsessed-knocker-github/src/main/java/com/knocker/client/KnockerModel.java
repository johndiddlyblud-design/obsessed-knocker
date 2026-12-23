package com.knocker.client;

import com.knocker.KnockerEntity;
import com.knocker.KnockerMod;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class KnockerModel extends GeoModel<KnockerEntity> {
    private static final String[] SKINS = {"knocker", "knockerx", "knockert", "knockers", "knockerm", "invisible"};

    @Override
    public Identifier getModelResource(KnockerEntity e) {
        return new Identifier(KnockerMod.ID, "geo/entity/knocker.geo.json");
    }

    @Override
    public Identifier getTextureResource(KnockerEntity e) {
        int v = Math.max(0, Math.min(SKINS.length - 1, e.getVariant()));
        return new Identifier(KnockerMod.ID, "textures/entity/knocker/" + SKINS[v] + ".png");
    }

    @Override
    public Identifier getAnimationResource(KnockerEntity e) {
        return new Identifier(KnockerMod.ID, "animations/entity/knocker.animation.json");
    }

    private static void add(CoreGeoBone b, float x) {
        if (b != null) b.setRotX(b.getRotX() + x);
    }

    @Override
    public void setCustomAnimations(KnockerEntity e, long id, AnimationState<KnockerEntity> state) {
        super.setCustomAnimations(e, id, state);
        EntityModelData d = state.getData(DataTickets.ENTITY_MODEL_DATA);
        float pt = state.getPartialTick();
        CoreGeoBone head = getAnimationProcessor().getBone("head");
        CoreGeoBone body = getAnimationProcessor().getBone("body");
        CoreGeoBone right = getAnimationProcessor().getBone("rightArm");
        CoreGeoBone left = getAnimationProcessor().getBone("leftArm");
        CoreGeoBone rightLeg = getAnimationProcessor().getBone("rightLeg");
        CoreGeoBone leftLeg = getAnimationProcessor().getBone("leftLeg");
        String anim = e.getAnim();
        if (head != null && (anim.isEmpty() || anim.equals("animation.knocker.lean"))) {
            head.setRotX(d.headPitch() * MathHelper.RADIANS_PER_DEGREE - (e.getState() == 1 ? 0.489f : 0));
            head.setRotY(d.netHeadYaw() * MathHelper.RADIANS_PER_DEGREE);
        }
        if (anim.isEmpty() && !e.isSitting() && e.getState() != 2 && e.lyingBed == null) {
            float dist = Math.min(e.limbAnimator.getSpeed(pt), 1f);
            float pos = e.limbAnimator.getPos(pt) * 0.6662f;
            add(right, MathHelper.cos(pos + (float) Math.PI) * dist);
            add(left, MathHelper.cos(pos) * dist);
            add(rightLeg, MathHelper.cos(pos) * 1.4f * dist);
            add(leftLeg, MathHelper.cos(pos + (float) Math.PI) * 1.4f * dist);
        }
        float t = e.getHandSwingProgress(pt);
        if (t <= 0) return;
        float s1 = MathHelper.sin((1 - (float) Math.pow(1 - t, 4)) * (float) Math.PI);
        float s2 = MathHelper.sin(t * (float) Math.PI);
        float arm = -(s1 * 1.2f + s2);
        if (body != null) body.setRotY(body.getRotY() + MathHelper.sin(MathHelper.sqrt(t) * (float) (Math.PI * 2)) * 0.2f);
        add(left, arm * 0.1745f);
        add(right, arm * 0.5236f);
        if (right != null && s1 != 0) right.setRotY(right.getRotY() + 1.5708f * s1 - 0.5236f);
    }
}
