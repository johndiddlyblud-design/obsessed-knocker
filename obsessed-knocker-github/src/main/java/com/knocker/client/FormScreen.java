package com.knocker.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class FormScreen extends Screen {
    private static class Row {
        final ClickableWidget w;
        final String label;
        int ly;

        Row(ClickableWidget w, String label) {
            this.w = w;
            this.label = label;
        }
    }

    private static final int W = 300;
    private final Screen parent;
    private final Consumer<FormScreen> builder;
    private final List<Row> rows = new ArrayList<>();
    private int scroll;
    private int total;

    public FormScreen(String title, Screen parent, Consumer<FormScreen> builder) {
        super(Text.literal(title));
        this.parent = parent;
        this.builder = builder;
    }

    public static JsonObject obj(JsonObject o, String k) {
        if (!o.has(k) || !o.get(k).isJsonObject()) o.add(k, new JsonObject());
        return o.getAsJsonObject(k);
    }

    public static JsonArray arr(JsonObject o, String k) {
        if (!o.has(k) || !o.get(k).isJsonArray()) o.add(k, new JsonArray());
        return o.getAsJsonArray(k);
    }

    public static String str(JsonObject o, String k, String d) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : d;
    }

    public static boolean bool(JsonObject o, String k, boolean d) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsBoolean() : d;
    }

    public static String number(JsonObject o, String k, double d) {
        double v = o.has(k) ? o.get(k).getAsDouble() : d;
        return v == Math.rint(v) && Math.abs(v) < 1e9 ? String.valueOf((long) v) : String.valueOf(v);
    }

    public static Consumer<String> numberSetter(JsonObject o, String k, boolean integer) {
        return v -> {
            try {
                if (integer) o.addProperty(k, Integer.parseInt(v.trim()));
                else o.addProperty(k, Double.parseDouble(v.trim()));
            } catch (NumberFormatException ignored) {
            }
        };
    }

    public static String join(JsonObject o, String k) {
        StringJoiner j = new StringJoiner(" | ");
        if (o.has(k)) {
            JsonElement e = o.get(k);
            if (e.isJsonArray()) e.getAsJsonArray().forEach(x -> j.add(x.getAsString()));
            else j.add(e.getAsString());
        }
        return j.toString();
    }

    public static void setList(JsonObject o, String k, String v) {
        JsonArray a = new JsonArray();
        for (String s : v.split("\\|")) if (!s.isBlank()) a.add(s.trim());
        o.add(k, a);
    }

    @Override
    protected void init() {
        rows.clear();
        builder.accept(this);
        layout();
    }

    private ClickableWidget add(String label, ClickableWidget w) {
        rows.add(new Row(w, label));
        addDrawableChild(w);
        return w;
    }

    public void field(String label, String value, Consumer<String> on) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, (width - W) / 2, 0, W, 20, Text.empty());
        f.setMaxLength(2048);
        f.setText(value);
        f.setChangedListener(on);
        add(label, f);
    }

    public void button(String text, Runnable r) {
        add(null, ButtonWidget.builder(Text.literal(text), b -> r.run()).dimensions((width - W) / 2, 0, W, 20).build());
    }

    public void toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
        ButtonWidget[] ref = new ButtonWidget[1];
        ref[0] = ButtonWidget.builder(Text.literal(label + ": " + (get.getAsBoolean() ? "ON" : "OFF")), b -> {
            set.accept(!get.getAsBoolean());
            ref[0].setMessage(Text.literal(label + ": " + (get.getAsBoolean() ? "ON" : "OFF")));
        }).dimensions((width - W) / 2, 0, W, 20).build();
        add(null, ref[0]);
    }

    public void cycle(String label, List<String> options, Supplier<String> get, Consumer<String> set) {
        ButtonWidget[] ref = new ButtonWidget[1];
        ref[0] = ButtonWidget.builder(Text.literal(label + ": " + get.get()), b -> {
            set.accept(options.get((options.indexOf(get.get()) + 1) % options.size()));
            ref[0].setMessage(Text.literal(label + ": " + get.get()));
        }).dimensions((width - W) / 2, 0, W, 20).build();
        add(null, ref[0]);
    }

    public void open(Screen s) {
        client.setScreen(s);
    }

    @Override
    public void close() {
        client.setScreen(parent);
        if (parent instanceof FormScreen f) f.clearAndInit();
    }

    private void layout() {
        int y = 34 + scroll;
        for (Row r : rows) {
            if (r.label != null) {
                r.ly = y;
                y += 11;
            }
            r.w.setY(y);
            r.w.visible = y >= 30 && y + 20 <= height - 6;
            y += r.label != null ? 25 : 24;
        }
        total = y - scroll - 34;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        int min = Math.min(0, height - 40 - total);
        scroll = Math.max(min, Math.min(0, scroll + (int) (amount * 24)));
        layout();
        return true;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFF);
        for (Row r : rows) if (r.label != null && r.w.visible) ctx.drawTextWithShadow(textRenderer, r.label, (width - W) / 2, r.ly, 0xA0A0A0);
        super.render(ctx, mx, my, delta);
    }
}
