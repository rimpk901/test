package com.example.housebuilder;

import java.io.IOException;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** ПКМ - строить там, где макет. Shift+ПКМ (или дом не выбран) - меню. */
public class BlueprintItem extends Item {
    public BlueprintItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return click(level, player);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return click(context.getLevel(), context.getPlayer());
    }

    private InteractionResult click(Level level, Player user) {
        if (user == null) return InteractionResult.PASS;
        boolean menu = user.isShiftKeyDown() || Settings.selected == null;
        if (level.isClientSide()) {
            if (menu) Settings.openMenu = true;
            return InteractionResult.SUCCESS;
        }
        BlockPos origin = Settings.ghost;
        String name = Settings.selected;
        if (menu || !(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        if (!player.isCreative()) {
            WandItem.say(player, "Строить можно только в творческом режиме.");
        } else if (origin == null) {
            WandItem.say(player, "Наведите прицел на блок.");
        } else {
            try {
                var blocks = Structures.load(name, origin, Settings.rotation);
                BuildQueue.start(player, blocks);
                Settings.selected = null; // макет прячется
                WandItem.say(player, "Строю " + name + ": " + blocks.size() + " блоков.");
            } catch (IOException | RuntimeException e) {
                WandItem.say(player, "Не удалось загрузить: " + e.getMessage());
            }
        }
        return InteractionResult.SUCCESS;
    }
}
