package com.example.housebuilder;

import java.util.function.Supplier;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Rotation;

final class SettingsScreen extends Screen {
    SettingsScreen() {
        super(Component.literal("Настройки"));
    }

    @Override
    protected void init() {
        option(0, () -> "Скорость: " + (int) (Settings.SPEEDS[Settings.speed] * 20) + " блоков/с",
                () -> Settings.speed = (Settings.speed + 1) % Settings.SPEEDS.length);
        option(1, () -> "Поворот: " + Settings.rotation.ordinal() * 90 + "°",
                () -> Settings.rotation = Rotation.values()[(Settings.rotation.ordinal() + 1) % 4]);
        option(2, () -> "Макет: " + (Settings.showGhost ? "вкл" : "выкл"),
                () -> Settings.showGhost = !Settings.showGhost);
        option(3, () -> "Прозрачность макета: " + (100 - Settings.alpha * 100 / 255) + "%",
                () -> Settings.alpha = Settings.alpha >= 180 ? 45 : Settings.alpha + 45);
        option(4, () -> "Назад", () -> minecraft.setScreen(new MenuScreen()));
    }

    private void option(int row, Supplier<String> label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            action.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(width / 2 - 100, 40 + row * 24, 200, 20).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
