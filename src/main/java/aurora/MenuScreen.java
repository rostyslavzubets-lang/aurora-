package aurora;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import java.util.Arrays;
import java.util.List;

public class MenuScreen extends Screen {
    private static final int R = 40, H = 180;
    private static final String[] TABS = {"Visuals", "HUD", "Utilities", "Color"};
    private static final List<String> UTIL = Arrays.asList("Sprint", "Auto Respawn", "Zoom (C)", "Hit sound", "Streamer mode");
    private static int tab;
    private int scroll;
    private boolean moving, picking;
    private String query = "", selected;
    private String[] slider;
    private Config.Module drag;
    private int offX, offY;

    MenuScreen() { super(Component.literal("Aurora Visuals")); }

    private int w() { return Math.min(300, width - 10); }
    private int left() { return selected == null ? (width - w()) / 2 : Math.max(5, (width - w() - 116) / 2) + 116; }
    private int top() { return Math.max(16, (height - H - 28) / 2 + 8); }
    private int cy() { return top() + 90; }

    private boolean hasSettings(String name) {
        return Arrays.stream(Config.SETTINGS).anyMatch(s -> s[0].equals(name));
    }

    private List<String> names() {
        if (!query.isEmpty()) return Aurora.config.modules.keySet().stream()
                .filter(n -> n.toLowerCase().contains(query.toLowerCase())).toList();
        if (tab == 1) return Arrays.asList(Config.HUD);
        if (tab == 2) return UTIL;
        return Arrays.stream(Config.VISUAL).filter(n -> !UTIL.contains(n)).toList();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0x90000000);
        if (minecraft.player == null) return;
        if (moving) {
            Hud.draw(g, minecraft, true);
            g.drawCenteredString(font, "Перетащи мышкой. Esc - назад", width / 2, height / 2 - 20, Hud.WHITE);
            return;
        }
        int x = left(), y = top(), w = w();
        Hud.round(g, x, y, w, H, 8, 0xF2121116);
        Hud.text(g, "✦ AuroraVisuals", width / 2 - font.width("✦ AuroraVisuals") / 2, y - 12, Hud.WHITE);
        for (int i = 0; i < 3; i++) Hud.text(g, TABS[i], x + 12 + i * 55, y + 11, i == tab ? Hud.WHITE : Hud.GRAY);
        Hud.round(g, x + w - 100, y + 6, 92, 17, 5, 0xFF1C1B22);
        Hud.text(g, query.isEmpty() ? "Поиск..." : query + "_", x + w - 93, y + 11, query.isEmpty() ? Hud.GRAY : Hud.WHITE);
        if (selected != null) {
            int px = x - 116, row = y + 28;
            Hud.round(g, px, y, 110, H, 8, 0xF2121116);
            Hud.text(g, selected, px + 10, y + 11, Hud.WHITE);
            for (String[] st : Config.SETTINGS) {
                if (!st[0].equals(selected)) continue;
                float v = Aurora.config.get(st[0], st[1]), lo = Float.parseFloat(st[2]), hi = Float.parseFloat(st[3]);
                String num = hi > 10 ? String.valueOf((int) v) : String.format("%.1f", v);
                Hud.text(g, st[1], px + 10, row, Hud.GRAY);
                Hud.text(g, num, px + 100 - font.width(num), row, Hud.WHITE);
                int k = (int) (90 * (v - lo) / (hi - lo));
                Hud.round(g, px + 10, row + 13, 90, 3, 1, 0xFF2C2B35);
                Hud.round(g, px + 10, row + 13, Math.max(3, k), 3, 1, Hud.accent());
                Hud.round(g, px + 7 + k, row + 11, 7, 7, 4, Hud.WHITE);
                row += 30;
            }
        }
        g.fill(x + 8, y + 27, x + w - 8, y + 28, 0xFF24232B);
        if (tab == 3) {
            wheel(g);
        } else {
            g.enableScissor(x, y + 32, x + w, y + H - 6);
            var list = names();
            int cw = (w - 24) / 2;
            for (int i = 0; i < list.size(); i++) {
                var m = Aurora.config.modules.get(list.get(i));
                int cx = x + 8 + i % 2 * (cw + 8), cy = y + 32 + i / 2 * 27 - scroll;
                m.anim += ((m.on ? 1 : 0) - m.anim) * 0.25f;
                Hud.round(g, cx, cy, cw, 23, 5, m.on ? 0xFF1F1D27 : 0xFF18171D);
                Hud.text(g, list.get(i), cx + 9, cy + 8, m.on ? Hud.WHITE : Hud.GRAY);
                if (hasSettings(list.get(i))) Hud.text(g, "···", cx + cw - 42, cy + 7, Hud.GRAY);
                Hud.round(g, cx + cw - 28, cy + 6, 20, 11, 6, m.on ? Hud.accent() : 0xFF2C2B35);
                Hud.round(g, cx + cw - 26 + Math.round(9 * m.anim), cy + 8, 7, 7, 4, m.on ? Hud.WHITE : 0xFF6A6874);
            }
            g.disableScissor();
        }
        if (tab != 3) {
            int rows = (names().size() + 1) / 2 * 27, view = H - 38;
            if (rows > view) Hud.round(g, x + w - 5, y + 32 + scroll * view / rows, 2, view * view / rows, 1, 0xFF4A4856);
        }
        Hud.round(g, width / 2 - 45, y + H + 4, 90, 24, 8, 0xF2121116);
        String[] icons = {"⚙", "✥", "◐"};
        for (int i = 0; i < 3; i++) {
            int ix = width / 2 - 40 + i * 30;
            if (i == (tab == 3 ? 2 : 0)) Hud.round(g, ix, y + H + 7, 20, 18, 5, Hud.accent());
            g.drawCenteredString(font, icons[i], ix + 10, y + H + 12, Hud.WHITE);
        }
    }

    private void wheel(GuiGraphics g) {
        int cx = width / 2, cy = cy();
        for (int x = -R; x < R; x += 2) {
            for (int y = -R; y < R; y += 2) {
                double d = Math.hypot(x + 1, y + 1);
                if (d > R) continue;
                float hue = (float) (Math.atan2(y + 1, x + 1) / (Math.PI * 2) + 1) % 1f;
                g.fill(cx + x, cy + y, cx + x + 2, cy + y + 2, 0xFF000000 | Mth.hsvToRgb(hue, (float) (d / R), 1f));
            }
        }
        double a = Aurora.config.hue * Math.PI * 2;
        Hud.round(g, cx + (int) (Math.cos(a) * Aurora.config.sat * R) - 3, cy + (int) (Math.sin(a) * Aurora.config.sat * R) - 3, 6, 6, 3, 0xFF000000);
        Hud.round(g, cx - R, cy + R + 8, R * 2, 10, 5, Hud.accent());
    }

    private void pick(double mx, double my) {
        double dx = mx - width / 2, dy = my - cy();
        Aurora.config.hue = (float) (Math.atan2(dy, dx) / (Math.PI * 2) + 1) % 1f;
        Aurora.config.sat = (float) Math.min(1, Math.hypot(dx, dy) / R);
        Aurora.config.modules.get("Rainbow").on = false;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left(), y = top(), w = w();
        if (moving) {
            for (String name : Config.HUD) {
                var m = Aurora.config.modules.get(name);
                int ex = Math.max(4, Math.min(m.x, width - m.w - 4)), ey = Math.max(4, Math.min(m.y, height - m.h - 4));
                if (m.on && mx >= ex && mx < ex + m.w && my >= ey && my < ey + m.h) {
                    drag = m;
                    offX = (int) mx - ex;
                    offY = (int) my - ey;
                }
            }
        } else if (my >= y + H + 4 && my < y + H + 28) {
            int i = (int) Math.floor((mx - (width / 2 - 45)) / 30);
            if (i == 0) { tab = 0; scroll = 0; }
            if (i == 1) moving = true;
            if (i == 2) { tab = 3; query = ""; selected = null; }
        } else if (selected != null && mx >= x - 116 && mx < x - 6) {
            int row = y + 28;
            for (String[] st : Config.SETTINGS) {
                if (!st[0].equals(selected)) continue;
                if (my >= row + 6 && my < row + 22) { slider = st; slide(mx); }
                row += 30;
            }
        } else if (my >= y && my < y + 28) {
            for (int i = 0; i < 3; i++)
                if (mx >= x + 8 + i * 55 && mx < x + 63 + i * 55) { tab = i; scroll = 0; query = ""; }
        } else if (tab == 3) {
            if (Math.hypot(mx - width / 2, my - cy()) <= R) { picking = true; pick(mx, my); }
        } else if (my >= y + 32 && my < y + H - 6) {
            var list = names();
            int cw = (w - 24) / 2;
            for (int i = 0; i < list.size(); i++) {
                int cx = x + 8 + i % 2 * (cw + 8), cy = y + 32 + i / 2 * 27 - scroll;
                if (mx >= cx && mx < cx + cw && my >= cy && my < cy + 23) {
                    var m = Aurora.config.modules.get(list.get(i));
                    boolean dots = hasSettings(list.get(i)) && mx >= cx + cw - 46 && mx < cx + cw - 30;
                    if (button == 1 || dots) {
                        selected = hasSettings(list.get(i)) && !list.get(i).equals(selected) ? list.get(i) : null;
                    } else m.on = !m.on;
                }
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        int max = tab == 3 ? 0 : Math.max(0, (names().size() + 1) / 2 * 27 - (H - 38));
        scroll = Math.max(0, Math.min(max, scroll - (int) (amount * 20)));
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (picking) pick(mx, my);
        if (slider != null) slide(mx);
        if (drag != null) {
            drag.x = Math.max(0, Math.min(width - drag.w, (int) mx - offX));
            drag.y = Math.max(0, Math.min(height - drag.h, (int) my - offY));
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        drag = null;
        picking = false;
        slider = null;
        return true;
    }

    private void slide(double mx) {
        float lo = Float.parseFloat(slider[2]), hi = Float.parseFloat(slider[3]);
        float k = (float) Math.max(0, Math.min(1, (mx - (left() - 106)) / 90));
        Aurora.config.values.put(slider[0] + slider[1], lo + (hi - lo) * k);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (moving || query.length() >= 12) return false;
        query += c;
        scroll = 0;
        if (tab == 3) tab = 0;
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() { return !moving; }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (moving && key == 256) { moving = false; drag = null; return true; }
        if (key == 259 && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            scroll = 0;
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void removed() { Aurora.config.save(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
