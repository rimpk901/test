package com.example.housebuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Порядок стройки по смыслу (без ИИ):
 * 1 основание, 2 стены и каркас, 3 крыша и лестницы, 4 окна и двери, 5 наполнение, 6 окружение.
 */
final class Planner {
    static final String[] NAMES = {"", "основание", "стены и каркас", "крыша и лестницы",
            "окна и двери", "наполнение", "окружение"};

    static int phase(BlockState state, int height) {
        String n = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (has(n, "leaves", "sapling", "grass", "fern", "flower", "tulip", "poppy", "dandelion", "vine",
                "water", "lava", "bush", "mushroom", "azalea", "moss_carpet", "snow", "lily")
                && !n.equals("grass_block")) return 6;
        if (has(n, "glass", "door", "pane")) return 4;
        if (has(n, "torch", "lantern", "bed", "chest", "barrel", "furnace", "smoker", "table", "bookshelf",
                "carpet", "banner", "sign", "pot", "candle", "anvil", "cauldron", "lectern", "loom",
                "button", "lever", "chain", "bell", "campfire", "head", "skull")) return 5;
        if (height == 0 || has(n, "dirt", "grass_block", "podzol", "farmland", "path", "gravel")) return 1;
        if (has(n, "stairs", "slab")) return 3;
        return 2;
    }

    private static boolean has(String name, String... parts) {
        for (String p : parts) if (name.contains(p)) return true;
        return false;
    }

    /** Внутри этапа и слоя идём к ближайшему следующему блоку, чтобы не скакать по дому. */
    static List<Structures.Placement> order(List<Structures.Placement> blocks) {
        Map<Long, List<Structures.Placement>> groups = new TreeMap<>();
        for (var p : blocks) {
            long key = p.phase() * 100_000L + p.pos().getY() + 10_000L;
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(p);
        }
        List<Structures.Placement> result = new ArrayList<>(blocks.size());
        BlockPos last = blocks.isEmpty() ? BlockPos.ZERO : blocks.get(0).pos();
        for (var group : groups.values()) {
            while (!group.isEmpty()) {
                int best = 0;
                double bestDistance = Double.MAX_VALUE;
                for (int i = 0; i < group.size(); i++) {
                    double d = group.get(i).pos().distSqr(last);
                    if (d < bestDistance) { best = i; bestDistance = d; }
                }
                var next = group.get(best);
                // быстрое удаление: порядок оставшихся не важен
                group.set(best, group.get(group.size() - 1));
                group.remove(group.size() - 1);
                result.add(next);
                last = next.pos();
            }
        }
        return result;
    }
}
