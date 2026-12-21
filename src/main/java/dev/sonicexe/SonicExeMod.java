package dev.sonicexe;

import net.fabricmc.api.ModInitializer;

public class SonicExeMod implements ModInitializer {
    public static final String MOD_ID = "sonicexe";

    @Override
    public void onInitialize() {
        ModEntities.register();
        Artifacts.init();
        SonicDirector.init();
    }
}
