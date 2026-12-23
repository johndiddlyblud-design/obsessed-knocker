package com.knocker.mixin;

import com.knocker.Knockers;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.SleepManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SleepManager.class)
public abstract class SleepManagerMixin {
    @Shadow
    private int total;

    @Shadow
    private int sleeping;

    @Inject(method = "update", at = @At("RETURN"))
    private void knocker$count(List<ServerPlayerEntity> players, CallbackInfoReturnable<Boolean> cir) {
        if (players.isEmpty()) return;
        int[] k = Knockers.sleepCount(players);
        total += k[0];
        sleeping += k[1];
    }
}
