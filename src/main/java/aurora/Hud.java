package aurora;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Hud {
    static final long START = System.currentTimeMillis();
    static final int BG = 0xE6141318, WHITE = 0xFFFFFFFF, GRAY = 0xFF8A8894;

    static int accent() {
        var c = Aurora.config;
        float hue = c.on("Rainbow") ? (System.currentTimeMillis() % 6000) / 6000f : c.hue;
        return 0xFF000000 | Mth.hsvToRgb(hue, c.sat, 0.95f);
    }

    static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        g.pose().pushPose();
        g.pose().scale(0.5f, 0.5f, 1f);
        int X = x * 2, Y = y * 2, W = w * 2, H = h * 2, R = Math.min(r * 2, Math.min(W, H) / 2);
        g.fill(X, Y + R, X + W, Y + H - R, color);
        for (int i = 0; i < R; i++) {
            double dy = R - i - 0.5;
            int in = R - (int) Math.round(Math.sqrt(R * R - dy * dy));
            g.fill(X + in, Y + i, X + W - in, Y + i + 1, color);
            g.fill(X + in, Y + H - i - 1, X + W - in, Y + H - i, color);
        }
        g.pose().popPose();
    }

    static void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(Minecraft.getInstance().font, s, x, y, color, false);
    }

    static void draw(GuiGraphics g, Minecraft mc, boolean editing) {
        for (String name : Config.HUD) {
            var m = Aurora.config.modules.get(name);
            if (!m.on) continue;
            int x = Math.max(4, Math.min(m.x, g.guiWidth() - m.w - 4));
            int y = Math.max(4, Math.min(m.y, g.guiHeight() - m.h - 4));
            element(g, mc, name, m, x, y, editing);
            if (editing) g.renderOutline(x - 1, y - 1, m.w + 2, m.h + 2, accent());
        }
    }

    private static void card(GuiGraphics g, Config.Module m, int x, int y, int w, int h) {
        m.w = w;
        m.h = h;
        round(g, x, y, w, h, 5, BG);
    }

    private static void element(GuiGraphics g, Minecraft mc, String name, Config.Module m, int x, int y, boolean editing) {
        var p = mc.player;
        var f = mc.font;
        var net = mc.getConnection();
        var info = net == null ? null : net.getPlayerInfo(p.getUUID());
        String ping = (info == null ? 0 : info.getLatency()) + " ms";
        String s = null;
        switch (name) {
            case "Watermark" -> {
                String me = Aurora.config.on("Streamer mode") ? "Player" : p.getGameProfile().getName();
                String all = me + "   " + ping + "   " + mc.getFps() + " FPS";
                card(g, m, x, y, f.width(all) + 34, 17);
                text(g, "✦", x + 8, y + 5, accent());
                text(g, all, x + 24, y + 5, WHITE);
                return;
            }
            case "Keybinds" -> {
                card(g, m, x, y, 90, 46);
                text(g, "⌘ Keybinds", x + 7, y + 6, WHITE);
                var keys = new net.minecraft.client.KeyMapping[]{Aurora.menu, Aurora.zoom};
                for (int i = 0; i < 2; i++) {
                    String k = i == 0 ? "RShift" : keys[i].getTranslatedKeyMessage().getString();
                    text(g, i == 0 ? "Menu" : "Zoom", x + 7, y + 20 + i * 12, GRAY);
                    text(g, k, x + 83 - f.width(k), y + 20 + i * 12, WHITE);
                }
                return;
            }
            case "Friends", "Marks" -> {
                List<String> rows = Extra.lines(name);
                if (rows.isEmpty() && !editing) return;
                card(g, m, x, y, 140, 20 + rows.size() * 11);
                text(g, name, x + 8, y + 6, accent());
                for (int i = 0; i < rows.size(); i++) text(g, rows.get(i), x + 8, y + 18 + i * 11, WHITE);
                return;
            }
            case "Effects" -> {
                var list = new ArrayList<>(p.getActiveEffects());
                if (list.isEmpty() && !editing) return;
                card(g, m, x, y, 130, 20 + list.size() * 13);
                text(g, "Potions", x + 8, y + 6, WHITE);
                for (int i = 0; i < list.size(); i++) {
                    var e = list.get(i);
                    int ry = y + 19 + i * 13;
                    g.fill(x + 7, ry, x + 8, ry + 9, 0xFF000000 | e.getEffect().getColor());
                    g.blit(x + 11, ry, 0, 9, 9, mc.getMobEffectTextures().get(e.getEffect()));
                    String t = e.isInfiniteDuration() ? "∞" : e.getDuration() / 1200 + "m" + e.getDuration() / 20 % 60 + "s";
                    String n = e.getEffect().getDisplayName().getString() + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "");
                    text(g, f.plainSubstrByWidth(n, 72), x + 24, ry + 1, WHITE);
                    text(g, t, x + 124 - f.width(t), ry + 1, GRAY);
                }
                return;
            }
            case "Target" -> {
                LivingEntity t = Aurora.target();
                if (t == null && !editing) return;
                if (t == null) t = p;
                card(g, m, x, y, 130, 34);
                int tx = x + 8;
                if (t instanceof AbstractClientPlayer pl) {
                    PlayerFaceRenderer.draw(g, pl.getSkinTextureLocation(), x + 7, y + 6, 14);
                    tx = x + 27;
                }
                text(g, f.plainSubstrByWidth(t.getName().getString(), x + 122 - tx), tx, y + 9, WHITE);
                float k = Math.min(1f, t.getHealth() / t.getMaxHealth());
                round(g, x + 7, y + 24, 92, 5, 2, 0xFF2A2933);
                round(g, x + 7, y + 24, Math.max(4, (int) (92 * k)), 5, 2, accent());
                text(g, (int) Math.ceil(t.getHealth()) + "hp", x + 104, y + 22, accent());
                return;
            }
            case "Armor" -> {
                card(g, m, x, y, 93, 22);
                EquipmentSlot[] slots = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (int i = 0; i < 5; i++) {
                    var it = p.getItemBySlot(slots[i]);
                    g.renderItem(it, x + 4 + i * 17, y + 3);
                    g.renderItemDecorations(f, it, x + 4 + i * 17, y + 3);
                }
                return;
            }
            case "Keys" -> {
                m.w = 62; m.h = 62;
                var o = mc.options;
                key(g, "W", x + 21, y, 20, o.keyUp.isDown());
                key(g, "A", x, y + 21, 20, o.keyLeft.isDown());
                key(g, "S", x + 21, y + 21, 20, o.keyDown.isDown());
                key(g, "D", x + 42, y + 21, 20, o.keyRight.isDown());
                key(g, "___", x, y + 42, 62, o.keyJump.isDown());
                return;
            }
            case "Mouse" -> {
                m.w = 62; m.h = 20;
                key(g, "LMB", x, y, 30, mc.options.keyAttack.isDown());
                key(g, "RMB", x + 32, y, 30, mc.options.keyUse.isDown());
                return;
            }
            case "Array list" -> {
                List<String> on = new ArrayList<>();
                for (String v : Config.VISUAL) if (Aurora.config.on(v)) on.add(v);
                card(g, m, x, y, 90, 8 + on.size() * 10);
                for (int i = 0; i < on.size(); i++) text(g, on.get(i), x + 7, y + 5 + i * 10, WHITE);
                return;
            }
            case "Cooldowns" -> {
                for (Item it : new Item[]{Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.SHIELD, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE}) {
                    float left = p.getCooldowns().getCooldownPercent(it, 0);
                    if (left > 0) s = (s == null ? "" : s + "  ") + it.getDescription().getString() + " " + (int) (left * 100) + "%";
                }
                if (s == null) { if (!editing) return; s = "Cooldowns"; }
            }
            case "FPS" -> s = "FPS: " + mc.getFps();
            case "Ping" -> s = "Ping: " + ping;
            case "Coords" -> s = Aurora.config.on("Streamer mode") ? "XYZ: скрыто" : "XYZ: " + p.blockPosition().getX() + " " + p.blockPosition().getY() + " " + p.blockPosition().getZ();
            case "Direction" -> s = "Dir: " + p.getDirection().getName();
            case "Speed" -> s = String.format("Speed: %.1f b/s", Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 20);
            case "Clock" -> s = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            case "Session" -> {
                long t = (System.currentTimeMillis() - START) / 1000;
                s = String.format("Played: %d:%02d:%02d", t / 3600, t / 60 % 60, t % 60);
            }
            case "Biome" -> s = mc.level.getBiome(p.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("?");
            case "Memory" -> s = "RAM: " + (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576 + " MB";
            case "CPS" -> s = "CPS: " + Aurora.cps(Aurora.left) + " | " + Aurora.cps(Aurora.right);
            case "Health" -> s = String.format("HP: %.1f", p.getHealth() + p.getAbsorptionAmount());
            case "Held item" -> s = p.getMainHandItem().isEmpty() ? "Hand: -" : p.getMainHandItem().getHoverName().getString();
            case "Saturation" -> s = String.format("Saturation: %.1f", p.getFoodData().getSaturationLevel());
            case "Totems" -> s = "Totems: " + p.getInventory().countItem(Items.TOTEM_OF_UNDYING);
        }
        if (s == null) return;
        card(g, m, x, y, f.width(s) + 16, 17);
        text(g, s, x + 8, y + 5, WHITE);
    }

    private static void key(GuiGraphics g, String label, int x, int y, int w, boolean down) {
        round(g, x, y, w, 20, 4, down ? accent() : BG);
        g.drawCenteredString(Minecraft.getInstance().font, label, x + w / 2, y + 6, WHITE);
    }
}
