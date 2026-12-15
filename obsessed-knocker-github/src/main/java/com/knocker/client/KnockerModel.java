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
        CoreGeoBone head = getAnimationProcessor().getBone("head");
        if (head == null) return;
        EntityModelData d = state.getData(DataTickets.ENTITY_MODEL_DATA);
        head.setRotX(d.headPitch() * MathHelper.RADIANS_PER_DEGREE);
        head.setRotY(d.netHeadYaw() * MathHelper.RADIANS_PER_DEGREE);
    }
}
