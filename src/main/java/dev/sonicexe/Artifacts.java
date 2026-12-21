package dev.sonicexe;

import dev.sonicexe.entity.SonicExeEntity;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;

/** Особые свойства предметов-наград. */
public final class Artifacts {
    private Artifacts() {}

    public static void init() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack st = player.getStackInHand(hand);
            String tag = Loot.tagOf(st);
            if (tag.isEmpty()) return TypedActionResult.pass(st);
            if (world.isClient) return TypedActionResult.success(st);
            if (!(world instanceof ServerWorld sw)) return TypedActionResult.pass(st);

            switch (tag) {
                case "ring" -> {
                    st.decrement(1);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 400, 2));
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 2));
                    sw.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1f, 1.4f);
                    player.sendMessage(Text.literal("\u00a76+ Кольцо"), true);
                    return TypedActionResult.success(st);
                }
                case "blade" -> {
                    if (player.getItemCooldownManager().isCoolingDown(st.getItem())) return TypedActionResult.fail(st);
                    player.getItemCooldownManager().set(st.getItem(), 100);
                    Vec3d v = player.getRotationVector();
                    Vec3d f = new Vec3d(v.x, 0, v.z).normalize();
                    player.addVelocity(f.x * 1.6, 0.3, f.z * 1.6);
                    player.velocityModified = true;
                    sw.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_FLAP, SoundCategory.PLAYERS, 1f, 1.8f);
                    return TypedActionResult.success(st);
                }
                default -> {
                    if (tag.startsWith("emerald:")) { useEmerald(player, sw, st); return TypedActionResult.success(st); }
                }
            }
            return TypedActionResult.pass(st);
        });
    }

    private static void useEmerald(PlayerEntity p, ServerWorld sw, ItemStack st) {
        boolean all = true;
        for (int i = 0; i < 7; i++) if (Loot.count(p, "emerald:" + i) < 1) all = false;
        if (all) {
            for (int i = 0; i < 7; i++) Loot.take(p, "emerald:" + i, 1);
            int t = 20 * 60;
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, t, 4));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, t, 3));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, t, 2));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, t, 2));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, t, 3));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, t, 0));
            sw.getServer().getPlayerManager().broadcast(Text.literal("\u00a7e\u00a7l" + p.getName().getString() + " стал СУПЕР-СОНИКОМ!"), false);
            sw.playSound(null, p.getBlockPos(), SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1.5f, 1f);
            SonicExeEntity e = SonicExeEntity.nearestTo(sw, p.getPos());
            if (e != null) Lines.speak(p, "Нет... только не это...");
        } else {
            st.decrement(1);
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 600, 2));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 600, 1));
            sw.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1f, 0.8f);
            p.sendMessage(Text.literal("\u00a7aСила Хаоса: 30 сек"), true);
        }
    }

    /** Пассивные эффекты надетых артефактов (раз в секунду). */
    public static void passives(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (Loot.tagOf(p.getEquippedStack(EquipmentSlot.FEET)).equals("sneakers"))
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 100, 1, false, false, true));
            if (Loot.tagOf(p.getEquippedStack(EquipmentSlot.HEAD)).equals("goggles"))
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 260, 0, false, false, true));
        }
    }
}
