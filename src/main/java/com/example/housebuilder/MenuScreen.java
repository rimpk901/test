package com.example.housebuilder;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;

/** Выбор постройки: 6 картинок на странице. */
final class MenuScreen extends Screen {
    private static int page;
    private final List<String> names = new ArrayList<>();
    private final List<Identifier> pictures = new ArrayList<>();

    MenuScreen() {
        super(Component.literal("Постройки"));
    }

    @Override
    protected void init() {
        clearWidgets();
        names.clear();
        pictures.clear();
        try {
            List<String> all = Structures.list();
            int pages = Math.max(1, (all.size() + 5) / 6);
            page = Math.floorMod(page, pages);
            for (int i = page * 6; i < Math.min(all.size(), page * 6 + 6); i++) {
                String name = all.get(i);
                int slot = names.size();
                names.add(name);
                pictures.add(picture(name, slot));
                button(name, cellX(slot), cellY(slot) + 66, 80, () -> {
                    Settings.selected = name;
                    onClose();
                });
            }
            int y = height - 26, x = width / 2;
            button("<", x - 130, y, 30, () -> { page--; init(); });
            button((page + 1) + " / " + pages, x - 96, y, 50, () -> {});
            button(">", x - 42, y, 30, () -> { page++; init(); });
            button("Настройки", x + 30, y, 100, () -> minecraft.setScreen(new SettingsScreen()));
        } catch (IOException e) {
            minecraft.player.sendSystemMessage(Component.literal("Ошибка меню: " + e.getMessage()));
        }
    }

    private void button(String text, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 20).build());
    }

    private int cellX(int slot) { return width / 2 - 130 + slot % 3 * 90; }
    private int cellY(int slot) { return 24 + slot / 3 * 92; }

    private Identifier picture(String name, int slot) throws IOException {
        Path png = Structures.dir().resolve(name + ".png");
        if (!Files.exists(png)) {
            Thumbnail.write(Structures.load(name, BlockPos.ZERO, Rotation.NONE), png);
        }
        Identifier id = Identifier.fromNamespaceAndPath(HouseBuilder.MOD_ID, "thumb/" + slot);
        try (InputStream in = Files.newInputStream(png)) {
            NativeImage image = NativeImage.read(in);
            minecraft.getTextureManager().register(id, new DynamicTexture(() -> "thumb", image));
        }
        return id;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, names.isEmpty() ? "Нет сохранённых построек" : "Постройки", width / 2, 8, 0xFFFFFFFF);
        for (int i = 0; i < pictures.size(); i++) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, pictures.get(i), cellX(i) + 8, cellY(i), 0, 0, 64, 64, 64, 64);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
