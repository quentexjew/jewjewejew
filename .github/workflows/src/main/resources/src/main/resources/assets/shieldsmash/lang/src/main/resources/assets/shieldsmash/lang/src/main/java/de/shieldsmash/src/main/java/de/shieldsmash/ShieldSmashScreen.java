package de.shieldsmash;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;

public class ShieldSmashScreen extends Screen {
    private final ShieldSmashClient mod;
    private final KeyBinding menuKey;

    ShieldSmashScreen(ShieldSmashClient mod, KeyBinding menuKey) {
        super(Text.literal("ShieldSmash"));
        this.mod = mod;
        this.menuKey = menuKey;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 40;

        addDrawableChild(ButtonWidget.builder(enabledText(), button -> {
            mod.enabled = !mod.enabled;
            button.setMessage(enabledText());
        }).dimensions(x, y, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(fallingText(), button -> {
            mod.onlyWhileFalling = !mod.onlyWhileFalling;
            mod.saveConfig();
            button.setMessage(fallingText());
        }).dimensions(x, y + 24, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(waitText(), button -> {
            mod.maxWaitTicks = mod.maxWaitTicks % 10 + 1;
            mod.saveConfig();
            button.setMessage(waitText());
        }).dimensions(x, y + 48, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Fertig"), button -> close())
                .dimensions(x, y + 80, 200, 20).build());
    }

    private Text enabledText() {
        return Text.literal("Modul: " + (mod.enabled ? "AN" : "AUS"));
    }

    private Text fallingText() {
        return Text.literal("Nur beim Fallen: " + (mod.onlyWhileFalling ? "JA" : "NEIN"));
    }

    private Text waitText() {
        return Text.literal("Max. Wartezeit auf Schildbruch: " + mod.maxWaitTicks + " Ticks");
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (menuKey.matchesKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 60, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
