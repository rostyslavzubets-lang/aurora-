package aurora;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LanguageSelectScreen;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.ModListScreen;

public class MainMenu extends Screen {
    private static final String[] BUTTONS = {"Одиночная игра", "Сетевая игра", "Моды"};
    private static final String[] ICONS = {"⚙", "A", "✖"};
    private final PanoramaRenderer panorama = new PanoramaRenderer(TitleScreen.CUBE_MAP);

    MainMenu() { super(Component.literal("Aurora Visuals")); }

    private boolean over(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        panorama.render(delta, 1f);
        g.fill(0, 0, width, height, 0xC8101016);
        int cx = width / 2, top = height / 2 - 70;
        g.pose().pushPose();
        g.pose().translate(cx, top, 0);
        g.pose().scale(1.8f, 1.8f, 1f);
        int tw = font.width("✦ AuroraVisuals");
        Hud.text(g, "✦", -tw / 2, 0, Hud.accent());
        Hud.text(g, "AuroraVisuals", -tw / 2 + font.width("✦ "), 0, Hud.WHITE);
        g.pose().popPose();
        for (int i = 0; i < 3; i++) {
            int y = top + 36 + i * 25;
            boolean hover = over(mx, my, cx - 100, y, 200, 21);
            Hud.round(g, cx - 100, y, 200, 21, 5, hover ? (Hud.accent() & 0xFFFFFF) | 0x80000000 : 0xC016151C);
            g.drawCenteredString(font, BUTTONS[i], cx, y + 7, hover ? Hud.WHITE : 0xFFB0AEBA);
        }
        for (int i = 0; i < 3; i++) {
            int x = cx - 40 + i * 28, y = top + 120;
            Hud.round(g, x, y, 23, 21, 5, over(mx, my, x, y, 23, 21) ? Hud.accent() : 0xC016151C);
            g.drawCenteredString(font, ICONS[i], x + 12, y + 7, Hud.WHITE);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        int cx = width / 2, top = height / 2 - 70;
        for (int i = 0; i < 3; i++) {
            if (!over(mx, my, cx - 100, top + 36 + i * 25, 200, 21)) continue;
            if (i == 0) minecraft.setScreen(new SelectWorldScreen(this));
            else if (i == 1) minecraft.setScreen(new JoinMultiplayerScreen(this));
            else minecraft.setScreen(new ModListScreen(this));
            return true;
        }
        for (int i = 0; i < 3; i++) {
            if (!over(mx, my, cx - 40 + i * 28, top + 120, 23, 21)) continue;
            if (i == 0) minecraft.setScreen(new OptionsScreen(this, minecraft.options));
            else if (i == 1) minecraft.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager()));
            else minecraft.stop();
            return true;
        }
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
