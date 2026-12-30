package com.example.housebuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** Персонаж подлетает к каждому блоку, смотрит на него, машет рукой и ставит. */
final class BuildQueue {
    private static final double REACH = 6;       // дальше этого блок не ставим
    private static final double FLY = 1.2;       // скорость полёта, блоков за тик

    private static final class Job {
        final Level level;
        final List<Structures.Placement> blocks;
        final ItemStack original; // что было в руке
        final int slot;
        int index, phase;
        double credit;
        Vec3 spot;

        Job(ServerPlayer player, List<Structures.Placement> blocks) {
            this.level = player.level();
            this.blocks = blocks;
            this.slot = player.getInventory().getSelectedSlot();
            this.original = player.getInventory().getItem(slot).copy();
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

            job.credit = Math.min(job.credit + Settings.SPEEDS[Settings.speed], 5);
            while (job.index < job.blocks.size()) {
                Structures.Placement p = job.blocks.get(job.index);
                Vec3 look = Vec3.atCenterOf(p.pos());
                if (job.spot == null || job.spot.distanceTo(look) > REACH - 1) {
                    job.spot = findSpot(player, p.pos());
                }
                AutoPilot.target = new AutoPilot.Target(entry.getKey(), job.spot, look);

                // сначала долетаем (сквозь препятствия), потом ставим
                if (player.position().distanceTo(look) > REACH) break;
                if (job.credit < 1) break;
                job.credit--;
                job.index++;

                if (p.phase() != job.phase) {
                    job.phase = p.phase();
                    WandItem.say(player, "Этап: " + Planner.NAMES[job.phase]);
                }
                player.getInventory().setSelectedSlot(job.slot);
                player.getInventory().setItem(job.slot, new ItemStack(p.state().getBlock()));
                player.swing(InteractionHand.MAIN_HAND, true);
                job.level.setBlock(p.pos(), p.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            if (job.index < job.blocks.size()) {
                glide(player, job.spot);
                return false;
            }

            finish(player, job, "Дом построен!");
            return true;
        });
    }

    /** Плавно переносит персонажа: сервер двигает сам, поэтому застрять нельзя. */
    private static void glide(ServerPlayer player, Vec3 spot) {
        Vec3 move = spot.subtract(player.position());
        if (move.length() < 0.2) return;
        if (move.length() > FLY) move = move.normalize().scale(FLY);
        Vec3 to = player.position().add(move);
        player.teleportTo(to.x, to.y, to.z);
    }

    /** Ближайшее свободное место в 2-4 блоках от цели. */
    private static Vec3 findSpot(ServerPlayer player, BlockPos target) {
        Level level = player.level();
        Vec3 best = null;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                for (int dy = 0; dy <= 2; dy++) {
                    BlockPos feet = target.offset(dx, dy, dz);
                    if (!free(level, feet) || !free(level, feet.above())) continue;
                    Vec3 v = new Vec3(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
                    if (v.distanceTo(Vec3.atCenterOf(target)) > REACH - 1) continue;
                    if (best == null || v.distanceToSqr(player.position()) < best.distanceToSqr(player.position())) {
                        best = v;
                    }
                }
            }
        }
        return best != null ? best : new Vec3(target.getX() + 0.5, target.getY() + 2, target.getZ() + 0.5);
    }

    private static boolean free(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static void finish(ServerPlayer player, Job job, String message) {
        AutoPilot.target = null;
        player.getInventory().setItem(job.slot, job.original);
        WandItem.say(player, message);
    }
}
