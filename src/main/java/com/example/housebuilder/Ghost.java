package com.example.housebuilder;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Полупрозрачный макет, который следует за прицелом. */
final class Ghost {
    private record Cube(BlockPos offset, int color) {}

    private static final int LIMIT = 4000;
    private static List<Cube> cubes = List.of();
    private static String loaded = "";

    static void render() {
        Minecraft client = Minecraft.getInstance();
        String name = Settings.selected;
        if (name == null || client.player == null
                || !client.player.getMainHandItem().getItem().equals(HouseBuilder.blueprint)) {
            Settings.ghost = null;
            return;
        }
        HitResult hit = client.player.pick(48, 1, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            Settings.ghost = null;
            return;
        }
        BlockPos origin = block.getBlockPos().relative(block.getDirection());
        Settings.ghost = origin;
        if (!Settings.showGhost) return;

        load(name);
        for (Cube c : cubes) {
            BlockPos p = origin.offset(c.offset());
            Gizmos.cuboid(new AABB(p).deflate(0.02), GizmoStyle.fill(Settings.alpha << 24 | c.color()));
        }
    }

    private static void load(String name) {
        String key = name + Settings.rotation;
        if (key.equals(loaded)) return;
        loaded = key;
        try {
            var blocks = Structures.load(name, BlockPos.ZERO, Settings.rotation);
            Set<BlockPos> all = new HashSet<>();
            blocks.forEach(b -> all.add(b.pos()));
            List<Cube> result = new ArrayList<>();
            for (var b : blocks) {
                // внутренние блоки не видны, их не рисуем
                boolean hidden = true;
                for (Direction d : Direction.values()) hidden &= all.contains(b.pos().relative(d));
                if (!hidden && result.size() < LIMIT) result.add(new Cube(b.pos(), Thumbnail.color(b.state())));
            }
            cubes = result;
        } catch (IOException | RuntimeException e) {
            cubes = List.of();
        }
    }
}
