package com.example.housebuilder;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Жезл: ПКМ по двум блокам-маркерам сохраняет всё, что между ними. */
public class WandItem extends Item {
    private record Corner(Level level, BlockPos pos) {}

    private static final Map<UUID, Corner> FIRST = new HashMap<>();

    public WandItem(Item.Properties properties) {
        super(properties);
    }

    static void clear() {
        FIRST.clear();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide() || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos().immutable();
        Corner first = FIRST.get(player.getUUID());

        if (first == null || first.level() != level) {
            FIRST.put(player.getUUID(), new Corner(level, pos));
            say(player, "Маркер 1: " + pos.toShortString() + ". Теперь кликните по маркеру 2.");
            return InteractionResult.SUCCESS;
        }

        FIRST.remove(player.getUUID());
        try {
            say(player, Structures.save(level, first.pos(), pos));
        } catch (IOException e) {
            say(player, "Не удалось сохранить: " + e.getMessage());
        }
        return InteractionResult.SUCCESS;
    }

    static void say(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text));
    }
}
