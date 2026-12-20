package com.knocker.client;

import com.knocker.Net;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;

public class CodeScreen extends Screen {
    private TextFieldWidget field;

    public CodeScreen() {
        super(Text.literal("§8Redeem codes"));
    }

    @Override
    protected void init() {
        field = new TextFieldWidget(textRenderer, width / 2 - 100, height / 2 - 10, 200, 20, Text.literal("code"));
        field.setMaxLength(64);
        addDrawableChild(field);
        setInitialFocus(field);
        addDrawableChild(ButtonWidget.builder(Text.literal("Redeem"), b -> {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeString(field.getText());
            ClientPlayNetworking.send(Net.CODE_SUBMIT, buf);
            client.setScreen(null);
        }).dimensions(width / 2 - 100, height / 2 + 16, 200, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 40, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Enter your code"), width / 2, height / 2 - 24, 0xAAAAAA);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
