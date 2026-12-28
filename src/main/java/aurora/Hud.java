package aurora;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.effect.MobEffectInstance;

public class Hud {
    static final int[] COLORS = {0xFF8B7CFF, 0xFF4FD1C5, 0xFFFF7AA2, 0xFFFFC857};
    static final String[] PANELS = {"Watermark", "Info", "Keys", "Armor", "Effects"};

    static int accent() { return COLORS[Math.floorMod(Aurora.config.color, COLORS.length)]; }

    static int width(String name) {
        return switch (name) { case "Keys" -> 62; case "Armor" -> 76; case "Info" -> 130; default -> 110; };
    }

    static int height(String name) {
        return switch (name) { case "Keys" -> 62; case "Armor" -> 22; case "Info" -> 38; case "Effects" -> 36; default -> 14; };
    }

    static void panel(GuiGraphics c, int x, int y, int w, int h) {
        c.fill(x, y, x + w, y + h, 0xA0101018);
        c.fill(x, y, x + 2, y + h, accent());
    }

    static void text(GuiGraphics c, Minecraft mc, String s, int x, int y) {
        c.drawString(mc.font, s, x, y, 0xFFFFFFFF);
    }

    static void draw(GuiGraphics c, Minecraft mc) {
        for (String name : PANELS) {
            if (Aurora.config.on(name)) drawPanel(c, mc, name);
        }
        if (Aurora.config.on("Crosshair")) {
            int x = c.guiWidth() / 2, y = c.guiHeight() / 2;
            c.fill(x - 6, y, x - 2, y + 1, accent());
            c.fill(x + 3, y, x + 7, y + 1, accent());
            c.fill(x, y - 6, x + 1, y - 2, accent());
            c.fill(x, y + 3, x + 1, y + 7, accent());
        }
    }

    static void drawPanel(GuiGraphics c, Minecraft mc, String name) {
        var m = Aurora.config.modules.get(name);
        var p = mc.player;
        int x = m.x, y = m.y;
        switch (name) {
            case "Watermark" -> {
                panel(c, x, y, width(name), height(name));
                text(c, mc, "Aurora Visuals", x + 6, y + 3);
            }
            case "Info" -> {
                var net = mc.getConnection();
                var entry = net == null ? null : net.getPlayerInfo(p.getUUID());
                panel(c, x, y, width(name), height(name));
                text(c, mc, "FPS: " + mc.getFps(), x + 6, y + 3);
                text(c, mc, "Ping: " + (entry == null ? 0 : entry.getLatency()) + " ms", x + 6, y + 15);
                text(c, mc, "XYZ: " + p.blockPosition().getX() + " " + p.blockPosition().getY() + " " + p.blockPosition().getZ(), x + 6, y + 27);
            }
            case "Keys" -> {
                var o = mc.options;
                key(c, mc, "W", x + 21, y, 20, o.keyUp.isDown());
                key(c, mc, "A", x, y + 21, 20, o.keyLeft.isDown());
                key(c, mc, "S", x + 21, y + 21, 20, o.keyDown.isDown());
                key(c, mc, "D", x + 42, y + 21, 20, o.keyRight.isDown());
                key(c, mc, "___", x, y + 42, 62, o.keyJump.isDown());
            }
            case "Armor" -> {
                panel(c, x, y, width(name), height(name));
                EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (int i = 0; i < slots.length; i++) {
                    var stack = p.getItemBySlot(slots[i]);
                    c.renderItem(stack, x + 5 + i * 17, y + 3);
                    c.renderItemDecorations(mc.font, stack, x + 5 + i * 17, y + 3);
                }
            }
            case "Effects" -> {
                int line = 0;
                for (MobEffectInstance e : p.getActiveEffects()) {
                    String time = e.isInfiniteDuration() ? "∞" : (e.getDuration() / 20) + "s";
                    String s = e.getEffect().getDisplayName().getString() + " " + (e.getAmplifier() + 1) + "  " + time;
                    panel(c, x, y + line * 13, mc.font.width(s) + 12, 12);
                    text(c, mc, s, x + 6, y + line * 13 + 2);
                    line++;
                }
            }
        }
    }

    private static void key(GuiGraphics c, Minecraft mc, String label, int x, int y, int w, boolean down) {
        c.fill(x, y, x + w, y + 20, down ? accent() : 0xA0101018);
        c.drawCenteredString(mc.font, label, x + w / 2, y + 6, 0xFFFFFFFF);
    }
}
