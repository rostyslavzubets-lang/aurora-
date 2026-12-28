package aurora;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.lwjgl.glfw.GLFW;

@Mod("aurora_visuals")
public class Aurora {
    static Config config;
    private static KeyMapping menu;
    private boolean wasOnGround;

    public Aurora() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        config = Config.load();
        menu = new KeyMapping("Aurora menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Aurora Visuals");
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener((RegisterKeyMappingsEvent e) -> e.register(menu));
        MinecraftForge.EVENT_BUS.addListener(this::onHud);
        MinecraftForge.EVENT_BUS.addListener(this::onTick);
        MinecraftForge.EVENT_BUS.addListener(this::onAttack);
    }

    private void onHud(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !mc.options.hideGui && !(mc.screen instanceof MenuScreen))
            Hud.draw(e.getGuiGraphics(), mc);
    }

    private void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        while (menu.consumeClick()) mc.setScreen(new MenuScreen());
        if (mc.player == null || mc.level == null || mc.isPaused()) return;
        var p = mc.player;
        boolean ground = p.onGround();
        if (config.on("Jump circles") && wasOnGround && !ground && p.getDeltaMovement().y > 0) {
            for (int i = 0; i < 32; i++) {
                double a = Math.PI * 2 * i / 32;
                mc.level.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.05, p.getZ(),
                        Math.cos(a) * 0.12, 0, Math.sin(a) * 0.12);
            }
        }
        wasOnGround = ground;
        double dx = p.getX() - p.xo, dz = p.getZ() - p.zo;
        if (config.on("Trail") && dx * dx + dz * dz > 0.01)
            mc.level.addParticle(ParticleTypes.WAX_OFF, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
    }

    private void onAttack(AttackEntityEvent e) {
        var level = e.getEntity().level();
        var t = e.getTarget();
        if (!level.isClientSide || !config.on("Hit particles")) return;
        for (int i = 0; i < 14; i++) {
            level.addParticle(ParticleTypes.END_ROD, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(),
                    (Math.random() - .5) * .3, Math.random() * .2, (Math.random() - .5) * .3);
        }
    }
}
