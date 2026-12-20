package com.knocker.client;

import com.knocker.ModEffects;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;

public class LoveHud {
    private static final Identifier RING = new Identifier("knocker", "love_ring");
    private static boolean built;
    private static boolean failed;

    private static boolean shape(NativeImage icons, int x, int y) {
        return x >= 0 && y >= 0 && x < 9 && y < 9 && icons.getOpacity(16 + x, 27 + y) != 0;
    }

    private static void build() {
        built = true;
        MinecraftClient mc = MinecraftClient.getInstance();
        try (InputStream in = mc.getResourceManager().open(new Identifier("textures/gui/icons.png")); NativeImage icons = NativeImage.read(in)) {
            NativeImage ring = new NativeImage(11, 11, true);
            for (int y = 0; y < 11; y++) {
                for (int x = 0; x < 11; x++) {
                    int sx = x - 1;
                    int sy = y - 1;
                    boolean edge = shape(icons, sx + 1, sy) || shape(icons, sx - 1, sy) || shape(icons, sx, sy + 1) || shape(icons, sx, sy - 1);
                    ring.setColor(x, y, !shape(icons, sx, sy) && edge ? 0xFFB469FF : 0);
                }
            }
            mc.getTextureManager().registerTexture(RING, new NativeImageBackedTexture(ring));
        } catch (Exception e) {
            failed = true;
        }
    }

    public static void draw(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || !p.hasStatusEffect(ModEffects.LOVE) || mc.interactionManager == null || !mc.interactionManager.hasStatusBars() || p.getVehicle() instanceof LivingEntity) return;
        if (!built) build();
        if (failed) return;
        int x0 = ctx.getScaledWindowWidth() / 2 + 91;
        int y = ctx.getScaledWindowHeight() - 39;
        RenderSystem.enableBlend();
        for (int i = 0; i < 10; i++) ctx.drawTexture(RING, x0 - i * 8 - 10, y - 1, 0f, 0f, 11, 11, 11, 11);
    }
}
