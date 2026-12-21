package dev.sonicexe;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.StringJoiner;
import java.util.function.Supplier;

/** Награды за победу над Sonic.exe: предметы с особыми свойствами (см. Artifacts). */
public final class Loot {
    private Loot() {}
    public static final String KEY = "sonicexe";

    private static final String[][] EMERALDS = {
            {"Синий", "\u00a79"}, {"Красный", "\u00a7c"}, {"Зелёный", "\u00a7a"}, {"Жёлтый", "\u00a7e"},
            {"Белый", "\u00a7f"}, {"Голубой", "\u00a7b"}, {"Фиолетовый", "\u00a75"}};

    public static String tagOf(ItemStack s) {
        NbtCompound n = s.getNbt();
        return (n != null && n.contains(KEY, NbtElement.STRING_TYPE)) ? n.getString(KEY) : "";
    }

    static ItemStack mk(Item item, String tag, String name, int count, String... lore) {
        ItemStack s = new ItemStack(item, count);
        s.getOrCreateNbt().putString(KEY, tag);
        s.setCustomName(Text.literal(name).styled(st -> st.withItalic(false)));
        if (lore.length > 0) {
            NbtList l = new NbtList();
            for (String line : lore) l.add(NbtString.of(Text.Serializer.toJson(Text.literal(line).styled(st -> st.withItalic(false)))));
            s.getOrCreateSubNbt("display").put("Lore", l);
        }
        return s;
    }

    private static ItemStack ench(ItemStack s, Object... pairs) {
        for (int i = 0; i < pairs.length; i += 2) s.addEnchantment((Enchantment) pairs[i], (Integer) pairs[i + 1]);
        return s;
    }

    public static ItemStack ring(int n) { return mk(Items.GOLD_NUGGET, "ring", "\u00a76Золотое кольцо", n, "\u00a77ПКМ — щит и лечение"); }
    public static ItemStack ringMg() { return mk(Items.GOLD_NUGGET, "ring_mg", "\u00a7eКольцо (мини-игра)", 1, "\u00a77Собери все, пока Sonic.exe не поймал тебя"); }
    public static ItemStack emerald(int i) {
        return mk(Items.EMERALD, "emerald:" + i, EMERALDS[i][1] + "Изумруд Хаоса: " + EMERALDS[i][0], 1,
                "\u00a77ПКМ — сила Хаоса", "\u00a77Собери все 7 — станешь Супер-Соником");
    }

    private static final List<Supplier<ItemStack>> GEAR = List.of(
            () -> ench(mk(Items.NETHERITE_BOOTS, "sneakers", "\u00a79Скоростные кроссовки", 1, "\u00a77Надеты: Скорость II"),
                    Enchantments.PROTECTION, 4, Enchantments.FEATHER_FALLING, 4, Enchantments.UNBREAKING, 3, Enchantments.DEPTH_STRIDER, 3),
            () -> ench(mk(Items.NETHERITE_HELMET, "goggles", "\u00a76Очки Доктора Эггмана", 1, "\u00a77Надеты: Ночное зрение"),
                    Enchantments.PROTECTION, 4, Enchantments.RESPIRATION, 3, Enchantments.AQUA_AFFINITY, 1, Enchantments.UNBREAKING, 3),
            () -> ench(mk(Items.NETHERITE_SWORD, "blade", "\u00a7bКлинок Спин-Даша", 1, "\u00a77ПКМ — рывок вперёд"),
                    Enchantments.SHARPNESS, 5, Enchantments.FIRE_ASPECT, 2, Enchantments.LOOTING, 3, Enchantments.UNBREAKING, 3),
            () -> ench(mk(Items.ELYTRA, "wings", "\u00a7eХвосты Тейлза", 1, "\u00a77Лети, как Тейлз"),
                    Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1),
            () -> mk(Items.TOTEM_OF_UNDYING, "totem", "\u00a76Кольцо Жизни", 1, "\u00a77Ещё один шанс"));

    public static int count(PlayerEntity p, String tag) {
        int n = 0;
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (tagOf(s).equals(tag)) n += s.getCount();
        }
        return n;
    }

    public static void take(PlayerEntity p, String tag, int count) {
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.size() && count > 0; i++) {
            ItemStack s = inv.getStack(i);
            if (tagOf(s).equals(tag)) {
                int t = Math.min(count, s.getCount());
                s.decrement(t);
                count -= t;
            }
        }
    }

    /** tier 1..3: чем выше, тем круче. */
    public static void give(PlayerEntity p, int tier, Vec3d at) {
        if (!(p.getWorld() instanceof ServerWorld w)) return;
        List<ItemStack> drops = new ArrayList<>();
        drops.add(ring(6 + tier * 4));
        drops.add(mk(Items.ENCHANTED_GOLDEN_APPLE, "apple", "\u00a76Яблоко Хаоса", tier >= 2 ? 2 : 1));
        List<Integer> ids = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5, 6));
        Collections.shuffle(ids);
        for (int i = 0; i < tier; i++) drops.add(emerald(ids.get(i)));
        List<Supplier<ItemStack>> gear = new ArrayList<>(GEAR);
        Collections.shuffle(gear);
        int gearCount = tier == 1 ? 0 : (tier == 2 ? 1 : 2);
        for (int i = 0; i < gearCount; i++) drops.add(gear.get(i).get());

        StringJoiner names = new StringJoiner("\u00a77, \u00a7f");
        for (ItemStack s : drops) {
            ItemEntity ie = new ItemEntity(w, at.x + (w.random.nextDouble() - 0.5) * 2, at.y + 0.6, at.z + (w.random.nextDouble() - 0.5) * 2, s);
            ie.setToDefaultPickupDelay();
            ie.setGlowing(true);
            w.spawnEntity(ie);
            names.add(s.getName().getString());
        }
        w.playSound(null, BlockPos.ofFloored(at), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.2f, 1f);
        p.sendMessage(Text.literal("\u00a7e✦ Награда (ур. " + tier + "): \u00a7f" + names), false);
    }
}
