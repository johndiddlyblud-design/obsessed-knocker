package com.knocker.client;

import com.knocker.KnockerEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class KnockerRenderer extends GeoEntityRenderer<KnockerEntity> {
    public KnockerRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new KnockerModel());
        withScale(0.9375f);
        shadowRadius = 0.4f;
    }
}
