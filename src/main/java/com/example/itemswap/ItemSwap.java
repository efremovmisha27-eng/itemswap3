package com.example.itemswap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class ItemSwap implements ClientModInitializer {
    public enum Kind {
        SPHERE("Шар"), TOTEM("Тотем"), TALISMAN("Талисман"), APPLE("Яблоко"),
        CROSSBOW("Арбалет"), WIND("Заряд ветра");

        public final String title;
        Kind(String title) { this.title = title; }

        boolean matches(ItemStack s) {
            boolean special = s.hasEnchantments() || s.get(DataComponentTypes.CUSTOM_NAME) != null;
            return switch (this) {
                case SPHERE -> s.isOf(Items.PLAYER_HEAD);
                case TOTEM -> s.isOf(Items.TOTEM_OF_UNDYING) && !special;
                case TALISMAN -> s.isOf(Items.TOTEM_OF_UNDYING) && special;
                case APPLE -> s.isOf(Items.GOLDEN_APPLE) || s.isOf(Items.ENCHANTED_GOLDEN_APPLE);
                case CROSSBOW -> s.isOf(Items.CROSSBOW);
                case WIND -> s.isOf(Items.WIND_CHARGE);
            };
        }
    }

    static Kind first = Kind.SPHERE;
    static Kind second = Kind.TOTEM;
    static KeyBinding menuKey;
    static KeyBinding swapKey;
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("itemswap.txt");

    @Override
    public void onInitializeClient() {
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Меню ItemSwap",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));
        swapKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Свап предмета",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, KeyBinding.Category.MISC));
        load();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) client.setScreen(new SwapScreen());
            while (swapKey.wasPressed()) swap(client);
        });
    }

    // One ordinary inventory action: swap the found slot with the offhand.
    private static void swap(MinecraftClient client) {
        var player = client.player;
        if (player == null || client.interactionManager == null || client.currentScreen != null
                || player.currentScreenHandler != player.playerScreenHandler) return;

        Kind wanted = first.matches(player.getOffHandStack()) ? second : first;
        List<ItemStack> stacks = player.getInventory().getMainStacks();
        // Prefer an item that differs from the offhand one (talisman to talisman, etc).
        int found = -1;
        for (int i = 0; i < stacks.size(); i++) {
            if (!wanted.matches(stacks.get(i))) continue;
            if (found == -1) found = i;
            if (!ItemStack.areItemsAndComponentsEqual(stacks.get(i), player.getOffHandStack())) {
                found = i;
                break;
            }
        }
        if (found != -1) {
            client.interactionManager.clickSlot(player.playerScreenHandler.syncId,
                    found < 9 ? 36 + found : found, 40, SlotActionType.SWAP, player);
            return;
        }
        player.sendMessage(Text.literal("ItemSwap: нет предмета: " + wanted.title), true);
    }

    static void save() {
        try {
            Files.writeString(CONFIG, first.name() + " " + second.name());
        } catch (IOException e) {
            System.err.println("ItemSwap: config not saved: " + e.getMessage());
        }
    }

    private static void load() {
        try {
            if (!Files.exists(CONFIG)) return;
            String[] parts = Files.readString(CONFIG).trim().split(" ");
            first = Kind.valueOf(parts[0]);
            second = Kind.valueOf(parts[1]);
        } catch (IOException | RuntimeException e) {
            System.err.println("ItemSwap: config not loaded: " + e.getMessage());
        }
    }
}
