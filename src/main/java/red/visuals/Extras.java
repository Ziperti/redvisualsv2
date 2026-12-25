package red.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.particles.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;
import red.visuals.mixin.MinecraftAccessor;

public class Extras {
    public static final String[] KILLS = {"выкл", "сингулярность", "шахед", "молния"};
    public static final float[] ASPECTS = {1.0f, 1.15f, 1.33f, 1.5f, 0.85f};
    public static int kill = 1, aspect = 0, delayL = 2, delayR = 4;

    private static boolean introShown;
    private static LivingEntity victim, dying;
    private static int hitAge, fxAge, ticks;
    private static double x, y, z, sx, sy, sz;
    private static boolean shadowOut;

    public static void hit(LivingEntity e) { victim = e; hitAge = 0; }

    public static float aspect() { return ASPECTS[aspect]; }

    public static void tick(Minecraft mc) {
        if (!introShown && mc.screen instanceof TitleScreen) {
            introShown = true;
            mc.setScreen(new IntroScreen(mc.screen));
        }
        var p = mc.player;
        var level = mc.level;
        if (p == null || level == null || mc.isPaused()) { victim = null; dying = null; return; }
        ticks++;

        if (mc.screen == null && InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT)) {
            mc.setScreen(new MenuScreen());
        }

        // Автокликер: только в одиночном мире, пока кнопка зажата
        boolean solo = mc.hasSingleplayerServer() && !mc.getSingleplayerServer().isPublished();
        if (solo && mc.screen == null) {
            var click = (MinecraftAccessor) mc;
            boolean onBlock = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK;
            if (RedVisuals.ON.get("clickL") && mc.options.keyAttack.isDown() && !onBlock && ticks % delayL == 0) click.redAttack();
            if (RedVisuals.ON.get("clickR") && mc.options.keyUse.isDown() && ticks % delayR == 0) click.redUse();
        }

        if (victim != null) {
            if (victim.isDeadOrDying()) {
                dying = victim; victim = null; fxAge = 0;
                x = dying.getX(); y = dying.getY() + 1; z = dying.getZ();
            } else if (++hitAge > 100) victim = null;
        }
        if (dying != null) effect(mc);

        // Чёрная тень ночью
        long time = level.getDayTime() % 24000;
        if (RedVisuals.ON.get("shadow") && time > 13000 && time < 23000) {
            if (!shadowOut) { sx = p.getX() + 8; sy = p.getY(); sz = p.getZ() + 8; shadowOut = true; }
            sx += (p.getX() - sx) * 0.03; sy += (p.getY() - sy) * 0.1; sz += (p.getZ() - sz) * 0.03;
            var black = new DustParticleOptions(0x050505, 2.0f);
            for (int i = 0; i < 12; i++) {
                level.addParticle(black, sx + (Math.random() - 0.5) * 0.6, sy + Math.random() * 2, sz + (Math.random() - 0.5) * 0.6, 0, 0, 0);
            }
        } else shadowOut = false;
    }

    private static void effect(Minecraft mc) {
        var level = mc.level;
        if (kill == 1) { // сингулярность: спираль, стягивающаяся в точку
            double r = 2.5 * (1 - fxAge / 30.0);
            for (int i = 0; i < 24; i++) {
                double a = fxAge * 0.5 + i * Math.PI / 12;
                level.addParticle(new DustParticleOptions(i % 2 == 0 ? 0x050505 : 0x7000A0, 1.2f),
                        x + Math.cos(a) * r, y + Math.sin(a * 2) * r * 0.2, z + Math.sin(a) * r, 0, 0, 0);
            }
            if (fxAge == 29) for (int i = 0; i < 60; i++) {
                level.addParticle(ParticleTypes.REVERSE_PORTAL, x, y, z, Math.random() - 0.5, Math.random() - 0.5, Math.random() - 0.5);
            }
        } else if (kill == 2) { // шахед: дрон пикирует и взрывается
            if (fxAge < 25) {
                double k = 1 - fxAge / 25.0;
                for (int i = -3; i <= 3; i++) {
                    level.addParticle(new DustParticleOptions(0x303030, 1.0f), x + 12 * k + Math.abs(i) * 0.2, y + 10 * k, z + i * 0.25, 0, 0, 0);
                }
                level.addParticle(ParticleTypes.LARGE_SMOKE, x + 12 * k + 0.8, y + 10 * k + 0.5, z, 0, 0, 0);
            } else if (fxAge == 25) {
                level.addParticle(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 0, 0, 0);
                for (int i = 0; i < 80; i++) {
                    level.addParticle(ParticleTypes.FLAME, x, y, z, (Math.random() - 0.5) * 0.6, Math.random() * 0.4, (Math.random() - 0.5) * 0.6);
                }
            }
        } else if (kill == 3 && fxAge < 6) {
            for (int i = 0; i < 50; i++) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + (Math.random() - 0.5) * 0.4, y + i * 0.2, z + (Math.random() - 0.5) * 0.4, 0, 0, 0);
            }
        }
        if (++fxAge > 30) dying = null;
    }
}
