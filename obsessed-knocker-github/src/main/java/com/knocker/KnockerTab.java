package com.knocker;

import com.mojang.authlib.GameProfile;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRemoveS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public class KnockerTab {
    private static final UUID ID = UUID.fromString("5c5cdd9a-4b4e-4b4b-9c4b-000000004b4b");
    private static final GameProfile PROFILE = new GameProfile(ID, "The Knocker");
    private static final Set<UUID> LOADED = new HashSet<>();
    private static ServerPlayerEntity fake;

    public static GameProfile profile() {
        return LOADED.isEmpty() ? null : PROFILE;
    }

    private static PlayerListS2CPacket add(MinecraftServer server) {
        if (fake == null) fake = new ServerPlayerEntity(server, server.getOverworld(), PROFILE);
        return new PlayerListS2CPacket(EnumSet.of(PlayerListS2CPacket.Action.ADD_PLAYER, PlayerListS2CPacket.Action.UPDATE_LISTED, PlayerListS2CPacket.Action.UPDATE_LATENCY, PlayerListS2CPacket.Action.UPDATE_GAME_MODE), List.of(fake));
    }

    public static void init() {
        ServerEntityEvents.ENTITY_LOAD.register((e, w) -> {
            if (e instanceof KnockerEntity && LOADED.add(e.getUuid()) && LOADED.size() == 1) w.getServer().getPlayerManager().sendToAll(add(w.getServer()));
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((e, w) -> {
            if (e instanceof KnockerEntity && LOADED.remove(e.getUuid()) && LOADED.isEmpty()) w.getServer().getPlayerManager().sendToAll(new PlayerRemoveS2CPacket(List.of(ID)));
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!LOADED.isEmpty()) handler.player.networkHandler.sendPacket(add(server));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            LOADED.clear();
            fake = null;
        });
    }
}
