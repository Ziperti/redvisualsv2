package red.visuals;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"Эффекты", "HUD", "Бой", "Экран"};
    private static int tab = 0;

    private record Row(Supplier<String> label, Runnable left, Runnable right) {}

    public MenuScreen() { super(Component.literal("Red Visuals")); }

    private Row toggle(String title, String key) {
        Runnable flip = () -> RedVisuals.ON.put(key, !RedVisuals.ON.get(key));
        return new Row(() -> title + ": " + (RedVisuals.ON.get(key) ? "вкл" : "выкл"), flip, flip);
    }

    private List<Row> rows() {
        return switch (tab) {
            case 0 -> List.of(toggle("Кольца прыжка", "rings"), toggle("След", "trail"), toggle("Частицы удара", "hits"),
                    toggle("Кольцо на цели", "target"), toggle("Шляпа", "hat"), toggle("Ночная тень", "shadow"),
                    new Row(() -> "Килл-эффект: " + Extras.KILLS[Extras.kill],
                            () -> Extras.kill = (Extras.kill + 1) % Extras.KILLS.length,
                            () -> Extras.kill = (Extras.kill + Extras.KILLS.length - 1) % Extras.KILLS.length));
            case 1 -> List.of(toggle("HUD", "hud"), toggle("Прицел", "crosshair"));
            case 2 -> List.of(toggle("Автоклик ЛКМ (одиночная)", "clickL"),
                    new Row(() -> "Задержка ЛКМ: " + Extras.delayL * 50 + " мс",
                            () -> Extras.delayL = Math.min(20, Extras.delayL + 1), () -> Extras.delayL = Math.max(1, Extras.delayL - 1)),
                    toggle("Автоклик ПКМ (одиночная)", "clickR"),
                    new Row(() -> "Задержка ПКМ: " + Extras.delayR * 50 + " мс",
                            () -> Extras.delayR = Math.min(20, Extras.delayR + 1), () -> Extras.delayR = Math.max(1, Extras.delayR - 1)));
            default -> List.of(new Row(() -> "Растяг: x" + Extras.aspect(),
                            () -> Extras.aspect = (Extras.aspect + 1) % Extras.ASPECTS.length,
                            () -> Extras.aspect = (Extras.aspect + Extras.ASPECTS.length - 1) % Extras.ASPECTS.length),
                    toggle("Fullbright", "fullbright"));
        };
    }

    // Центры четырёх разделов внутри ромба: верх, право, низ, лево
    private int[] tabPos(int i) {
        int cx = width / 4, cy = height / 2;
        int[][] o = {{0, -55}, {38, 0}, {0, 55}, {-38, 0}};
        return new int[]{cx + o[i][0], cy + o[i][1]};
    }

    static void diamond(GuiGraphics g, int cx, int cy, int w, int h, int color) {
        for (int dy = -h; dy <= h; dy++) {
            int half = w * (h - Math.abs(dy)) / Math.max(1, h);
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.fillGradient(0, 0, width, height, 0xC0300006, 0xC0100002);
        int cx = width / 4, cy = height / 2;
        diamond(g, cx, cy, 78, 110, 0xFFFFFFFF);
        diamond(g, cx, cy, 75, 106, 0xF0400008);
        g.drawCenteredString(font, "R", cx, cy - 4, 0xFFFFFFFF);
        for (int i = 0; i < 4; i++) {
            int[] p = tabPos(i);
            g.drawCenteredString(font, TABS[i], p[0], p[1] - 4, i == tab ? 0xFFFF4050 : 0xFFDDDDDD);
        }
        int rx = width / 2, ry = height / 2 - 80;
        g.drawString(font, TABS[tab] + "  (ЛКМ / ПКМ)", rx, ry - 14, 0xFFFFFFFF);
        for (Row row : rows()) {
            boolean over = mx >= rx && mx < rx + 180 && my >= ry && my < ry + 20;
            g.fill(rx, ry, rx + 180, ry + 20, over ? 0xFFA01020 : 0xC0500010);
            g.fill(rx, ry, rx + 2, ry + 20, 0xFFFFFFFF);
            g.drawString(font, row.label().get(), rx + 8, ry + 6, 0xFFFFFFFF);
            ry += 23;
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        for (int i = 0; i < 4; i++) {
            int[] p = tabPos(i);
            if (Math.abs(e.x() - p[0]) < 30 && Math.abs(e.y() - p[1]) < 12) { tab = i; return true; }
        }
        int rx = width / 2, ry = height / 2 - 80;
        for (Row row : rows()) {
            if (e.x() >= rx && e.x() < rx + 180 && e.y() >= ry && e.y() < ry + 20) {
                (e.button() == 1 ? row.right() : row.left()).run();
                return true;
            }
            ry += 23;
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
