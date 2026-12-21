package dev.sonicexe.client;

import dev.sonicexe.SonicExeMod;
import dev.sonicexe.entity.SonicExeEntity;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.Identifier;

public class SonicExeRenderer extends BipedEntityRenderer<SonicExeEntity, PlayerEntityModel<SonicExeEntity>> {
    private static final Identifier TEXTURE = new Identifier(SonicExeMod.MOD_ID, "textures/entity/sonic_exe.png");

    public SonicExeRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public Identifier getTexture(SonicExeEntity entity) {
        return TEXTURE;
    }
}
