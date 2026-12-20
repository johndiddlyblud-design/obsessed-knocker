package com.knocker.client;

import com.knocker.Config;
import com.knocker.KnockerEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;
import software.bernie.geckolib.renderer.layer.ItemArmorGeoLayer;

public class KnockerRenderer extends GeoEntityRenderer<KnockerEntity> {
    public KnockerRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new KnockerModel());
        withScale(0.9375f);
        shadowRadius = 0.4f;
        addRenderLayer(new ItemArmorGeoLayer<>(this) {
            private EquipmentSlot slotFor(String bone) {
                return switch (bone) {
                    case "head" -> EquipmentSlot.HEAD;
                    case "body", "rightArm", "leftArm" -> EquipmentSlot.CHEST;
                    case "jacket", "rightLeg", "leftLeg" -> EquipmentSlot.LEGS;
                    case "rightPants", "leftPants" -> EquipmentSlot.FEET;
                    default -> null;
                };
            }

            @Override
            protected ItemStack getArmorItemForBone(GeoBone bone, KnockerEntity k) {
                EquipmentSlot s = slotFor(bone.getName());
                return s == null ? null : k.getEquippedStack(s);
            }

            @Override
            protected EquipmentSlot getEquipmentSlotForBone(GeoBone bone, ItemStack stack, KnockerEntity k) {
                EquipmentSlot s = slotFor(bone.getName());
                return s == null ? EquipmentSlot.CHEST : s;
            }

            @Override
            protected ModelPart getModelPartForBone(GeoBone bone, EquipmentSlot slot, ItemStack stack, KnockerEntity k, BipedEntityModel<?> base) {
                return switch (bone.getName()) {
                    case "head" -> base.head;
                    case "rightArm" -> base.rightArm;
                    case "leftArm" -> base.leftArm;
                    case "rightLeg", "rightPants" -> base.rightLeg;
                    case "leftLeg", "leftPants" -> base.leftLeg;
                    default -> base.body;
                };
            }
        });
        addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, KnockerEntity k) {
                return switch (bone.getName()) {
                    case "rightItem" -> k.getMainHandStack();
                    case "leftItem" -> k.getOffHandStack();
                    default -> null;
                };
            }

            @Override
            protected void renderStackForBone(MatrixStack poseStack, GeoBone bone, ItemStack stack, KnockerEntity k, VertexConsumerProvider bufferSource, float partialTick, int packedLight, int packedOverlay) {
                poseStack.translate(Config.itemX(), Config.itemY(), Config.itemZ());
                poseStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees((float) Config.itemPitch()));
                super.renderStackForBone(poseStack, bone, stack, k, bufferSource, partialTick, packedLight, packedOverlay);
            }

            @Override
            protected ModelTransformationMode getTransformTypeForStack(GeoBone bone, ItemStack stack, KnockerEntity k) {
                return bone.getName().equals("rightItem") ? ModelTransformationMode.THIRD_PERSON_RIGHT_HAND : ModelTransformationMode.THIRD_PERSON_LEFT_HAND;
            }
        });
    }

    @Override
    public boolean hasLabel(KnockerEntity e) {
        return MinecraftClient.isHudEnabled() && e.hasCustomName() && dispatcher.getSquaredDistanceToCamera(e) < 4096;
    }
}
