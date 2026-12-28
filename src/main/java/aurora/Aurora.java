package aurora;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

@Mod("aurora_visuals")
public class Aurora {
    static Config config;
    static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static LivingEntity target;
    private static long hitTime;
    static KeyMapping menu, zoom;
    private boolean wasOnGround;
    private final List<double[]> circles = new ArrayList<>();
    private final ArrayDeque<Vec3> trail = new ArrayDeque<>();

    public Aurora() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        config = Config.load();
        menu = new KeyMapping("Aurora menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Aurora Visuals");
        zoom = new KeyMapping("Aurora zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, "Aurora Visuals");
        FMLJavaModLoadingContext.get().getModEventBus().addListener((RegisterKeyMappingsEvent e) -> {
            e.register(menu);
            e.register(zoom);
            e.register(Extra.mark);
            e.register(Extra.unmark);
        });
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener(this::onHud);
        bus.addListener(this::onOverlay);
        bus.addListener(this::onTick);
        bus.addListener(this::onAttack);
        bus.addListener(this::onWorld);
        bus.addListener(this::onOutline);
        bus.addListener(this::onFov);
        bus.addListener(this::onMouse);
        bus.addListener(this::onScreen);
        Extra.register();
    }

    static int cps(ArrayDeque<Long> q) {
        while (!q.isEmpty() && System.currentTimeMillis() - q.peekFirst() > 1000) q.pollFirst();
        return q.size();
    }

    static LivingEntity target() {
        return target != null && target.isAlive() && System.currentTimeMillis() - hitTime < 4000 ? target : null;
    }

    private void onMouse(InputEvent.MouseButton.Pre e) {
        if (Minecraft.getInstance().screen != null || e.getAction() != GLFW.GLFW_PRESS) return;
        if (e.getButton() == 0) left.add(System.currentTimeMillis());
        if (e.getButton() == 1) right.add(System.currentTimeMillis());
        cps(left);
        cps(right);
    }

    private void onScreen(ScreenEvent.Opening e) {
        if (config.on("Main menu") && e.getNewScreen() instanceof net.minecraft.client.gui.screens.TitleScreen)
            e.setNewScreen(new MainMenu());
    }

    private void onOverlay(RenderGuiOverlayEvent.Pre e) {
        if (config.on("Crosshair") && e.getOverlay() == VanillaGuiOverlay.CROSSHAIR.type()) e.setCanceled(true);
    }

    private void onHud(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen instanceof MenuScreen) return;
        var g = e.getGuiGraphics();
        Extra.overlay(g);
        Hud.draw(g, mc, false);
        if (!mc.options.getCameraType().isFirstPerson()) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2, c = Hud.accent();
        if (config.on("Crosshair")) {
            int len = (int) config.get("Crosshair", "Length"), gap = (int) config.get("Crosshair", "Gap");
            g.fill(x - gap - len, y, x - gap, y + 1, c);
            g.fill(x + gap + 1, y, x + gap + 1 + len, y + 1, c);
            g.fill(x, y - gap - len, x + 1, y - gap, c);
            g.fill(x, y + gap + 1, x + 1, y + gap + 1 + len, c);
        }
        if (config.on("Hit marker") && System.currentTimeMillis() - hitTime < 250) {
            for (int i = 4; i < 9; i++) {
                for (int sx = -1; sx <= 1; sx += 2)
                    for (int sy = -1; sy <= 1; sy += 2)
                        g.fill(x + sx * i, y + sy * i, x + sx * i + 1, y + sy * i + 1, 0xFFFFFFFF);
            }
        }
    }

    private void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        while (menu.consumeClick()) mc.setScreen(new MenuScreen());
        if (mc.player == null || mc.level == null) {
            circles.clear();
            trail.clear();
            target = null;
            return;
        }
        if (mc.isPaused()) return;
        var p = mc.player;
        if (config.on("Auto Respawn") && mc.screen instanceof DeathScreen) {
            p.respawn();
            mc.setScreen(null);
        }
        if (config.on("Sprint")) mc.options.keySprint.setDown(mc.options.keyUp.isDown());
        var vision = p.getEffect(MobEffects.NIGHT_VISION);
        if (config.on("Fullbright")) {
            if (vision == null) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
        } else if (vision != null && vision.isInfiniteDuration()) p.removeEffect(MobEffects.NIGHT_VISION);
        if (config.on("Night sky")) mc.level.setDayTime((long) config.get("Night sky", "Time"));
        if (config.on("Snow")) {
            for (int i = 0; i < (int) config.get("Snow", "Amount"); i++)
                mc.level.addParticle(ParticleTypes.SNOWFLAKE, p.getX() + Math.random() * 16 - 8,
                        p.getY() + 3 + Math.random() * 3, p.getZ() + Math.random() * 16 - 8, 0, -0.05, 0);
        }
        boolean ground = p.onGround();
        if (config.on("Jump circles") && wasOnGround && !ground && p.getDeltaMovement().y > 0)
            circles.add(new double[]{p.xo, p.yo + 0.03, p.zo, System.currentTimeMillis()});
        wasOnGround = ground;
        circles.removeIf(c -> System.currentTimeMillis() - c[3] > config.get("Jump circles", "Time ms"));
        if (config.on("Trail") && Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) > 0.05) trail.add(p.position());
        else trail.pollFirst();
        while (trail.size() > (int) config.get("Trail", "Length")) trail.pollFirst();
    }

    private void onAttack(AttackEntityEvent e) {
        var level = e.getEntity().level();
        if (!level.isClientSide || !(e.getTarget() instanceof LivingEntity t)) return;
        target = t;
        hitTime = System.currentTimeMillis();
        if (config.on("Hit sound")) Minecraft.getInstance().player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, config.get("Hit sound", "Volume"), 1.6f);
        if (!config.on("Hit particles")) return;
        for (int i = 0; i < (int) config.get("Hit particles", "Count"); i++) {
            level.addParticle(ParticleTypes.END_ROD, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(),
                    (Math.random() - .5) * .3, Math.random() * .2, (Math.random() - .5) * .3);
        }
    }

    private static void vertex(BufferBuilder b, Matrix4f m, double x, double y, double z, int rgb, float a) {
        b.vertex(m, (float) x, (float) y, (float) z)
                .color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, a).endVertex();
    }

    static void ring(BufferBuilder b, Matrix4f m, Vec3 c, double r0, double r1, double y1, float a0, float a1) {
        int rgb = Hud.accent();
        for (int i = 0; i < 72; i++) {
            double s = Math.PI * 2 * i / 72, t = Math.PI * 2 * (i + 1) / 72;
            vertex(b, m, c.x + Math.cos(s) * r0, c.y, c.z + Math.sin(s) * r0, rgb, a0);
            vertex(b, m, c.x + Math.cos(s) * r1, c.y + y1, c.z + Math.sin(s) * r1, rgb, a1);
            vertex(b, m, c.x + Math.cos(t) * r1, c.y + y1, c.z + Math.sin(t) * r1, rgb, a1);
            vertex(b, m, c.x + Math.cos(t) * r0, c.y, c.z + Math.sin(t) * r0, rgb, a0);
        }
    }

    private void onWorld(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var ps = e.getPoseStack();
        Vec3 cam = e.getCamera().getPosition();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (double[] c : circles) {
            float k = Math.min(1f, (System.currentTimeMillis() - (long) c[3]) / config.get("Jump circles", "Time ms"));
            double r = 0.2 + (config.get("Jump circles", "Size") - 0.2) * (1 - (1 - k) * (1 - k));
            float a = 1 - k;
            Vec3 pos = new Vec3(c[0], c[1], c[2]);
            ring(b, m, pos, 0, r, 0, a * 0.15f, a * 0.7f);
            ring(b, m, pos, r, r + 0.12, 0, a, a);
            ring(b, m, pos, r + 0.12, r + 0.35, 0, a * 0.5f, 0);
        }

        LivingEntity t = target();
        if (config.on("Target circle") && t != null) {
            double h = (Math.sin(System.currentTimeMillis() / 300.0) + 1) / 2 * t.getBbHeight();
            Vec3 pos = t.getPosition(e.getPartialTick()).add(0, h, 0);
            ring(b, m, pos, t.getBbWidth() * 0.9, t.getBbWidth() * 0.9, 0.12, 0.9f, 0f);
        }

        if (config.on("China hat") && !mc.options.getCameraType().isFirstPerson()) {
            Vec3 pos = mc.player.getPosition(e.getPartialTick()).add(0, mc.player.getBbHeight() + 0.3, 0);
            ring(b, m, pos, 0, config.get("China hat", "Size"), -0.3, 0.9f, 0.45f);
        }

        if (config.on("Nimbus") && !mc.options.getCameraType().isFirstPerson()) {
            Vec3 pos = mc.player.getPosition(e.getPartialTick()).add(0, mc.player.getBbHeight() + 0.45, 0);
            ring(b, m, pos, config.get("Nimbus", "Size") * 0.7, config.get("Nimbus", "Size"), 0, 1f, 1f);
        }

        Extra.world(b, m, e.getPartialTick());

        Vec3 prev = null;
        int i = 0, rgb = Hud.accent();
        for (Vec3 v : trail) {
            if (prev != null) {
                float a = (float) i / trail.size() * 0.7f;
                vertex(b, m, prev.x, prev.y + 0.05, prev.z, rgb, a);
                vertex(b, m, prev.x, prev.y + 0.4, prev.z, rgb, a);
                vertex(b, m, v.x, v.y + 0.4, v.z, rgb, a);
                vertex(b, m, v.x, v.y + 0.05, v.z, rgb, a);
            }
            prev = v;
            i++;
        }

        Tesselator.getInstance().end();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        ps.popPose();
    }

    private void onOutline(RenderHighlightEvent.Block e) {
        var level = Minecraft.getInstance().level;
        if (!config.on("Block outline") || level == null) return;
        var pos = e.getTarget().getBlockPos();
        var shape = level.getBlockState(pos).getShape(level, pos);
        if (shape.isEmpty()) return;
        e.setCanceled(true);
        Vec3 cam = e.getCamera().getPosition();
        int c = Hud.accent();
        LevelRenderer.renderLineBox(e.getPoseStack(), e.getMultiBufferSource().getBuffer(RenderType.lines()),
                shape.bounds().move(pos).move(-cam.x, -cam.y, -cam.z).inflate(0.002),
                (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1f);
    }

    private void onFov(ViewportEvent.ComputeFov e) {
        if (config.on("Zoom (C)") && zoom.isDown()) e.setFOV(e.getFOV() / config.get("Zoom (C)", "Power"));
    }
}
