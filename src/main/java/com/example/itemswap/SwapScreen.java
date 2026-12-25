package com.example.itemswap;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

public final class SwapScreen extends Screen {
    private KeyBinding waiting;

    public SwapScreen() {
        super(Text.literal("ItemSwap"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 55;
        add(x, y, "Предмет 1: " + ItemSwap.first.title, () -> {
            ItemSwap.first = next(ItemSwap.first);
            ItemSwap.save();
        });
        add(x, y + 24, "Предмет 2: " + ItemSwap.second.title, () -> {
            ItemSwap.second = next(ItemSwap.second);
            ItemSwap.save();
        });
        add(x, y + 54, label("Бинд свапа", ItemSwap.swapKey), () -> waiting = ItemSwap.swapKey);
        add(x, y + 78, label("Бинд меню", ItemSwap.menuKey), () -> waiting = ItemSwap.menuKey);
        add(x, y + 108, "Готово", this::close);
    }

    private void add(int x, int y, String text, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> {
            action.run();
            if (client.currentScreen == this) clearAndInit();
        }).dimensions(x, y, 200, 20).build());
    }

    private String label(String name, KeyBinding key) {
        return name + ": " + (waiting == key ? "> нажми <" : key.getBoundKeyLocalizedText().getString());
    }

    private static ItemSwap.Kind next(ItemSwap.Kind now) {
        var all = ItemSwap.Kind.values();
        return all[(now.ordinal() + 1) % all.length];
    }

    private void bind(InputUtil.Key key) {
        waiting.setBoundKey(key);
        waiting = null;
        KeyBinding.updateKeysByCode();
        client.options.write();
        clearAndInit();
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (waiting == null) return super.keyPressed(input);
        if (input.isEscape()) {
            waiting = null;
            clearAndInit();
        } else {
            bind(InputUtil.Type.KEYSYM.createFromCode(input.key()));
        }
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (waiting == null) return super.mouseClicked(click, doubled);
        bind(InputUtil.Type.MOUSE.createFromCode(click.button()));
        return true;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = width / 2 - 110;
        int y = height / 2 - 82;
        context.fill(x, y, x + 220, y + 165, 0xE0101018);
        context.fill(x, y, x + 220, y + 2, 0xFF8B5CF6);
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 10, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
