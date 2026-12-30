package com.example.housebuilder;

import java.util.UUID;

import net.minecraft.world.phys.Vec3;

/** Сервер пишет сюда цель, клиент ведёт к ней персонажа (одиночная игра). */
final class AutoPilot {
    record Target(UUID player, Vec3 spot, Vec3 look) {}

    static volatile Target target;
}
