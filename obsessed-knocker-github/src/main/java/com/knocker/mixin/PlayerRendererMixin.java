package com.knocker.mixin;

import com.knocker.client.CutsceneClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method = "getPositionOffset(Lnet/minecraft/client/network/AbstractClientPlayerEntity;F)Lnet/minecraft/util/math/Vec3d;", at = @At("HEAD"), cancellable = true)
    private void knocker$noCrouchOffset(AbstractClientPlayerEntity p, float delta, CallbackInfoReturnable<Vec3d> cir) {
        if (CutsceneClient.lockYaw(p.getUuid()) != null) cir.setReturnValue(Vec3d.ZERO);
    }

    @Inject(method = "setupTransforms(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;FFF)V", at = @At("TAIL"))
    private void knocker$root(AbstractClientPlayerEntity p, MatrixStack m, float f, float g, float h, CallbackInfo ci) {
        float[] r = CutsceneClient.root(p.getUuid());
        if (r == null) return;
        m.translate(-r[0] / 16f, r[1] / 16f, r[2] / 16f);
        float rad = (float) (Math.PI / 180);
        m.multiply(new Quaternionf().rotationZYX(r[5] * rad * CutsceneClient.SIGN_Z, -r[4] * rad * CutsceneClient.SIGN_Y, -r[3] * rad * CutsceneClient.SIGN_X));
    }
}
