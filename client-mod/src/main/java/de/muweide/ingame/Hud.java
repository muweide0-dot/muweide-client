package de.muweide.ingame;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Optional;

/** Alle Anzeige-Module. Reine Anzeige: nichts hier greift in Treffer, Zielen oder Bewegung ein. */
public final class Hud {
    private static final ArrayDeque<Long> leftClicks = new ArrayDeque<>(), rightClicks = new ArrayDeque<>();
    private static boolean leftDown, rightDown;
    private static int combo, lastHurtTime;
    private static long lastHitMs;
    private static double lastReach;

    private Hud() {}

    // ---- Ereignisse ----

    /** Wird bei jedem Angriff des Spielers aufgerufen (Fabric AttackEntityCallback, nur Client). */
    public static void onAttack(ClientPlayerEntity player, Entity target) {
        Config c = Config.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        Vec3d eye = player.getEyePos();
        Vec3d end = eye.add(player.getRotationVec(1f).multiply(8));
        Optional<Vec3d> hit = target.getBoundingBox().raycast(eye, end);
        lastReach = hit.map(eye::distanceTo).orElse(eye.distanceTo(target.getPos()));

        if (target instanceof LivingEntity) {
            long now = System.currentTimeMillis();
            if (now - lastHitMs > c.integer("combo", "resetSeconds", 3) * 1000L) combo = 0;
            combo++;
            lastHitMs = now;
            if (c.enabled("hitsound")) playHitSound(mc, c);
            if (c.enabled("hitparticles")) spawnParticles(mc, c, target);
        }
    }

    private static void playHitSound(MinecraftClient mc, Config c) {
        SoundEvent sound = switch (c.string("hitsound", "sound", "ding")) {
            case "click" -> SoundEvents.UI_BUTTON_CLICK.value();
            case "bell" -> SoundEvents.BLOCK_NOTE_BLOCK_BELL.value();
            default -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
        };
        mc.getSoundManager().play(PositionedSoundInstance.master(sound, 1.0f, c.integer("hitsound", "volume", 60) / 100f));
    }

    private static void spawnParticles(MinecraftClient mc, Config c, Entity target) {
        if (mc.world == null) return;
        ParticleEffect p = switch (c.string("hitparticles", "type", "crit")) {
            case "heart" -> ParticleTypes.HEART;
            case "flame" -> ParticleTypes.FLAME;
            default -> ParticleTypes.CRIT;
        };
        int n = c.integer("hitparticles", "amount", 8);
        for (int i = 0; i < n; i++) {
            mc.world.addParticle(p, target.getX() + (Math.random() - 0.5) * target.getWidth(), target.getBodyY(0.3 + Math.random() * 0.6),
                    target.getZ() + (Math.random() - 0.5) * target.getWidth(), (Math.random() - 0.5) * 0.4, Math.random() * 0.3, (Math.random() - 0.5) * 0.4);
        }
    }

    // ---- Zeichnen (jeden Frame) ----

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.options.hudHidden) return;
        Config c = Config.get();
        pollMouse(mc);

        if (c.enabled("damagetint") && player.hurtTime > 0) {
            int alpha = (int) (2.55 * c.integer("damagetint", "strength", 35) * player.hurtTime / Math.max(1, player.maxHurtTime));
            ctx.fill(0, 0, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), (alpha << 24) | (c.color("damagetint", "color", 0xFFFF0000) & 0xFFFFFF));
        }
        if (player.hurtTime > lastHurtTime) combo = 0; // selbst getroffen: Combo vorbei
        lastHurtTime = player.hurtTime;

        if (c.enabled("crosshair")) crosshair(ctx, c);

        if (c.enabled("cps")) {
            String s = "CPS: " + count(leftClicks) + (c.bool("cps", "showRight", true) ? " | " + count(rightClicks) : "");
            text(ctx, mc, c, "cps", s);
        }
        if (c.enabled("reach")) text(ctx, mc, c, "reach", lastReach > 0 ? String.format("Reach: %.2f", lastReach) : "Reach: -");
        if (c.enabled("combo")) {
            if (System.currentTimeMillis() - lastHitMs > c.integer("combo", "resetSeconds", 3) * 1000L) combo = 0;
            text(ctx, mc, c, "combo", "Combo: " + combo);
        }
        if (c.enabled("fps")) text(ctx, mc, c, "fps", mc.getCurrentFps() + " FPS");
        if (c.enabled("ping")) {
            PlayerListEntry e = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
            text(ctx, mc, c, "ping", e == null ? "Ping: -" : "Ping: " + e.getLatency() + " ms");
        }
        if (c.enabled("coords")) {
            int d = c.integer("coords", "decimals", 0);
            text(ctx, mc, c, "coords", String.format("XYZ: %." + d + "f %." + d + "f %." + d + "f", player.getX(), player.getY(), player.getZ()));
        }
        if (c.enabled("direction")) text(ctx, mc, c, "direction", "Richtung: " + player.getHorizontalFacing().asString());
        if (c.enabled("clock")) text(ctx, mc, c, "clock", LocalTime.now().format(DateTimeFormatter.ofPattern(c.bool("clock", "format24h", true) ? "HH:mm:ss" : "hh:mm:ss a")));
        if (c.enabled("memory")) {
            Runtime r = Runtime.getRuntime();
            text(ctx, mc, c, "memory", String.format("RAM: %d / %d MB", (r.totalMemory() - r.freeMemory()) >> 20, r.maxMemory() >> 20));
        }
        if (c.enabled("perfmon")) {
            int fps = Math.max(1, mc.getCurrentFps());
            text(ctx, mc, c, "perfmon", String.format("Frame: %.1f ms | Entities: %d", 1000.0 / fps, mc.world == null ? 0 : mc.world.getRegularEntityCount()));
        }
        if (c.enabled("keystrokes")) keystrokes(ctx, mc, c);
        if (c.enabled("armor")) armor(ctx, mc, c, player);
        if (c.enabled("potions")) potions(ctx, mc, c, player);
    }

    private static void text(DrawContext ctx, MinecraftClient mc, Config c, String id, String s) {
        ctx.drawText(mc.textRenderer, s, c.integer(id, "x", 4), c.integer(id, "y", 4), c.color(id, "color", 0xFFFFFFFF), c.bool(id, "shadow", true));
    }

    // CPS wird pro Frame aus dem Mauszustand gelesen, damit auch schnelle Klicks nicht zwischen zwei Ticks verloren gehen
    private static void pollMouse(MinecraftClient mc) {
        long w = mc.getWindow().getHandle();
        boolean l = GLFW.glfwGetMouseButton(w, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(w, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();
        if (l && !leftDown) leftClicks.add(now);
        if (r && !rightDown) rightClicks.add(now);
        leftDown = l; rightDown = r;
    }

    private static int count(ArrayDeque<Long> q) {
        long cutoff = System.currentTimeMillis() - 1000;
        while (!q.isEmpty() && q.peekFirst() < cutoff) q.pollFirst();
        return q.size();
    }

    private static void crosshair(DrawContext ctx, Config c) {
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        int col = c.color("crosshair", "color", 0xFFB56AFF), size = c.integer("crosshair", "size", 5), gap = c.integer("crosshair", "gap", 2), t = c.integer("crosshair", "thickness", 1);
        int h = t / 2;
        ctx.fill(cx - gap - size, cy - h, cx - gap, cy - h + t, col);
        ctx.fill(cx + gap, cy - h, cx + gap + size, cy - h + t, col);
        ctx.fill(cx - h, cy - gap - size, cx - h + t, cy - gap, col);
        ctx.fill(cx - h, cy + gap, cx - h + t, cy + gap + size, col);
        if (c.bool("crosshair", "dot", false)) ctx.fill(cx - h, cy - h, cx - h + t, cy - h + t, col);
    }

    private static void keystrokes(DrawContext ctx, MinecraftClient mc, Config c) {
        int x = c.integer("keystrokes", "x", 4), y = c.integer("keystrokes", "y", 80), on = c.color("keystrokes", "color", 0xFF8B35FF);
        var o = mc.options;
        key(ctx, mc, x + 20, y, "W", o.forwardKey.isPressed(), on);
        key(ctx, mc, x, y + 20, "A", o.leftKey.isPressed(), on);
        key(ctx, mc, x + 20, y + 20, "S", o.backKey.isPressed(), on);
        key(ctx, mc, x + 40, y + 20, "D", o.rightKey.isPressed(), on);
        if (c.bool("keystrokes", "showMouse", true)) {
            key(ctx, mc, x, y + 40, "L", leftDown, on);
            key(ctx, mc, x + 30, y + 40, "R", rightDown, on);
        }
    }

    private static void key(DrawContext ctx, MinecraftClient mc, int x, int y, String label, boolean down, int onColor) {
        int w = label.equals("L") || label.equals("R") ? 28 : 18;
        ctx.fill(x, y, x + w, y + 18, down ? (onColor & 0xFFFFFF) | 0xAA000000 : 0x66000000);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, label, x + w / 2, y + 5, 0xFFFFFFFF);
    }

    private static void armor(DrawContext ctx, MinecraftClient mc, Config c, ClientPlayerEntity p) {
        int x = c.integer("armor", "x", 4), y = c.integer("armor", "y", 180);
        for (int i = 3; i >= 0; i--) { // Helm bis Schuhe
            ItemStack s = p.getInventory().getArmorStack(i);
            int row = y + (3 - i) * 18;
            if (s.isEmpty()) continue;
            ctx.drawItem(s, x, row);
            if (c.bool("armor", "showDurability", true) && s.isDamageable())
                ctx.drawText(mc.textRenderer, String.valueOf(s.getMaxDamage() - s.getDamage()), x + 20, row + 4, 0xFFFFFFFF, true);
        }
    }

    private static void potions(DrawContext ctx, MinecraftClient mc, Config c, ClientPlayerEntity p) {
        int x = c.integer("potions", "x", 4), y = c.integer("potions", "y", 240), col = c.color("potions", "color", 0xFFFFFFFF);
        for (StatusEffectInstance e : p.getStatusEffects()) {
            int sec = e.getDuration() / 20;
            String time = e.isInfinite() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
            ctx.drawText(mc.textRenderer, e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + " (" + time + ")", x, y, col, true);
            y += 11;
        }
    }
}
