package dev.sonicexe;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.sonicexe.entity.SonicExeEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Режиссёр: спавн/респавн Sonic.exe, мини-игры, шум, победа, команды. */
public final class SonicDirector {
    private static final int FIRST_SPAWN_DELAY = 20 * 60;
    private static final int RESPAWN_DELAY     = 20 * 90;
    private static final Map<UUID, Integer> TIMERS = new HashMap<>();

    private SonicDirector() {}

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(SonicDirector::tickWorld);
        ServerTickEvents.END_SERVER_TICK.register(SonicDirector::tickServer);

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUuid();
            TIMERS.remove(id);
            MiniGames.cancel(handler.player);
            MiniGames.forget(id);
            PlayerProfile.forget(id);
        });

        // Шум: Sonic слышит, как ты копаешь и строишь
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (player instanceof ServerPlayerEntity sp) MiniGames.noise(sp, Vec3d.ofCenter(pos));
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.isClient && player instanceof ServerPlayerEntity sp && sp.getStackInHand(hand).getItem() instanceof BlockItem) {
                MiniGames.noise(sp, Vec3d.ofCenter(hit.getBlockPos().offset(hit.getSide())));
            }
            return ActionResult.PASS;
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof EnderDragonEntity && entity.getWorld() instanceof ServerWorld w) {
                win(w.getServer());
            }
            if (entity instanceof ServerPlayerEntity sp && sp.getWorld() instanceof ServerWorld pw) {
                MiniGames.cancel(sp);
                if (!SonicState.get(pw.getServer()).won && SonicExeEntity.nearestTo(pw, sp.getPos()) != null) {
                    Lines.speak(sp, "Это было слишком просто...");
                }
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
                dispatcher.register(CommandManager.literal("sonicexe")
                        .requires(src -> src.hasPermissionLevel(2))
                        .then(CommandManager.literal("spawn").executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            boolean ok = spawnNear((ServerWorld) p.getWorld(), p);
                            ctx.getSource().sendFeedback(() -> Text.literal(ok ? "Sonic.exe появился." : "Нет места для спавна."), false);
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(CommandManager.literal("remove").executes(ctx -> {
                            int n = removeAll(ctx.getSource().getServer());
                            ctx.getSource().sendFeedback(() -> Text.literal("Удалено: " + n), false);
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(CommandManager.literal("reset").executes(ctx -> {
                            SonicState st = SonicState.get(ctx.getSource().getServer());
                            st.won = false;
                            st.markDirty();
                            TIMERS.clear();
                            ctx.getSource().sendFeedback(() -> Text.literal("Победа сброшена, охота продолжится."), true);
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(CommandManager.literal("minigame")
                                .then(CommandManager.literal("ring").executes(ctx -> mg(ctx, MiniGames.Type.RING)))
                                .then(CommandManager.literal("escape").executes(ctx -> mg(ctx, MiniGames.Type.ESCAPE)))
                                .then(CommandManager.literal("silence").executes(ctx -> mg(ctx, MiniGames.Type.SILENCE))))
                        .then(CommandManager.literal("loot")
                                .then(CommandManager.argument("tier", IntegerArgumentType.integer(1, 3)).executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    Loot.give(p, IntegerArgumentType.getInteger(ctx, "tier"), p.getPos());
                                    return Command.SINGLE_SUCCESS;
                                })))));
    }

    private static int mg(CommandContext<ServerCommandSource> ctx, MiniGames.Type t) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
        boolean ok = MiniGames.start(p, t);
        ctx.getSource().sendFeedback(() -> Text.literal(ok ? "Мини-игра запущена." : "Не вышло (уже идёт игра или нет места)."), false);
        return Command.SINGLE_SUCCESS;
    }

    private static void tickServer(MinecraftServer server) {
        int t = server.getTicks();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) PlayerProfile.get(p).track(p);
        if (t % 20 == 0) {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                if (!p.isCreative() && !p.isSpectator()) PlayerProfile.get(p).update(p);
            }
            Artifacts.passives(server);
        }
        if (t % 10 == 0) MiniGames.tick(server);
    }

    private static void tickWorld(ServerWorld w) {
        if (w.getTime() % 20 != 0) return;
        if (w.getDifficulty() == Difficulty.PEACEFUL) return;
        if (SonicState.get(w.getServer()).won) return;
        int now = w.getServer().getTicks();

        for (ServerPlayerEntity p : w.getPlayers()) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;

            boolean exists = !w.getEntitiesByType(ModEntities.SONIC_EXE, p.getBoundingBox().expand(200), e -> true).isEmpty();
            if (exists) {
                TIMERS.put(p.getUuid(), RESPAWN_DELAY);
                MiniGames.maybeStart(p, now);       // мини-игры идут, только пока Sonic рядом
                continue;
            }
            int t = TIMERS.getOrDefault(p.getUuid(), FIRST_SPAWN_DELAY) - 20;
            if (t <= 0) {
                spawnNear(w, p);
                t = RESPAWN_DELAY;
            }
            TIMERS.put(p.getUuid(), t);
        }
    }

    public static boolean spawnNear(ServerWorld w, ServerPlayerEntity p) {
        BlockPos spot = SonicExeEntity.findSpotHidden(w, p.getBlockPos(), p, 26, 36, w.random);
        if (spot == null) return false;
        SonicExeEntity e = ModEntities.SONIC_EXE.create(w);
        if (e == null) return false;
        e.refreshPositionAndAngles(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, w.random.nextFloat() * 360f, 0f);
        w.spawnEntity(e);
        w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_STARE, SoundCategory.HOSTILE, 1.0f, 0.5f);
        p.sendMessage(Text.literal("\u00a74\u00a7lI'VE FOUND YOU..."), true);
        Lines.speak(p, "Я нашёл тебя...");
        return true;
    }

    private static int removeAll(MinecraftServer server) {
        int n = 0;
        for (ServerWorld w : server.getWorlds()) {
            for (Entity e : w.getEntitiesByType(ModEntities.SONIC_EXE, x -> true)) {
                e.discard();
                n++;
            }
        }
        return n;
    }

    private static void win(MinecraftServer server) {
        SonicState st = SonicState.get(server);
        st.won = true;
        st.markDirty();
        removeAll(server);
        MiniGames.clearAll(server);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            Lines.speak(p, "Нет... это невозможно... Я ещё вернусь...");
            p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal("\u00a7a\u00a7lТЫ ВЫЖИЛ")));
            p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal("\u00a77Дракон Края повержен. Sonic.exe исчез...")));
        }
    }
}
