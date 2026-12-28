package aurora;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.Event;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;

public class Extra {
    static final KeyMapping mark = new KeyMapping("Aurora mark", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "Aurora Visuals");
    static final KeyMapping unmark = new KeyMapping("Aurora remove mark", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "Aurora Visuals");
    private static final List<Object[]> bubbles = new ArrayList<>();
    private static boolean dead;

    static void register() {
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener(Extra::onTick);
        bus.addListener(Extra::onAttack);
        bus.addListener(Extra::onMouse);
        bus.addListener(Extra::onName);
        bus.addListener(Extra::onFogColor);
        bus.addListener(Extra::onFog);
        bus.addListener(Extra::onLoading);
    }

    private static boolean on(String s) { return Aurora.config.on(s); }

    private static String place() {
        Minecraft mc = Minecraft.getInstance();
        var server = mc.getCurrentServer();
        return (server == null ? "local" : server.ip) + "|" + mc.level.dimension().location().getPath();
    }

    private static String here() {
        var p = Minecraft.getInstance().player.blockPosition();
        return place() + "|" + p.getX() + "|" + p.getY() + "|" + p.getZ();
    }

    private static String describe(String label, String stored) {
        String[] s = stored.split("\\|");
        if (s.length != 5 || !(s[0] + "|" + s[1]).equals(place())) return null;
        var p = Minecraft.getInstance().player.blockPosition();
        int dist = (int) Math.hypot(Integer.parseInt(s[2]) - p.getX(), Integer.parseInt(s[4]) - p.getZ());
        String xyz = on("Streamer mode") ? "" : "  " + s[2] + " " + s[3] + " " + s[4];
        return label + " " + dist + "m" + xyz;
    }

    static List<String> lines(String name) {
        Minecraft mc = Minecraft.getInstance();
        List<String> out = new ArrayList<>();
        if (name.equals("Marks")) {
            if (Aurora.config.death != null) {
                String d = describe("☠ Смерть", Aurora.config.death);
                if (d != null) out.add(d);
            }
            int i = 1;
            for (String s : Aurora.config.marks) {
                String d = describe("◆ " + i++, s);
                if (d != null) out.add(d);
            }
        } else if (mc.getConnection() != null) {
            for (String friend : Aurora.config.friends)
                if (mc.getConnection().getPlayerInfo(friend) != null) out.add("● " + friend);
        }
        return out;
    }

    private static void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.player == null || mc.level == null) return;
        while (mark.consumeClick()) {
            Aurora.config.marks.add(here());
            Aurora.config.save();
        }
        while (unmark.consumeClick()) {
            var list = Aurora.config.marks;
            for (int i = list.size() - 1; i >= 0; i--) {
                if (list.get(i).startsWith(place() + "|")) { list.remove(i); break; }
            }
            Aurora.config.save();
        }
        boolean now = mc.screen instanceof DeathScreen;
        if (now && !dead) {
            Aurora.config.death = here();
            Aurora.config.save();
        }
        dead = now;
        if (on("Cherry petals") && !mc.isPaused()) {
            var p = mc.player;
            for (int i = 0; i < 2; i++)
                mc.level.addParticle(ParticleTypes.CHERRY_LEAVES, p.getX() + Math.random() * 14 - 7,
                        p.getY() + 3 + Math.random() * 3, p.getZ() + Math.random() * 14 - 7, 0, 0, 0);
        }
    }

    private static void onAttack(AttackEntityEvent e) {
        if (!e.getEntity().level().isClientSide || !on("Hit bubble") || !(e.getTarget() instanceof LivingEntity t)) return;
        bubbles.add(new Object[]{t.position().add(0, t.getBbHeight() / 2, 0), System.currentTimeMillis()});
    }

    private static void onMouse(InputEvent.MouseButton.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || e.getButton() != 2 || e.getAction() != GLFW.GLFW_PRESS) return;
        if (!(mc.crosshairPickEntity instanceof Player pl)) return;
        String name = pl.getGameProfile().getName();
        if (!Aurora.config.friends.remove(name)) Aurora.config.friends.add(name);
        Aurora.config.save();
    }

    private static void onName(RenderNameTagEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (!(e.getEntity() instanceof Player pl)) return;
        boolean self = pl == mc.player;
        boolean friend = Aurora.config.friends.contains(pl.getGameProfile().getName());
        if (self && !on("Self name tag")) return;
        if (!self && !friend) return;
        Component name = self && on("Streamer mode") ? Component.literal("Player") : e.getContent();
        if (self && on("Aur badge"))
            name = Component.literal("Aur ").withStyle(ChatFormatting.LIGHT_PURPLE).append(name);
        if (friend) name = Component.literal("★ ").withStyle(ChatFormatting.GREEN).append(name);
        e.setContent(name);
        if (self) e.setResult(Event.Result.ALLOW);
    }

    private static void onFogColor(ViewportEvent.ComputeFogColor e) {
        if (!on("Custom fog")) return;
        int c = Hud.accent();
        e.setRed((c >> 16 & 255) / 255f);
        e.setGreen((c >> 8 & 255) / 255f);
        e.setBlue((c & 255) / 255f);
    }

    private static void onFog(ViewportEvent.RenderFog e) {
        var p = Minecraft.getInstance().player;
        if (!on("Custom fog") || p == null || e.getType() != FogType.NONE
                || p.hasEffect(MobEffects.BLINDNESS) || p.hasEffect(MobEffects.DARKNESS)) return;
        float k = Aurora.config.get("Custom fog", "Distance");
        e.setNearPlaneDistance(e.getNearPlaneDistance() * k);
        e.setFarPlaneDistance(e.getFarPlaneDistance() * k);
        e.setCanceled(true);
    }

    private static void onLoading(ScreenEvent.BackgroundRendered e) {
        var s = e.getScreen();
        if (!on("Loading screen") || !(s instanceof LevelLoadingScreen || s instanceof ReceivingLevelScreen
                || s instanceof ConnectScreen || s instanceof ProgressScreen || s instanceof GenericDirtMessageScreen)) return;
        GuiGraphics g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight(), rgb = Hud.accent() & 0xFFFFFF;
        double time = System.currentTimeMillis() / 1000.0;
        g.fillGradient(0, 0, w, h, 0xFF0B0A12, 0xFF17132A);
        for (int x = 0; x < w; x += 3) {
            for (int band = 0; band < 3; band++) {
                int y = (int) (h * (0.22 + band * 0.24) + Math.sin(x / 60.0 + time + band * 2) * 18
                        + Math.sin(x / 23.0 - time * 0.7) * 6);
                g.fillGradient(x, y - 30, x + 3, y, rgb, 0x38000000 | rgb);
                g.fillGradient(x, y, x + 3, y + 8, 0x38000000 | rgb, rgb);
            }
        }
        var font = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(w / 2f, h / 7f, 0);
        g.pose().scale(2f, 2f, 1f);
        g.drawCenteredString(font, "✦ AuroraVisuals", 0, 0, 0xFFFFFFFF);
        g.pose().popPose();
        for (int i = 0; i < 8; i++) {
            double a = time * 4 - i * 0.55;
            Hud.round(g, w / 2 + (int) (Math.cos(a) * 11) - 2, h - 26 + (int) (Math.sin(a) * 11) - 2, 4, 4, 2,
                    ((255 - i * 28) << 24) | rgb);
        }
    }

    static void overlay(GuiGraphics g) {
        var p = Minecraft.getInstance().player;
        if (!on("Hit color") || p.hurtTime <= 0) return;
        int c = (Hud.accent() & 0xFFFFFF) | (p.hurtTime * 14 << 24);
        int w = g.guiWidth(), h = g.guiHeight();
        g.fillGradient(0, 0, w, h / 4, c, c & 0xFFFFFF);
        g.fillGradient(0, h * 3 / 4, w, h, c & 0xFFFFFF, c);
    }

    static void world(BufferBuilder b, Matrix4f m, float pt) {
        long now = System.currentTimeMillis();
        bubbles.removeIf(x -> now - (long) x[1] > 500);
        for (Object[] x : bubbles) {
            float k = (now - (long) x[1]) / 500f;
            Aurora.ring(b, m, (Vec3) x[0], k * 0.7, k * 0.7 + 0.1, 0, 1 - k, 1 - k);
        }
        LivingEntity t = Aurora.target();
        if (!on("Target orbits") || t == null) return;
        Vec3 center = t.getPosition(pt).add(0, t.getBbHeight() / 2, 0);
        for (int ghost = 0; ghost < 3; ghost++) {
            for (int i = 0; i < 14; i++) {
                double a = now / 250.0 + ghost * Math.PI * 2 / 3 - i * 0.12;
                Vec3 pos = center.add(Math.cos(a) * t.getBbWidth(), Math.sin(a * 0.7 + ghost) * 0.4, Math.sin(a) * t.getBbWidth());
                double r = 0.09 * (1 - i / 14.0);
                Aurora.ring(b, m, pos, 0, r, r, 1 - i / 14f, 0.4f);
            }
        }
    }
}
