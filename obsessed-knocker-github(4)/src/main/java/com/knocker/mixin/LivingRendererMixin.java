package com.knocker.mixin;

import com.knocker.client.CutsceneClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingRendererMixin {
    @Unique
    private float[] knocker$saved;

    @Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("HEAD"))
    private void knocker$lock(LivingEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider v, int light, CallbackInfo ci) {
        knocker$saved = null;
        if (!(e instanceof AbstractClientPlayerEntity)) return;
        Float lock = CutsceneClient.lockYaw(e.getUuid());
        if (lock == null) return;
        knocker$saved = new float[]{e.bodyYaw, e.prevBodyYaw, e.headYaw, e.prevHeadYaw};
        e.bodyYaw = lock;
        e.prevBodyYaw = lock;
        e.headYaw = lock;
        e.prevHeadYaw = lock;
    }

    @Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("RETURN"))
    private void knocker$unlock(LivingEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider v, int light, CallbackInfo ci) {
        if (knocker$saved == null) return;
        e.bodyYaw = knocker$saved[0];
        e.prevBodyYaw = knocker$saved[1];
        e.headYaw = knocker$saved[2];
        e.prevHeadYaw = knocker$saved[3];
        knocker$saved = null;
    }
}
