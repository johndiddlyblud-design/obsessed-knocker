package com.knocker;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;

public class BondState extends PersistentState {
    public static final int MAX = 500;

    public static class Data {
        public int bond;
        public final Set<String> flags = new HashSet<>();
    }

    private final Map<UUID, Data> map = new HashMap<>();

    public static BondState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(BondState::fromNbt, BondState::new, "knocker_bond");
    }

    public static BondState fromNbt(NbtCompound nbt) {
        BondState s = new BondState();
        NbtCompound players = nbt.getCompound("players");
        for (String key : players.getKeys()) {
            NbtCompound d = players.getCompound(key);
            Data data = new Data();
            data.bond = d.getInt("bond");
            NbtList flags = d.getList("flags", NbtElement.STRING_TYPE);
            for (int i = 0; i < flags.size(); i++) data.flags.add(flags.getString(i));
            s.map.put(UUID.fromString(key), data);
        }
        return s;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtCompound players = new NbtCompound();
        map.forEach((id, data) -> {
            NbtCompound d = new NbtCompound();
            d.putInt("bond", data.bond);
            NbtList flags = new NbtList();
            data.flags.forEach(f -> flags.add(NbtString.of(f)));
            d.put("flags", flags);
            players.put(id.toString(), d);
        });
        nbt.put("players", players);
        return nbt;
    }

    private Data data(UUID id) {
        return map.computeIfAbsent(id, k -> new Data());
    }

    public static int bond(ServerPlayerEntity p) {
        return get(p.server).data(p.getUuid()).bond;
    }

    public static void set(ServerPlayerEntity p, int v) {
        BondState s = get(p.server);
        s.data(p.getUuid()).bond = Math.max(0, Math.min(MAX, v));
        s.markDirty();
    }

    public static void add(ServerPlayerEntity p, int n) {
        set(p, bond(p) + n);
    }

    public static int tier(int bond) {
        return bond >= 400 ? 3 : bond >= 250 ? 2 : bond >= 100 ? 1 : 0;
    }

    public static int tier(ServerPlayerEntity p) {
        return tier(bond(p));
    }

    public static boolean has(ServerPlayerEntity p, String flag) {
        return get(p.server).data(p.getUuid()).flags.contains(flag);
    }

    public static void flag(ServerPlayerEntity p, String flag, boolean on) {
        BondState s = get(p.server);
        Data d = s.data(p.getUuid());
        if (on ? d.flags.add(flag) : d.flags.remove(flag)) s.markDirty();
    }
}
