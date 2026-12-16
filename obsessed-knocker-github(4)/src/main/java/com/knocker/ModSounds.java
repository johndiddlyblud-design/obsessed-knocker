package com.knocker;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class ModSounds {
    public static final SoundEvent SCARY_KNOCKER_IDLE = reg("scary_knocker.idle");
    public static final SoundEvent SCARY_KNOCKER_SPAWN = reg("scary_knocker.spawn");
    public static final SoundEvent SCARY_KNOCKER_BREATH = reg("scary_knocker.breath");
    public static final SoundEvent SCARY_KNOCKER_SCARE = reg("scary_knocker.scare");
    public static final SoundEvent SCARY_KNOCKER_DEATH = reg("scary_knocker.death");
    public static final SoundEvent SCARY_KNOCKER_HIT = reg("scary_knocker.hit");
    public static final SoundEvent SCARY_SOUNDDOOR_SAY = reg("scary_sounddoor.say");
    public static final SoundEvent SCARY_SOUNDWINDOW_SAY = reg("scary_soundwindow.say");
    public static final SoundEvent SCARY_KNOCKER_WHISTLE = reg("scary_knocker.whistle");
    public static final SoundEvent SCARY_KNOCKER_BED_CLAPS = reg("scary_knocker.bed_claps");
    public static final SoundEvent SCARY_KNOCKER_AXE_HIT = reg("scary_knocker.axe_hit");
    public static final SoundEvent SCARY_KNOCKER_DANCE_MUSIC = reg("scary_knocker.dance_music");
    public static final SoundEvent SCARY_KNOCKER_HAND_CLAP = reg("scary_knocker.hand_clap");
    public static final SoundEvent SCARY_KNOCKER_CHOKE_DRONE = reg("scary_knocker.choke_drone");

    private static SoundEvent reg(String n) {
        Identifier id = new Identifier(KnockerMod.ID, n);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void init() {}
}
