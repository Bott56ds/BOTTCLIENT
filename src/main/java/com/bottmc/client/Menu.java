package com.bottmc.client;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import java.util.Locale;

public class Menu extends Screen {
    private static final String[] TABS = {"Sizes", "Auction", "HUD", "Settings"};
    private static int tab;
    private boolean binding;
    private String note = "", name = "", price = "";
    private EditBox nameBox, priceBox;
    public Menu() { super(Component.literal("BOTT CLIENT")); }

    private Button button(String text, int x, int y, int w, Runnable run) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> run.run()).bounds(x, y, w, 20).build());
    }

    @Override
    protected void init() {
        int left = width / 2 - 160, top = height / 2 - 100, x = left + 100;
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            button((tab == i ? "> " : "") + TABS[i], left + 8, top + 34 + i * 24, 78, () -> { tab = n; binding = false; note = ""; rebuildWidgets(); });
        }
        if (tab == 0) for (int i = 0; i < 4; i++) {
            int n = i;
            addRenderableWidget(new AbstractSliderButton(x, top + 34 + i * 24, 210, 20, Component.empty(), Bott.size[i] / 3.0) {
                { updateMessage(); }
                @Override protected void updateMessage() { setMessage(Component.literal(String.format(Locale.ROOT, "%s: %.2fx", Bott.SIZES[n], Bott.size[n]))); }
                @Override protected void applyValue() { Bott.size[n] = Math.round(value * 300) / 100f; }
            });
        }
        if (tab == 1) {
            nameBox = addRenderableWidget(new EditBox(font, x, top + 44, 130, 20, Component.literal("Item")));
            nameBox.setValue(name);
            nameBox.setResponder(s -> name = s);
            button("Held item", x + 134, top + 44, 76, () -> {
                var held = minecraft.player.getMainHandItem();
                if (!held.isEmpty()) nameBox.setValue(held.getHoverName().getString());
            });
            priceBox = addRenderableWidget(new EditBox(font, x, top + 80, 210, 20, Component.literal("Minimum")));
            priceBox.setValue(price);
            priceBox.setResponder(s -> price = s);
            button("Start auction", x, top + 106, 103, this::start);
            button("End auction", x + 107, top + 106, 103, () -> {
                if (Bott.item == null) return;
                say(Bott.leader == null ? "Auction over: no bids for " + Bott.item : "Auction over: " + Bott.leader + " wins " + Bott.item + " at " + Bott.best);
                Bott.item = null;
            });
        }
        if (tab == 2) button("HUD: " + (Bott.hud ? "ON" : "OFF"), x, top + 34, 210, () -> { Bott.hud = !Bott.hud; rebuildWidgets(); });
        if (tab == 3) button(binding ? "Press a key..." : "Menu key: " + Bott.key.getTranslatedKeyMessage().getString(), x, top + 34, 210, () -> { binding = true; rebuildWidgets(); });
    }

    private void say(String s) { minecraft.player.connection.sendChat(s.length() > 256 ? s.substring(0, 256) : s); }

    private void start() {
        var m = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)([kKmMbB]?)").matcher(price.trim());
        if (name.isBlank() || !m.matches()) { note = "Enter an item and a minimum like 5m"; return; }
        Bott.item = name.trim(); Bott.min = Bott.amount(m.group(1), m.group(2)); Bott.best = 0; Bott.leader = null;
        say("AUCTION: " + Bott.item + ", min " + price.trim() + ". Bid with !bid and your amount");
        note = "Auction started";
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (!binding) return super.keyPressed(e);
        if (e.key() != InputConstants.KEY_ESCAPE) {
            Bott.key.setKey(InputConstants.Type.KEYSYM.getOrCreate(e.key()));
            KeyMapping.resetMapping();
            minecraft.options.save();
        }
        binding = false;
        rebuildWidgets();
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int left = width / 2 - 160, top = height / 2 - 100;
        g.fill(left, top, left + 320, top + 170, 0xF0101014);
        g.fill(left, top, left + 92, top + 170, 0xFF18181E);
        g.fill(left, top, left + 320, top + 2, 0xFF2FE6D0);
        super.extractRenderState(g, mx, my, delta);
        g.text(font, "BOTT CLIENT", left + 10, top + 12, 0xFF3CFF8F);
        g.text(font, TABS[tab], left + 100, top + 12, 0xFFFFFFFF);
        if (tab == 1) {
            g.text(font, "Item (any name)", left + 100, top + 33, 0xFFAAAAAA);
            g.text(font, "Minimum bid (500k, 5m)", left + 100, top + 69, 0xFFAAAAAA);
            g.text(font, note, left + 100, top + 134, 0xFF2FE6D0);
        }
    }

    @Override public void removed() { Bott.save(); }
    @Override public boolean isPauseScreen() { return false; }
}
