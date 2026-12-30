package com.example.housebuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** Персонаж подлетает к каждому блоку, смотрит на него, машет рукой и ставит. */
final class BuildQueue {
    private static final int PER_TICK = 2;   // 40 блоков в секунду
    private static final int TIMEOUT = 60;   // если не долетел, всё равно ставим

    private static final class Job {
        final Level level;
        final List<Structures.Placement> blocks;
        final ItemStack original; // что было в руке
        final int slot;
        final double centerX, centerZ;
        int index, wait;

        Job(ServerPlayer player, List<Structures.Placement> blocks) {
            this.level = player.level();
            this.blocks = blocks;
            this.slot = player.getInventory().getSelectedSlot();
            this.original = player.getInventory().getItem(slot).copy();
            this.centerX = blocks.stream().mapToInt(p -> p.pos().getX()).average().orElse(0) + 0.5;
            this.centerZ = blocks.stream().mapToInt(p -> p.pos().getZ()).average().orElse(0) + 0.5;
        }
    }

    private static final Map<UUID, Job> JOBS = new HashMap<>();

    static void start(ServerPlayer player, List<Structures.Placement> blocks) {
        if (!blocks.isEmpty()) JOBS.put(player.getUUID(), new Job(player, blocks));
    }

    static void clear() {
        JOBS.clear();
        AutoPilot.target = null;
    }

    static void tick(MinecraftServer server) {
        JOBS.entrySet().removeIf(entry -> {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Job job = entry.getValue();
            if (player == null || player.level() != job.level) {
                AutoPilot.target = null;
                return true;
            }
            if (player.isShiftKeyDown()) {
                finish(player, job, "Стройка остановлена.");
                return true;
            }

            Structures.Placement p = job.blocks.get(job.index);
            Vec3 look = Vec3.atCenterOf(p.pos());
            // рабочая точка: чуть выше блока и на 2 блока наружу от центра дома
            double dx = look.x - job.centerX, dz = look.z - job.centerZ;
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 0.1) { dx = 1; dz = 0; len = 1; }
            Vec3 spot = new Vec3(look.x + dx / len * 2, p.pos().getY() + 1, look.z + dz / len * 2);
            AutoPilot.target = new AutoPilot.Target(entry.getKey(), spot, look);

            // перед первым блоком долетаем до места
            if (job.index == 0 && player.position().distanceTo(spot) > 1.5 && ++job.wait < TIMEOUT) return false;

            // показываем в руке тот блок, который ставим
            player.getInventory().setSelectedSlot(job.slot);
            player.getInventory().setItem(job.slot, new ItemStack(p.state().getBlock()));
            player.swing(InteractionHand.MAIN_HAND, true);

            for (int i = 0; i < PER_TICK && job.index < job.blocks.size(); i++) {
                Structures.Placement next = job.blocks.get(job.index++);
                job.level.setBlock(next.pos(), next.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            if (job.index < job.blocks.size()) return false;

            finish(player, job, "Дом построен!");
            return true;
        });
    }

    private static void finish(ServerPlayer player, Job job, String message) {
        AutoPilot.target = null;
        player.getInventory().setItem(job.slot, job.original);
        WandItem.say(player, message);
    }
}
