package com.knocker.client;

import com.knocker.ModEntities;
import com.knocker.Net;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class KnockerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.KNOCKER, KnockerRenderer::new);
        EntityRendererRegistry.register(ModEntities.PET_ROCK, RockRenderer::new);
        CutsceneClient.load();
        ClientTickEvents.END_CLIENT_TICK.register(CutsceneClient::tick);
        ClientPlayNetworking.registerGlobalReceiver(Net.MENU, (client, handler, buf, sender) -> {
            String title = buf.readString();
            String body = buf.readString();
            int n = buf.readVarInt();
            List<String> labels = new ArrayList<>();
            for (int i = 0; i < n; i++) labels.add(buf.readString());
            client.execute(() -> client.setScreen(new MenuScreen(title, body, labels)));
        });
        ClientPlayNetworking.registerGlobalReceiver(Net.CONFIG_OPEN, (client, handler, buf, sender) -> client.execute(() -> client.setScreen(new ConfigScreen(null))));
        ClientPlayNetworking.registerGlobalReceiver(Net.SHAKE, (client, handler, buf, sender) -> {
            int ticks = buf.readVarInt();
            float amp = buf.readFloat();
            client.execute(() -> CutsceneClient.shake(ticks, amp));
        });
        ClientPlayNetworking.registerGlobalReceiver(Net.VIGNETTE, (client, handler, buf, sender) -> {
            int ticks = buf.readVarInt();
            client.execute(() -> CutsceneClient.vignette(ticks));
        });
        HudRenderCallback.EVENT.register((ctx, delta) -> CutsceneClient.hud(ctx));
        ClientPlayNetworking.registerGlobalReceiver(Net.CODE_OPEN, (client, handler, buf, sender) -> client.execute(() -> client.setScreen(new CodeScreen())));
        ClientPlayNetworking.registerGlobalReceiver(Net.CUTSCENE, (client, handler, buf, sender) -> {
            UUID id = buf.readUuid();
            String anim = buf.readString();
            int ticks = buf.readVarInt();
            float yaw = buf.readFloat();
            client.execute(() -> CutsceneClient.start(id, anim, ticks, yaw));
        });
    }
}
