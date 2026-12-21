package dev.sonicexe;

import dev.sonicexe.entity.SonicExeEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.*;

/** Мини-игры: Кольца, Зелёное кольцо (побег), Тишина. */
public final class MiniGames {
    private MiniGames() {}

    public enum Type { RING, ESCAPE, SILENCE }

    public static final class Game {
        public Type type;
        public int until, need, nextVisit;
        public BlockPos target;
        public final List<UUID> ents = new ArrayList<>();
    }

    private static final int MIN = 20 * 200, MAX = 20 * 360;
    private static final Map<UUID, Game> GAMES = new HashMap<>();
    private static final Map<UUID, Integer> NEXT = new HashMap<>();
    private static final Random RND = new Random();
    private static final String[] ARROWS = {"\u2B06", "\u2197", "\u27A1", "\u2198", "\u2B07", "\u2199", "\u2B05", "\u2196"};

    public static Game of(PlayerEntity p) { return GAMES.get(p.getUuid()); }
    public static boolean isSilence(PlayerEntity p) { Game g = of(p); return g != null && g.type == Type.SILENCE; }
    public static void forget(UUID id) { GAMES.remove(id); NEXT.remove(id); }

    private static String fmt(int sec) { return (sec / 60) + ":" + String.format("%02d", sec % 60); }
    private static void bar(ServerPlayerEntity p, String s) { p.sendMessage(Text.literal(s), true); }
    private static void schedule(UUID id, int now) { NEXT.put(id, now + MIN + RND.nextInt(MAX - MIN)); }

    // ---------- запуск ----------
    public static void maybeStart(ServerPlayerEntity p, int now) {
        UUID id = p.getUuid();
        Integer nx = NEXT.get(id);
        if (nx == null) { NEXT.put(id, now + MIN); return; }
        if (now >= nx && !GAMES.containsKey(id)) {
            List<Type> types = new ArrayList<>(List.of(Type.values()));
            Collections.shuffle(types);
            for (Type t : types) if (start(p, t)) return;
            NEXT.put(id, now + 600);
        }
    }

    public static boolean start(ServerPlayerEntity p, Type type) {
        if (GAMES.containsKey(p.getUuid())) return false;
        if (!(p.getWorld() instanceof ServerWorld w)) return false;
        int now = w.getServer().getTicks();
        Game g = new Game();
        g.type = type;
        switch (type) {
            case RING -> {
                for (int i = 0; i < 6; i++) {
                    BlockPos sp = SonicExeEntity.findSpot(w, p.getBlockPos(), 10 + i * 3, 22 + i * 4, w.random);
                    if (sp == null) continue;
                    ItemEntity ie = new ItemEntity(w, sp.getX() + 0.5, sp.getY() + 0.3, sp.getZ() + 0.5, Loot.ringMg());
                    ie.setGlowing(true);
                    ie.setNeverDespawn();
                    w.spawnEntity(ie);
                    g.ents.add(ie.getUuid());
                }
                if (g.ents.size() < 4) { cleanup(w, g); return false; }
                g.need = g.ents.size();
                g.until = now + 20 * 150;
                Lines.speak(p, Lines.pick(Lines.MG_RING));
                p.sendMessage(Text.literal("\u00a76[Мини-игра] Собери " + g.need + " колец за 2:30. Они светятся."), false);
            }
            case ESCAPE -> {
                BlockPos sp = SonicExeEntity.findSpot(w, p.getBlockPos(), 40, 55, w.random);
                if (sp == null) return false;
                g.target = sp;
                g.until = now + 20 * 180;
                Lines.speak(p, Lines.pick(Lines.MG_ESC));
                p.sendMessage(Text.literal("\u00a7a[Мини-игра] ЗЕЛЁНОЕ КОЛЬЦО! Добеги за 3:00, следуй за стрелкой. Sonic.exe агрессивнее."), false);
            }
            case SILENCE -> {
                g.until = now + 20 * 45;
                g.nextVisit = now + 100;
                Lines.speak(p, Lines.pick(Lines.MG_SIL));
                p.sendMessage(Text.literal("\u00a77[Мини-игра] ТИШИНА 45 сек: не бегай, не ломай и не ставь блоки. Лучше красться."), false);
            }
        }
        GAMES.put(p.getUuid(), g);
        w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_STARE, SoundCategory.HOSTILE, 1f, 0.5f);
        return true;
    }

    // ---------- такт (раз в 10 тиков) ----------
    public static void tick(MinecraftServer server) {
        int now = server.getTicks();
        for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
            Game g = GAMES.get(p.getUuid());
            if (g == null) continue;
            try { step(p, g, now); } catch (Exception ignored) {}
        }
    }

    private static void step(ServerPlayerEntity p, Game g, int now) {
        ServerWorld w = (ServerWorld) p.getWorld();
        int left = Math.max(0, (g.until - now + 19) / 20);
        boolean showBar = (now / 10) % 2 == 0;

        switch (g.type) {
            case RING -> {
                for (UUID id : g.ents) {
                    Entity e = w.getEntity(id);
                    if (e != null) w.spawnParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 0.8, e.getZ(), 2, 0.1, 0.3, 0.1, 0.01);
                }
                int c = Loot.count(p, "ring_mg");
                if (c >= g.need) { Loot.take(p, "ring_mg", g.need); win(p, g, 2); return; }
                if (now >= g.until) { Loot.take(p, "ring_mg", 99); fail(p, g, "время вышло"); return; }
                if (showBar) bar(p, "\u00a76Кольца: " + c + "/" + g.need + "   \u00a77" + fmt(left));
            }
            case ESCAPE -> {
                BlockPos t = g.target;
                for (int i = 0; i < 14; i++) w.spawnParticles(ParticleTypes.HAPPY_VILLAGER, t.getX() + 0.5, t.getY() + i * 1.5, t.getZ() + 0.5, 1, 0.1, 0.1, 0.1, 0);
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4;
                    w.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, t.getX() + 0.5 + Math.cos(a) * 1.6, t.getY() + 1, t.getZ() + 0.5 + Math.sin(a) * 1.6, 1, 0, 0, 0, 0);
                }
                double hd = Math.hypot(p.getX() - (t.getX() + 0.5), p.getZ() - (t.getZ() + 0.5));
                if (hd < 2.5 && Math.abs(p.getY() - t.getY()) < 3) {
                    SonicExeEntity e = SonicExeEntity.nearestTo(w, p.getPos());
                    if (e != null) e.forceStagger(p, false, SonicExeEntity.STAGGER_TICKS * 2);
                    win(p, g, Math.min(3, PlayerProfile.get(p).defeats + 2));
                    return;
                }
                if (now >= g.until) { fail(p, g, "кольцо исчезло"); return; }
                if (showBar) bar(p, "\u00a7a" + arrow(p, t) + " Зелёное кольцо: " + Math.round(hd) + " м   \u00a77" + fmt(left));
            }
            case SILENCE -> {
                if (p.isSprinting()) { fail(p, g, "ты бежал"); return; }
                if (now >= g.until) { win(p, g, 2); return; }
                if (now % 40 == 0) w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, 1f, 1f);
                if (now >= g.nextVisit) {
                    g.nextVisit = now + 200;
                    SonicExeEntity e = SonicExeEntity.nearestTo(w, p.getPos());
                    if (e != null) { e.visit(p); Lines.speak(p, "..."); }
                }
                if (showBar) bar(p, "\u00a77Тишина... " + fmt(left));
            }
        }
    }

    private static String arrow(ServerPlayerEntity p, BlockPos t) {
        Vec3d v = p.getRotationVec(1f);
        double vl = Math.hypot(v.x, v.z);
        if (vl < 1e-4) return ARROWS[0];
        double vx = v.x / vl, vz = v.z / vl;
        double tx = t.getX() + 0.5 - p.getX(), tz = t.getZ() + 0.5 - p.getZ();
        double tl = Math.hypot(tx, tz);
        if (tl < 1e-4) return ARROWS[0];
        tx /= tl; tz /= tl;
        double ang = Math.toDegrees(Math.atan2(vx * tz - vz * tx, vx * tx + vz * tz));
        int idx = (int) ((Math.round(ang / 45.0) + 8) % 8);
        return ARROWS[idx];
    }

    // ---------- шум (копаешь/строишь) ----------
    public static void noise(ServerPlayerEntity p, Vec3d loc) {
        Game g = GAMES.get(p.getUuid());
        if (g != null && g.type == Type.SILENCE) { fail(p, g, "шум"); return; }
        if (!(p.getWorld() instanceof ServerWorld w)) return;
        for (SonicExeEntity e : w.getEntitiesByType(dev.sonicexe.ModEntities.SONIC_EXE, new Box(loc, loc).expand(90), x -> true)) {
            e.hearNoise(loc, p);
        }
    }

    // ---------- итоги ----------
    private static void cleanup(ServerWorld w, Game g) {
        for (UUID id : g.ents) { Entity e = w.getEntity(id); if (e != null) e.discard(); }
    }

    private static void fail(ServerPlayerEntity p, Game g, String why) {
        ServerWorld w = (ServerWorld) p.getWorld();
        cleanup(w, g);
        GAMES.remove(p.getUuid());
        Lines.speak(p, Lines.pick(Lines.MG_FAIL) + " \u00a77(" + why + ")");
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 200, 0));
        SonicExeEntity e = SonicExeEntity.nearestTo(w, p.getPos());
        if (e != null) e.startRage(p, 300);
        schedule(p.getUuid(), w.getServer().getTicks());
    }

    private static void win(ServerPlayerEntity p, Game g, int tier) {
        ServerWorld w = (ServerWorld) p.getWorld();
        cleanup(w, g);
        GAMES.remove(p.getUuid());
        Lines.speak(p, Lines.pick(Lines.MG_WIN));
        Loot.give(p, tier, p.getPos());
        p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal("\u00a7a\u00a7lПОБЕДА")));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal("\u00a77Мини-игра пройдена")));
        schedule(p.getUuid(), w.getServer().getTicks());
    }

    public static void cancel(ServerPlayerEntity p) {
        Game g = GAMES.remove(p.getUuid());
        if (g != null && p.getWorld() instanceof ServerWorld w) cleanup(w, g);
    }

    public static void clearAll(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) cancel(p);
        GAMES.clear();
    }
}
