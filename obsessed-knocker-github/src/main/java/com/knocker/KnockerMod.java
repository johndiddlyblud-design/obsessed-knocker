package com.knocker;

import net.fabricmc.api.ModInitializer;

public class KnockerMod implements ModInitializer {
    public static final String ID = "knocker";

    @Override
    public void onInitialize() {
        ModSounds.init();
        ModEntities.init();
        ModItems.init();
        Dialogue.load();
        Scheduler.init();
        Menus.init();
        ChatHandler.init();
        Cutscenes.init();
        BedSystem.init();
        Events.init();
        Mimic.init();
        Config.init();
        Behaviors.init();
    }
}
