package dev.sonicexe;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

/** Хранит в мире: победил ли игрок (убит Дракон Края). */
public class SonicState extends PersistentState {
    public boolean won = false;

    public static SonicState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager()
                .getOrCreate(SonicState::fromNbt, SonicState::new, "sonicexe_state");
    }

    public static SonicState fromNbt(NbtCompound nbt) {
        SonicState s = new SonicState();
        s.won = nbt.getBoolean("won");
        return s;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        nbt.putBoolean("won", won);
        return nbt;
    }
}
