package de.shieldsmash;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public class ShieldSmashClient implements ClientModInitializer {
    // Einstellungen, die das Menue ändert
    boolean enabled = false;
    boolean onlyWhileFalling = true;
    int maxWaitTicks = 3;

    private KeyBinding menuKey;
    private PlayerEntity target;
    private int waitTicks = 0;
    private int previousSlot = -1;
    private int cooldown = 0;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("shieldsmash", "main"));
        // GLFW zählt nach US-Layout: die Ö-Taste liegt dort auf dem Semikolon
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.shieldsmash.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_SEMICOLON, category));
        loadConfig();
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.interactionManager == null) {
            target = null;
            waitTicks = 0;
            return;
        }

        while (menuKey.wasPressed()) {
            if (client.currentScreen == null) client.setScreen(new ShieldSmashScreen(this, menuKey));
        }

        // Phase 2: Axt hat geschlagen, warten bis das Schild gebrochen ist
        if (target != null) {
            if (!target.isAlive()) {
                finish(player);
                return;
            }
            if (!target.isBlocking()) {
                smash(client, player);
                return;
            }
            if (--waitTicks <= 0) finish(player);
            return;
        }

        if (cooldown > 0) {
            cooldown--;
            return;
        }

        if (!enabled || client.currentScreen != null || player.isUsingItem()) return;
        if (onlyWhileFalling && (player.isOnGround() || player.fallDistance < 1.5f)) return;

        if (!(client.crosshairTarget instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof PlayerEntity enemy)) return;
        if (!enemy.isAlive() || !enemy.isBlocking()) return;

        int axe = findSlot(player, stack -> stack.isIn(ItemTags.AXES));
        int mace = findSlot(player, stack -> stack.isOf(Items.MACE));
        if (axe < 0 || mace < 0) return;

        // Phase 1: Axt in die Hand und aufs Schild schlagen
        previousSlot = player.getInventory().getSelectedSlot();
        target = enemy;
        waitTicks = maxWaitTicks;
        player.getInventory().setSelectedSlot(axe);
        attack(client, player, enemy);
    }

    // Phase 3: Schild ist gebrochen, sofort Mace und Schlag
    private void smash(MinecraftClient client, ClientPlayerEntity player) {
        int mace = findSlot(player, stack -> stack.isOf(Items.MACE));
        if (mace >= 0) {
            player.getInventory().setSelectedSlot(mace);
            attack(client, player, target);
        }
        finish(player);
    }

    private void finish(ClientPlayerEntity player) {
        if (previousSlot >= 0) player.getInventory().setSelectedSlot(previousSlot);
        target = null;
        waitTicks = 0;
        cooldown = 10;
    }

    private void attack(MinecraftClient client, ClientPlayerEntity player, PlayerEntity enemy) {
        // attackEntity synchronisiert vorher den gewählten Slot mit dem Server
        client.interactionManager.attackEntity(player, enemy);
        player.swingHand(Hand.MAIN_HAND);
    }

    private int findSlot(ClientPlayerEntity player, Predicate<ItemStack> matches) {
        for (int slot = 0; slot < 9; slot++) {
            if (matches.test(player.getInventory().getStack(slot))) return slot;
        }
        return -1;
    }

    private static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("shieldsmash.txt");
    }

    private void loadConfig() {
        try {
            List<String> lines = Files.readAllLines(configFile());
            onlyWhileFalling = Boolean.parseBoolean(lines.get(0));
            maxWaitTicks = Math.clamp(Integer.parseInt(lines.get(1)), 1, 10);
        } catch (IOException | RuntimeException e) {
            // Keine oder kaputte Datei: Standardwerte behalten
        }
    }

    void saveConfig() {
        try {
            Files.write(configFile(), List.of(String.valueOf(onlyWhileFalling), String.valueOf(maxWaitTicks)));
        } catch (IOException e) {
            System.err.println("ShieldSmash: Einstellungen nicht gespeichert: " + e.getMessage());
        }
    }
}
