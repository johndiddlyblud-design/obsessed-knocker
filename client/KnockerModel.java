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

    @Override
    public void setCustomAnimations(KnockerEntity e, long id, AnimationState<KnockerEntity> state) {
        super.setCustomAnimations(e, id, state);
        EntityModelData d = state.getData(DataTickets.ENTITY_MODEL_DATA);
        float pitch = d.headPitch() * MathHelper.RADIANS_PER_DEGREE;
        CoreGeoBone head = getAnimationProcessor().getBone("head");
        if (head != null) {
            head.setRotX(pitch - (e.getState() == 1 ? 0.5f : 0));
            head.setRotY(d.netHeadYaw() * MathHelper.RADIANS_PER_DEGREE);
        }
        float swing = e.getHandSwingProgress(state.getPartialTick());
        if (swing <= 0) return;
        CoreGeoBone body = getAnimationProcessor().getBone("body");
        CoreGeoBone right = getAnimationProcessor().getBone("rightArm");
        CoreGeoBone left = getAnimationProcessor().getBone("leftArm");
        float by = MathHelper.sin(MathHelper.sqrt(swing) * (float) (Math.PI * 2)) * 0.2f;
        float f = 1 - swing;
        f *= f;
        f *= f;
        float g = MathHelper.sin((1 - f) * (float) Math.PI);
        float h = MathHelper.sin(swing * (float) Math.PI) * -(pitch - 0.7f) * 0.75f;
        if (body != null) body.setRotY(body.getRotY() + by);
        if (left != null) left.setRotX(left.getRotX() + by);
        if (right != null) {
            right.setRotX(right.getRotX() - (g * 1.2f + h));
            right.setRotY(right.getRotY() + by * 2);
            right.setRotZ(right.getRotZ() + MathHelper.sin(swing * (float) Math.PI) * -0.4f);
        }
    }
}
