package com.knocker;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;

public class ModEntities {
    public static final EntityType<KnockerEntity> KNOCKER = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(KnockerMod.ID, "obsesion_for_you"),
            FabricEntityTypeBuilder.createMob()
                    .entityFactory(KnockerEntity::new)
                    .spawnGroup(SpawnGroup.MONSTER)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.8f))
                    .fireImmune()
                    .trackRangeBlocks(128)
                    .spawnRestriction(SpawnRestriction.Location.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, KnockerEntity::canSpawn)
                    .build());

    public static final EntityType<PetRockEntity> PET_ROCK = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(KnockerMod.ID, "pet_rock"),
            FabricEntityTypeBuilder.createMob()
                    .entityFactory(PetRockEntity::new)
                    .spawnGroup(SpawnGroup.MISC)
                    .dimensions(EntityDimensions.fixed(0.8f, 0.5f))
                    .build());

    public static void init() {
        FabricDefaultAttributeRegistry.register(KNOCKER, KnockerEntity.attributes());
        FabricDefaultAttributeRegistry.register(PET_ROCK, PetRockEntity.attributes());
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, KNOCKER, 30, 1, 1);
    }
}
