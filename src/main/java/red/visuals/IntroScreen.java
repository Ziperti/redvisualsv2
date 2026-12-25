package red.visuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class IntroScreen extends Screen {
    private static final String[] NAMES = {"Одиночная игра", "Сетевая игра", "Обычное меню", "Выход"};
    private final Screen title;
    private final long start = System.currentTimeMillis();

    public IntroScreen(Screen title) {
        super(Component.literal("Red Visuals"));
        this.title = title;
    }

    private float progress(int delayMs) {
        float t = Math.max(0, Math.min(1, (System.currentTimeMillis() - start - delayMs) / 600f));
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private int buttonX(int i) {
        int from = i % 2 == 0 ? -160 : width + 160;
        return (int) (from + (width / 2 - 80 - from) * progress(700 + i * 150));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.fillGradient(0, 0, width, height, 0xFF4A0008, 0xFF120002);
        long t = System.currentTimeMillis() - start;
        for (int i = 0; i < 60; i++) { // белые искры на тёмно-красном
            int x = (i * 97) % Math.max(1, width);
            int y = height - (int) ((t / (15 + i % 20) + i * 53) % Math.max(1, height));
            g.fill(x, y, x + 2, y + 2, 0x60FFFFFF);
        }
        float s = progress(0);
        MenuScreen.diamond(g, width / 2, height / 4, (int) (30 * s), (int) (42 * s), 0xFFFFFFFF);
        MenuScreen.diamond(g, width / 2, height / 4, (int) (27 * s), (int) (38 * s), 0xFF600010);
        g.drawCenteredString(font, "R", width / 2, height / 4 - 4, 0xFFFFFFFF);
        for (int i = 0; i < 4; i++) {
            int x = buttonX(i), y = height / 2 - 10 + i * 26;
            boolean over = mx >= x && mx < x + 160 && my >= y && my < y + 20;
            g.fill(x, y, x + 160, y + 20, over ? 0xFFFFFFFF : 0xC0800015);
            g.drawCenteredString(font, NAMES[i], x + 80, y + 6, over ? 0xFF600010 : 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        for (int i = 0; i < 4; i++) {
            int x = buttonX(i), y = height / 2 - 10 + i * 26;
            if (e.x() >= x && e.x() < x + 160 && e.y() >= y && e.y() < y + 20) {
                switch (i) {
                    case 0 -> minecraft.setScreen(new SelectWorldScreen(title));
                    case 1 -> minecraft.setScreen(new JoinMultiplayerScreen(title));
                    case 2 -> minecraft.setScreen(title);
                    default -> minecraft.stop();
                }
                return true;
            }
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public void onClose() { minecraft.setScreen(title); }
}
