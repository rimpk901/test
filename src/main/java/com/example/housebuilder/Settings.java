package com.example.housebuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;

/** Общие настройки меню и сервера (одиночная игра). */
final class Settings {
    static final double[] SPEEDS = {0.25, 1, 2, 5}; // блоков за тик
    static volatile int speed = 2;
    static volatile String selected;
    static volatile Rotation rotation = Rotation.NONE;
    static volatile BlockPos ghost;       // где сейчас макет
    static volatile boolean showGhost = true;
    static volatile int alpha = 90;       // непрозрачность макета 0-255
    static volatile boolean openMenu;
}
