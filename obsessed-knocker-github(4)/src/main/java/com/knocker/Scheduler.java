package com.knocker;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

public class Scheduler {
    private record Task(long at, Runnable run) {}

    private record Hook(int every, Consumer<MinecraftServer> run) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Hook> HOOKS = new ArrayList<>();
    public static long now;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            now++;
            List<Runnable> due = new ArrayList<>();
            TASKS.removeIf(t -> {
                if (t.at() <= now) {
                    due.add(t.run());
                    return true;
                }
                return false;
            });
            due.forEach(r -> {
                try {
                    r.run();
                } catch (Exception ignored) {
                }
            });
            for (Hook h : new ArrayList<>(HOOKS)) {
                if (now % h.every() == 0) {
                    try {
                        h.run().accept(server);
                    } catch (Exception ignored) {
                    }
                }
            }
        });
    }

    public static void later(int ticks, Runnable r) {
        TASKS.add(new Task(now + Math.max(1, ticks), r));
    }

    public static void every(int ticks, Consumer<MinecraftServer> c) {
        HOOKS.add(new Hook(ticks, c));
    }
}
