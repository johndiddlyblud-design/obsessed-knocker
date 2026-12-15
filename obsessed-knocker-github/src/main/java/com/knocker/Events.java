package com.knocker;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public class Events {
    private static final Map<UUID, Long> AMBIENT_NEXT = new HashMap<>();
    private static final Map<UUID, Long> GIFT_NEXT = new HashMap<>();
    private static final Map<UUID, Long> GIFT_ASK = new HashMap<>();
    private static final Map<UUID, Long> ROCK_NEXT = new HashMap<>();

    public static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> giveWhisper(handler.player));
        ServerPlayerEvents.AFTER_RESPAWN.register((old, p, alive) -> {
            giveWhisper(p);
            if (BondState.has(p, "k_restore_creative")) {
                BondState.flag(p, "k_restore_creative", false);
                p.changeGameMode(net.minecraft.world.GameMode.CREATIVE);
            }
        });
        Scheduler.every(100, Events::slow);
        Scheduler.every(200, Events::gifts);
        Scheduler.every(200, Events::rocks);
    }

    private static void giveWhisper(ServerPlayerEntity p) {
        Scheduler.later(20, () -> {
            Inventory inv = p.getInventory();
            for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(ModItems.WHISPER)) return;
            p.getInventory().offerOrDrop(new ItemStack(ModItems.WHISPER));
        });
    }

    private static void slow(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            int bond = BondState.bond(p);
            int tier = BondState.tier(bond);
            if (Cutscenes.busy(p)) continue;
            if (bond >= 300 && !BondState.has(p, "k_has_book")) {
                KnockerEntity k = Knockers.nearest(p, 16);
                if (k != null && !k.isBusy()) giveBook(p, tier);
            }
            long next = AMBIENT_NEXT.computeIfAbsent(p.getUuid(), id -> Scheduler.now + Dialogue.RNG.nextInt(1200));
            if (Scheduler.now >= next) {
                if (Knockers.nearest(p, 32) != null) Dialogue.say(p, Dialogue.pickStr(Dialogue.obj("AMBIENT").getAsJsonArray("general").get(tier).getAsJsonArray()), tier, 0);
                AMBIENT_NEXT.put(p.getUuid(), Scheduler.now + 2400 + Dialogue.RNG.nextInt(2400));
            }
        }
    }

    private static void gifts(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (BondState.bond(p) < BondState.MAX || Cutscenes.busy(p)) continue;
            Long next = GIFT_NEXT.get(p.getUuid());
            if (next == null) {
                GIFT_NEXT.put(p.getUuid(), Scheduler.now + 1200 + Dialogue.RNG.nextInt(2400));
                continue;
            }
            if (Scheduler.now < next) continue;
            KnockerEntity k = Knockers.nearest(p, 16);
            if (k == null || k.isBusy()) continue;
            giveGift(p);
            GIFT_NEXT.put(p.getUuid(), Scheduler.now + 6000 + Dialogue.RNG.nextInt(6000));
        }
    }

    private static void rocks(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!BondState.has(p, "k_has_petrock") || Scheduler.now < ROCK_NEXT.getOrDefault(p.getUuid(), 0L)) continue;
            KnockerEntity k = Knockers.nearest(p, 16);
            if (k == null || k.isBusy() || Cutscenes.busy(p)) continue;
            PetRockEntity rock = null;
            for (PetRockEntity r : p.getServerWorld().getEntitiesByType(ModEntities.PET_ROCK, p.getBoundingBox().expand(24), e -> true)) {
                if (rock == null || r.squaredDistanceTo(p) < rock.squaredDistanceTo(p)) rock = r;
            }
            if (Dialogue.RNG.nextDouble() > (rock == null ? 0.03 : 0.045)) continue;
            int tier = BondState.tier(p);
            String line;
            if (rock != null && rock.hasCustomName() && Dialogue.RNG.nextDouble() < 0.6) line = Dialogue.pickStr(Dialogue.arr("ROCK_NAMED_LINES")).replace("{rock}", rock.getCustomName().getString());
            else line = Dialogue.pickStr(Dialogue.arr("ROCK_LINES"));
            Dialogue.say(p, line, tier, 0);
            ROCK_NEXT.put(p.getUuid(), Scheduler.now + 800);
        }
    }

    private static void giveBook(ServerPlayerEntity p, int tier) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        NbtCompound tag = book.getOrCreateNbt();
        tag.putString("title", "Knocker's Book");
        tag.putString("author", "The Knocker");
        NbtList pages = new NbtList();
        pages.add(NbtString.of("{\"text\":" + new com.google.gson.JsonPrimitive(Dialogue.str("BOOK_TEXT")) + "}"));
        tag.put("pages", pages);
        p.getInventory().offerOrDrop(book);
        BondState.flag(p, "k_has_book", true);
        JsonArray lines = Dialogue.arr("BOOK_GIFT_LINES");
        for (int i = 0; i < lines.size(); i++) Dialogue.say(p, lines.get(i).getAsString(), tier, i * 60);
    }

    private static void giveGift(ServerPlayerEntity p) {
        JsonArray pool = Dialogue.arr("GIFT_POOL");
        int total = 0;
        for (JsonElement e : pool) total += e.getAsJsonArray().get(3).getAsInt();
        int r = Dialogue.RNG.nextInt(Math.max(1, total));
        JsonArray g = pool.get(0).getAsJsonArray();
        for (JsonElement e : pool) {
            r -= e.getAsJsonArray().get(3).getAsInt();
            if (r < 0) {
                g = e.getAsJsonArray();
                break;
            }
        }
        int min = g.get(1).getAsInt();
        int max = g.get(2).getAsInt();
        Item item = Registries.ITEM.get(new Identifier(g.get(0).getAsString()));
        p.getInventory().offerOrDrop(new ItemStack(item, min + Dialogue.RNG.nextInt(max - min + 1)));
        Dialogue.say(p, Dialogue.pickStr(Dialogue.arr("GIFT_LINES")), 3, 0);
        Dialogue.say(p, g.get(4).getAsString(), 3, 50);
    }

    public static void special(ServerPlayerEntity p, String what) {
        int tier = BondState.tier(p);
        switch (what) {
            case "bread" -> Dialogue.say(p, Dialogue.pickStr(Dialogue.arr("BREAD_LINES").get(tier).getAsJsonArray()), tier, 0);
            case "book" -> {
                if (BondState.has(p, "k_has_book")) Dialogue.say(p, Dialogue.pickStr(Dialogue.arr("BOOK_REACT_LINES")), tier, 0);
                else Dialogue.say(p, "A book? I have not written anything yet.", tier, 0);
            }
            case "gift" -> {
                if (BondState.bond(p) < BondState.MAX) {
                    Dialogue.say(p, "Not yet. When you truly love me, I’ll have something for you.", tier, 0);
                    return;
                }
                if (Scheduler.now < GIFT_ASK.getOrDefault(p.getUuid(), 0L)) {
                    Dialogue.say(p, "I just gave you something. Wait a little.", tier, 0);
                    return;
                }
                GIFT_ASK.put(p.getUuid(), Scheduler.now + 3600);
                giveGift(p);
            }
            default -> {
            }
        }
    }
}
