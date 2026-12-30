package com.example.housebuilder;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.imageio.ImageIO;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Картинка постройки 128x128 (изометрия по цветам блоков). */
final class Thumbnail {
    static int color(BlockState state) {
        int c = state.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col;
        return c != 0 ? c : 0xA8D8E8; // стекло и прочее без цвета
    }

    static void write(List<Structures.Placement> source, Path file) throws IOException {
        List<Structures.Placement> blocks = new ArrayList<>(source);
        blocks.sort(Comparator.comparingInt(p -> p.pos().getX() + p.pos().getY() + p.pos().getZ()));
        double minX = 1e9, maxX = -1e9, minY = 1e9, maxY = -1e9;
        for (var p : blocks) {
            BlockPos b = p.pos();
            double x = b.getX() - b.getZ(), y = (b.getX() + b.getZ()) / 2.0 - b.getY();
            minX = Math.min(minX, x - 1); maxX = Math.max(maxX, x + 1);
            minY = Math.min(minY, y - 0.5); maxY = Math.max(maxY, y + 1.5);
        }
        double s = 124 / Math.max(maxX - minX, maxY - minY);
        BufferedImage image = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        for (var p : blocks) {
            BlockPos b = p.pos();
            double cx = 64 + (b.getX() - b.getZ() - (minX + maxX) / 2) * s;
            double cy = 64 + ((b.getX() + b.getZ()) / 2.0 - b.getY() - (minY + maxY) / 2) * s;
            Color c = new Color(color(p.state()));
            face(g, c, cx, cy, s, new double[] {0, 1, 0, -1}, new double[] {-.5, 0, .5, 0});
            face(g, c.darker(), cx, cy, s, new double[] {-1, 0, 0, -1}, new double[] {0, .5, 1.5, 1});
            face(g, c.darker().darker(), cx, cy, s, new double[] {0, 1, 1, 0}, new double[] {.5, 0, 1, 1.5});
        }
        g.dispose();
        ImageIO.write(image, "png", file.toFile());
    }

    private static void face(Graphics2D g, Color c, double cx, double cy, double s, double[] dx, double[] dy) {
        int[] x = new int[4], y = new int[4];
        for (int i = 0; i < 4; i++) {
            x[i] = (int) Math.round(cx + dx[i] * s);
            y[i] = (int) Math.round(cy + dy[i] * s);
        }
        g.setColor(c);
        g.fillPolygon(x, y, 4);
        g.drawPolygon(x, y, 4);
    }
}
