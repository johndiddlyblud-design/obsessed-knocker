package com.knocker.mixin;

import com.knocker.KnockerTab;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerMetadata;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Inject(method = "createMetadataPlayers", at = @At("RETURN"), cancellable = true)
    private void knocker$listed(CallbackInfoReturnable<ServerMetadata.Players> cir) {
        GameProfile p = KnockerTab.profile();
        if (p == null || ((MinecraftServer) (Object) this).hideOnlinePlayers()) return;
        ServerMetadata.Players old = cir.getReturnValue();
        List<GameProfile> sample = new ArrayList<>(old.sample());
        sample.add(p);
        cir.setReturnValue(new ServerMetadata.Players(old.max(), old.online() + 1, sample));
    }
}
