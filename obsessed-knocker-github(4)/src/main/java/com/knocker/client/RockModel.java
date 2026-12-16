package com.knocker.client;

import com.knocker.KnockerMod;
import com.knocker.PetRockEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class RockModel extends GeoModel<PetRockEntity> {
    @Override
    public Identifier getModelResource(PetRockEntity e) {
        return new Identifier(KnockerMod.ID, "geo/entity/rock.geo.json");
    }

    @Override
    public Identifier getTextureResource(PetRockEntity e) {
        return new Identifier(KnockerMod.ID, "textures/entity/rock.png");
    }

    @Override
    public Identifier getAnimationResource(PetRockEntity e) {
        return new Identifier(KnockerMod.ID, "animations/entity/rock.animation.json");
    }
}
