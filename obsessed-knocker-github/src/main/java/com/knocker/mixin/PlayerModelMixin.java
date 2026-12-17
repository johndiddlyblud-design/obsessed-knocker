package com.knocker.mixin;

import com.knocker.client.CutsceneClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
public abstract class PlayerModelMixin<T extends LivingEntity> extends BipedEntityModel<T> {
    @Shadow @Final public ModelPart leftSleeve;
    @Shadow @Final public ModelPart rightSleeve;
    @Shadow @Final public ModelPart leftPants;
    @Shadow @Final public ModelPart rightPants;
    @Shadow @Final public ModelPart jacket;

    protected PlayerModelMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void knocker$stand(T entity, float f, float g, float h, float i, float j, CallbackInfo ci) {
        CutsceneClient.reset(head, body, rightArm, leftArm, rightLeg, leftLeg);
        if (entity instanceof AbstractClientPlayerEntity p && CutsceneClient.lockYaw(p.getUuid()) != null) sneaking = false;
    }

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void knocker$pose(T entity, float f, float g, float h, float i, float j, CallbackInfo ci) {
        if (entity instanceof AbstractClientPlayerEntity p && CutsceneClient.apply(p.getUuid(), head, body, rightArm, leftArm, rightLeg, leftLeg)) {
            hat.copyTransform(head);
            jacket.copyTransform(body);
            leftSleeve.copyTransform(leftArm);
            rightSleeve.copyTransform(rightArm);
            leftPants.copyTransform(leftLeg);
            rightPants.copyTransform(rightLeg);
        }
    }
}
