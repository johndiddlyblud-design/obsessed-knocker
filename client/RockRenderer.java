package com.knocker.client;

import com.knocker.PetRockEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class RockRenderer extends GeoEntityRenderer<PetRockEntity> {
    public RockRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new RockModel());
        shadowRadius = 0.3f;
    }
}
