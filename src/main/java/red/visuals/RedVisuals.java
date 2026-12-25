package red.visuals;

import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class RedVisuals implements ClientModInitializer {
    static final int RED = 0xFFFF2030;
    static final DustParticleOptions DUST = new DustParticleOptions(0xFF2030, 0.7f);
    static final Map<String, Boolean> ON = new LinkedHashMap<>();

    private boolean wasOnGround = true, gaveVision = false;
    private Vec3 ringCenter;
    private int ringAge = 100, ticks = 0;

    @Override
    public void onInitializeClient() {
        for (String s : new String[]{"rings", "trail", "hits", "target", "hat", "hud", "crosshair", "fullbright", "shadow"}) ON.put(s, true);
        ON.put("clickL", false);
        ON.put("clickR", false);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            var root = ClientCommandManager.literal("vis");
            for (String name : ON.keySet()) {
                root.then(ClientCommandManager.literal(name).executes(ctx -> {
                    ON.put(name, !ON.get(name));
                    ctx.getSource().sendFeedback(Component.literal(name + ": " + (ON.get(name) ? "вкл" : "выкл")));
                    return 1;
                }));
            }
            dispatcher.register(root);
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientTickEvents.END_CLIENT_TICK.register(Extras::tick);

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof net.minecraft.world.entity.LivingEntity living) Extras.hit(living);
            if (level.isClientSide() && ON.get("hits")) {
                for (int i = 0; i < 25; i++) {
                    level.addParticle(DUST,
                            entity.getX() + (Math.random() - 0.5) * 1.2,
                            entity.getY() + Math.random() * entity.getBbHeight(),
                            entity.getZ() + (Math.random() - 0.5) * 1.2, 0, 0, 0);
                }
            }
            return InteractionResult.PASS;
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("redvisuals", "hud"), (g, delta) -> hud(g));

        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g, delta) -> {
            if (!ON.get("crosshair")) { vanilla.render(g, delta); return; }
            if (!Minecraft.getInstance().options.getCameraType().isFirstPerson()) return;
            int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
            g.fill(x - 6, y, x - 2, y + 1, RED);
            g.fill(x + 3, y, x + 7, y + 1, RED);
            g.fill(x, y - 6, x + 1, y - 2, RED);
            g.fill(x, y + 3, x + 1, y + 7, RED);
        });
    }

    private void tick(Minecraft mc) {
        var p = mc.player;
        var level = mc.level;
        if (p == null || level == null || mc.isPaused()) return;
        ticks++;

        boolean ground = p.onGround();
        if (ON.get("rings") && wasOnGround && !ground && p.getDeltaMovement().y > 0) {
            ringCenter = p.position();
            ringAge = 0;
        }
        wasOnGround = ground;
        if (ringAge < 8) {
            circle(mc, ringCenter.x, ringCenter.y + 0.05, ringCenter.z, 0.3 + ringAge * 0.2, 32, 0);
            ringAge++;
        }

        if (ON.get("trail") && p.getDeltaMovement().horizontalDistanceSqr() > 0.005) {
            level.addParticle(DUST, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
        }

        // Шляпа видна только от третьего лица, чтобы не мешать обзору
        if (ON.get("hat") && !mc.options.getCameraType().isFirstPerson() && ticks % 2 == 0) {
            double top = p.getY() + p.getBbHeight() + 0.1;
            for (int i = 0; i < 4; i++) {
                circle(mc, p.getX(), top + i * 0.09, p.getZ(), 0.6 - i * 0.17, 24 - i * 6, 0);
            }
        }

        // Только цель под прицелом, поэтому сквозь стены не подсвечивает
        Entity t = mc.crosshairPickEntity;
        if (ON.get("target") && t != null && !t.isInvisible()) {
            double y = t.getY() + (Math.sin(ticks * 0.2) + 1) / 2 * t.getBbHeight();
            circle(mc, t.getX(), y, t.getZ(), t.getBbWidth(), 16, ticks * 0.15);
        }

        if (ON.get("fullbright")) {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, false));
            gaveVision = true;
        } else if (gaveVision) {
            p.removeEffect(MobEffects.NIGHT_VISION);
            gaveVision = false;
        }
    }

    private void circle(Minecraft mc, double x, double y, double z, double r, int points, double turn) {
        for (int i = 0; i < points; i++) {
            double a = turn + Math.PI * 2 * i / points;
            // createParticle позволяет задать короткое время жизни
            var particle = mc.particleEngine.createParticle(DUST, x + Math.cos(a) * r, y, z + Math.sin(a) * r, 0, 0, 0);
            if (particle != null) particle.setLifetime(3);
        }
    }

    private void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (!ON.get("hud") || p == null || mc.options.hideGui) return;

        var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
        int ping = info == null ? 0 : info.getLatency();
        g.drawString(mc.font, "Red Visuals | FPS " + mc.getFps() + " | " + ping + " ms", 5, 5, RED);

        int y = 18;
        for (var e : p.getActiveEffects()) {
            if (ON.get("fullbright") && e.getEffect().equals(MobEffects.NIGHT_VISION)) continue;
            String time = e.isInfiniteDuration() ? "∞" : (e.getDuration() / 20) + " с";
            String text = e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1) + " · " + time;
            g.drawString(mc.font, text, 5, y, 0xFFFFFFFF);
            y += 10;
        }

        y = g.guiHeight() / 2 - 40;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = p.getItemBySlot(slot);
            if (!s.isEmpty()) {
                g.renderItem(s, 5, y);
                if (s.isDamageableItem()) g.drawString(mc.font, String.valueOf(s.getMaxDamage() - s.getDamageValue()), 25, y + 4, 0xFFFFFFFF);
            }
            y += 18;
        }

        var o = mc.options;
        int bx = 5, by = g.guiHeight() - 70;
        key(g, "W", bx + 20, by, 18, o.keyUp.isDown());
        key(g, "A", bx, by + 20, 18, o.keyLeft.isDown());
        key(g, "S", bx + 20, by + 20, 18, o.keyDown.isDown());
        key(g, "D", bx + 40, by + 20, 18, o.keyRight.isDown());
        key(g, "LMB", bx, by + 40, 28, o.keyAttack.isDown());
        key(g, "RMB", bx + 30, by + 40, 28, o.keyUse.isDown());
    }

    private void key(GuiGraphics g, String label, int x, int y, int w, boolean down) {
        g.fill(x, y, x + w, y + 18, down ? RED : 0x80000000);
        g.drawCenteredString(Minecraft.getInstance().font, label, x + w / 2, y + 5, 0xFFFFFFFF);
    }
}
