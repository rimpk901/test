package com.example.housebuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** Сохранение и загрузка построек в config/housebuilder/*.json */
final class Structures {
    private static final int LIMIT = 200_000;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private record Entry(int x, int y, int z, JsonElement state, Integer phase) {}
    private record FileData(List<Entry> blocks) {}
    record Placement(BlockPos pos, BlockState state, int phase) {}

    static Path dir() throws IOException {
        return Files.createDirectories(FabricLoader.getInstance().getConfigDir().resolve("housebuilder"));
    }

    static List<String> list() throws IOException {
        try (Stream<Path> files = Files.list(dir())) {
            return files.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - 5))
                    .sorted()
                    .toList();
        }
    }

    static String save(Level level, BlockPos a, BlockPos b) throws IOException {
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        long volume = (long) (max.getX() - min.getX() + 1) * (max.getY() - min.getY() + 1) * (max.getZ() - min.getZ() + 1);
        if (volume > LIMIT) {
            return "Область слишком большая: " + volume + " блоков (максимум " + LIMIT + ").";
        }

        List<BlockPos> found = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(min, max)) {
            // сами маркеры и воздух не сохраняем
            if (!p.equals(a) && !p.equals(b) && !level.getBlockState(p).isAir()) {
                found.add(p.immutable());
            }
        }
        if (found.isEmpty()) {
            return "Между маркерами нет блоков.";
        }

        // отсчитываем от крайнего угла самой постройки, а не маркеров
        int ox = found.stream().mapToInt(BlockPos::getX).min().getAsInt();
        int oy = found.stream().mapToInt(BlockPos::getY).min().getAsInt();
        int oz = found.stream().mapToInt(BlockPos::getZ).min().getAsInt();

        List<Entry> entries = new ArrayList<>();
        for (BlockPos p : found) {
            JsonElement state = BlockState.CODEC.encodeStart(JsonOps.INSTANCE, level.getBlockState(p))
                    .result().orElseThrow();
            entries.add(new Entry(p.getX() - ox, p.getY() - oy, p.getZ() - oz, state, null));
        }

        List<String> existing = list();
        int n = 1;
        while (existing.contains("house_" + n)) n++;
        Path file = dir().resolve("house_" + n + ".json");
        Files.writeString(file, GSON.toJson(new FileData(entries)), StandardCharsets.UTF_8);
        Thumbnail.write(load("house_" + n, BlockPos.ZERO, Rotation.NONE), dir().resolve("house_" + n + ".png"));
        return "Сохранено: house_" + n + " (" + entries.size() + " блоков).";
    }

    static List<Placement> load(String name, BlockPos origin, Rotation rotation) throws IOException {
        String json = Files.readString(dir().resolve(name + ".json"), StandardCharsets.UTF_8);
        FileData data = GSON.fromJson(JsonParser.parseString(json), FileData.class);
        List<Placement> result = new ArrayList<>();
        for (Entry e : data.blocks()) {
            BlockState state = BlockState.CODEC.parse(JsonOps.INSTANCE, e.state()).result()
                    .orElseThrow(() -> new IllegalStateException("неизвестный блок " + e.state()));
            BlockPos offset = new BlockPos(e.x(), e.y(), e.z()).rotate(rotation);
            // "phase" в JSON (1-6) можно задать вручную, он важнее автоматики
            int phase = e.phase() != null ? Math.max(1, Math.min(6, e.phase())) : Planner.phase(state, e.y());
            result.add(new Placement(origin.offset(offset), state.rotate(rotation), phase));
        }
        return Planner.order(result);
    }
}
