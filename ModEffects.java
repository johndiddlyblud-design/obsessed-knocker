package com.knocker;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModEffects {
    public static final StatusEffect LOVE = Registry.register(Registries.STATUS_EFFECT, new Identifier(KnockerMod.ID, "love"), new LoveEffect());

    public static void init() {}
}
