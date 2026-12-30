package com.example.housebuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** Макет дома из block_display: чуть уменьшенные блоки без столкновений. */
final class Preview {
    record Key(String name, BlockPos origin, Rotation rotation, ServerLevel level) {}

    private static final int LIMIT = 5000;
    private static final Map<UUID, Key> SHOWN = new HashMap<>();

    static boolean isShown(UUID player, Key key) {
        return key.equals(SHOWN.get(player));
    }

    static void show(UUID player, Key key, List<Structures.Placement> blocks) {
        hide(player);
        SHOWN.put(player, key);
        for (Structures.Placement p : blocks.subList(0, Math.min(blocks.size(), LIMIT))) {
            String state = BlockState.CODEC.encodeStart(JsonOps.INSTANCE, p.state()).result().orElseThrow().toString();
            run(key.level(), "summon minecraft:block_display "
                    + (double) p.pos().getX() + " " + (double) p.pos().getY() + " " + (double) p.pos().getZ()
                    + " {Tags:[\"" + tag(player) + "\"],block_state:" + state
                    + ",transformation:{translation:[0.1f,0.1f,0.1f],scale:[0.8f,0.8f,0.8f],"
                    + "left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}");
        }
    }

    static boolean hide(UUID player) {
        Key key = SHOWN.remove(player);
        if (key == null) return false;
        run(key.level(), "kill @e[type=minecraft:block_display,tag=" + tag(player) + "]");
        return true;
    }

    static void clear() {
        List.copyOf(SHOWN.keySet()).forEach(Preview::hide);
    }

    private static String tag(UUID player) {
        return "hb_" + player;
    }

    private static void run(ServerLevel level, String command) {
        MinecraftServer server = level.getServer();
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withLevel(level).withSuppressedOutput(), command);
    }
}
