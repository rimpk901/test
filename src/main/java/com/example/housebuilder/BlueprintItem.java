package com.example.housebuilder;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;

/**
 * Чертёж: ПКМ в воздух - выбрать дом, Shift+ПКМ в воздух - повернуть,
 * ПКМ по блоку - строить, Shift во время стройки - остановить.
 */
public class BlueprintItem extends Item {
    private static final Map<UUID, String> SELECTED = new HashMap<>();
    private static final Map<UUID, Rotation> ROTATION = new HashMap<>();

    public BlueprintItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (level.isClientSide() || !(user instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        UUID id = player.getUUID();

        if (player.isShiftKeyDown()) {
            Rotation next = switch (ROTATION.getOrDefault(id, Rotation.NONE)) {
                case NONE -> Rotation.CLOCKWISE_90;
                case CLOCKWISE_90 -> Rotation.CLOCKWISE_180;
                case CLOCKWISE_180 -> Rotation.COUNTERCLOCKWISE_90;
                case COUNTERCLOCKWISE_90 -> Rotation.NONE;
            };
            ROTATION.put(id, next);
            WandItem.say(player, "Поворот: " + next.name());
            return InteractionResult.SUCCESS;
        }

        try {
            List<String> names = Structures.list();
            if (names.isEmpty()) {
                WandItem.say(player, "Пока нет сохранённых построек.");
            } else {
                String next = names.get((names.indexOf(SELECTED.get(id)) + 1) % names.size());
                SELECTED.put(id, next);
                WandItem.say(player, "Выбрано: " + next);
            }
        } catch (IOException e) {
            WandItem.say(player, "Ошибка чтения: " + e.getMessage());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide() || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        UUID id = player.getUUID();

        if (player.isShiftKeyDown()) {
            WandItem.say(player, Preview.hide(id) ? "Макет убран." : "Макета нет.");
            return InteractionResult.SUCCESS;
        }
        if (!player.isCreative()) {
            WandItem.say(player, "Строить можно только в творческом режиме.");
            return InteractionResult.SUCCESS;
        }
        String name = SELECTED.get(id);
        if (name == null) {
            WandItem.say(player, "Сначала выберите дом: ПКМ в воздух.");
            return InteractionResult.SUCCESS;
        }

        // Дом начинается с угла в блоке, прилегающем к нажатой грани
        BlockPos origin = context.getClickedPos().relative(context.getClickedFace());
        try {
            var blocks = Structures.load(name, origin, ROTATION.getOrDefault(id, Rotation.NONE));
            var key = new Preview.Key(name, origin, ROTATION.getOrDefault(id, Rotation.NONE), player.level());
            if (Preview.isShown(id, key)) {
                Preview.hide(id);
                BuildQueue.start(player, blocks);
                WandItem.say(player, "Строю " + name + ": " + blocks.size() + " блоков.");
            } else {
                Preview.show(id, key, blocks);
                WandItem.say(player, "Макет: " + name + ". ПКМ по тому же месту - строить.");
            }
        } catch (IOException | RuntimeException e) {
            WandItem.say(player, "Не удалось загрузить: " + e.getMessage());
        }
        return InteractionResult.SUCCESS;
    }
}
