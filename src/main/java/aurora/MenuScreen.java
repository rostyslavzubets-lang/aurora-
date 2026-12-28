package aurora;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    private String dragging;
    private int offX, offY;

    MenuScreen() { super(Component.literal("Aurora Visuals")); }

    private int left() { return width / 2 - 70; }
    private int top() { return Math.max(20, height / 2 - 85); }

    @Override
    public void render(GuiGraphics c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x70000000);
        for (String name : Hud.PANELS) {
            var m = Aurora.config.modules.get(name);
            if (!m.on || minecraft.player == null) continue;
            Hud.drawPanel(c, minecraft, name);
            c.renderOutline(m.x, m.y, Hud.width(name), Hud.height(name), 0x80FFFFFF);
        }
        int x = left(), y = top();
        Hud.panel(c, x, y - 16, 140, 16);
        Hud.text(c, minecraft, "Aurora Visuals", x + 8, y - 12);
        for (var e : Aurora.config.modules.entrySet()) {
            Hud.panel(c, x, y, 140, 16);
            Hud.text(c, minecraft, e.getKey(), x + 8, y + 4);
            c.fill(x + 122, y + 4, x + 132, y + 12, e.getValue().on ? Hud.accent() : 0xFF444450);
            y += 17;
        }
        Hud.panel(c, x, y, 140, 16);
        c.drawString(font, "Change color", x + 8, y + 4, Hud.accent());
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left(), y = top();
        if (mx >= x && mx < x + 140) {
            for (var m : Aurora.config.modules.values()) {
                if (my >= y && my < y + 16) { m.on = !m.on; return true; }
                y += 17;
            }
            if (my >= y && my < y + 16) { Aurora.config.color = (Aurora.config.color + 1) % Hud.COLORS.length; return true; }
        }
        for (String name : Hud.PANELS) {
            var m = Aurora.config.modules.get(name);
            if (m.on && mx >= m.x && mx < m.x + Hud.width(name) && my >= m.y && my < m.y + Hud.height(name)) {
                dragging = name;
                offX = (int) mx - m.x;
                offY = (int) my - m.y;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging == null) return false;
        var m = Aurora.config.modules.get(dragging);
        m.x = Math.max(0, Math.min(width - Hud.width(dragging), (int) mx - offX));
        m.y = Math.max(0, Math.min(height - Hud.height(dragging), (int) my - offY));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return true;
    }

    @Override
    public void removed() { Aurora.config.save(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
