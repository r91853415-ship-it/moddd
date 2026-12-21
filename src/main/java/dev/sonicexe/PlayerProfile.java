package dev.sonicexe;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TridentItem;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * "Память" Sonic.exe о том, КАК ты играешь. По профилю выбирается тактика:
 * крадёшься -> сонар, сидишь в норе -> осада, строишь столбы -> снос столбов,
 * стреляешь -> уклонение, бегаешь -> перехват с упреждением.
 */
public final class PlayerProfile {
    public enum Strategy { HUNTER, SONAR, INTERCEPTOR, SIEGE, AERIAL, MARKSMAN }

    private static final Map<UUID, PlayerProfile> MAP = new HashMap<>();
    public static PlayerProfile get(PlayerEntity p) { return MAP.computeIfAbsent(p.getUuid(), k -> new PlayerProfile()); }
    public static void forget(UUID id) { MAP.remove(id); }

    public double sneak, sprint, bunker, pillar, ranged, water;
    public int defeats, gear;
    public Strategy strategy = Strategy.HUNTER;
    /** Реальная скорость игрока (блоков за тик): серверная velocity у игроков ненадёжна. */
    public Vec3d vel = Vec3d.ZERO;
    private Vec3d prev;
    private double lastX, lastY, lastZ;
    private boolean init;

    public void track(PlayerEntity p) {
        Vec3d now = p.getPos();
        if (prev != null) vel = now.subtract(prev);
        prev = now;
    }

    public double horizontalSpeed() { return Math.hypot(vel.x, vel.z); }

    public static boolean isRanged(Item i) { return i instanceof BowItem || i instanceof CrossbowItem || i instanceof TridentItem; }

    private static int tierOf(ItemStack s) {
        if (s.isEmpty()) return 0;
        String id = Registries.ITEM.getId(s.getItem()).getPath();
        if (id.contains("netherite")) return 5;
        if (id.contains("diamond")) return 4;
        if (id.contains("iron")) return 3;
        if (id.contains("chainmail")) return 2;
        if (id.contains("golden") || id.contains("leather") || id.contains("turtle")) return 1;
        return 0;
    }

    /** Вызывать раз в секунду. */
    public void update(ServerPlayerEntity p) {
        sneak *= 0.97; sprint *= 0.97; bunker *= 0.97; pillar *= 0.97; ranged *= 0.97; water *= 0.97;
        if (p.isSneaking()) sneak++;
        if (p.isSprinting()) sprint++;
        if (p.isTouchingWater()) water++;
        if (isRanged(p.getMainHandStack().getItem())) ranged++;

        World w = p.getWorld();
        boolean under = false;
        if (w.getRegistryKey() == World.OVERWORLD) {
            under = w.getTopY(Heightmap.Type.WORLD_SURFACE, p.getBlockX(), p.getBlockZ()) > p.getY() + 3;
        }
        if (under && horizontalSpeed() < 0.02) bunker++;
        if (init && p.getY() - lastY >= 2.5 && Math.hypot(p.getX() - lastX, p.getZ() - lastZ) < 2) pillar += 3;
        lastX = p.getX(); lastY = p.getY(); lastZ = p.getZ(); init = true;

        int g = tierOf(p.getMainHandStack());
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            g += tierOf(p.getEquippedStack(slot));
        }
        gear = g;

        double[] w2 = {sneak, sprint * 0.8, bunker * 1.5, pillar * 2, ranged * 1.5};
        Strategy[] st = {Strategy.SONAR, Strategy.INTERCEPTOR, Strategy.SIEGE, Strategy.AERIAL, Strategy.MARKSMAN};
        Strategy best = Strategy.HUNTER;
        double bv = 3;
        for (int i = 0; i < w2.length; i++) if (w2[i] > bv) { bv = w2[i]; best = st[i]; }
        strategy = best;
    }
}
