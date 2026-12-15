package com.knocker.client;

import com.knocker.Net;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private final String body;
    private final List<String> labels;
    private final List<ButtonWidget> buttons = new ArrayList<>();
    private int top;
    private int scroll;

    public MenuScreen(String title, String body, List<String> labels) {
        super(Text.literal(title));
        this.body = body;
        this.labels = labels;
    }

    @Override
    protected void init() {
        buttons.clear();
        int w = Math.min(240, width - 40);
        int x = (width - w) / 2;
        top = 30 + textRenderer.wrapLines(Text.literal(body), w).size() * 10 + 8;
        for (int i = 0; i < labels.size(); i++) {
            int idx = i;
            ButtonWidget b = ButtonWidget.builder(Text.literal(labels.get(i).replace("\n", " ")), btn -> {
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeVarInt(idx);
                ClientPlayNetworking.send(Net.MENU_CLICK, buf);
                client.setScreen(null);
            }).dimensions(x, 0, w, 20).build();
            buttons.add(b);
            addDrawableChild(b);
        }
        layout();
    }

    private void layout() {
        for (int i = 0; i < buttons.size(); i++) {
            ButtonWidget b = buttons.get(i);
            int y = top + scroll + i * 24;
            b.setY(y);
            b.visible = y >= top && y + 20 <= height - 6;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        int min = Math.min(0, height - 6 - top - buttons.size() * 24);
        scroll = Math.max(min, Math.min(0, scroll + (int) (amount * 24)));
        layout();
        return true;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFF);
        int w = Math.min(240, width - 40);
        ctx.drawTextWrapped(textRenderer, Text.literal(body), (width - w) / 2, 28, w, 0xAAAAAA);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
