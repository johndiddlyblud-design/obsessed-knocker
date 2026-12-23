package com.knocker;

import net.fabricmc.api.ModInitializer;

public class KnockerMod implements ModInitializer {
    public static final String ID = "knocker";

    @Override
    public void onInitialize() {
        org.slf4j.LoggerFactory.getLogger("knocker").info("Obsessed Knocker {} loaded", net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?"));
        ModSounds.init();
        ModEffects.init();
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
        KnockerTab.init();
        KnockerTargeting.init();
        Behaviors.init();
    }
}
