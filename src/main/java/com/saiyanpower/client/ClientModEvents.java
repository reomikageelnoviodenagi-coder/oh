package com.saiyanpower.client;

import com.saiyanpower.SaiyanMod;
import com.saiyanpower.entity.ModEntities;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SaiyanMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent e) {
        e.register(Keys.MENU);
        e.register(Keys.SSJ);
        e.register(Keys.KAIOKEN);
        e.register(Keys.KAMEHAMEHA);
        e.register(Keys.KI_BLAST);
        e.register(Keys.GENKIDAMA);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
        // The ki ball and the Genkidama are drawn with particles, so their renderer draws nothing.
        e.registerEntityRenderer(ModEntities.KI_BLAST.get(), NoopRenderer::new);
        e.registerEntityRenderer(ModEntities.GENKIDAMA.get(), NoopRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(HairModel.LAYER, HairModel::createLayer);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers e) {
        PlayerRenderer def = e.getSkin("default");
        if (def != null) def.addLayer(new SaiyanHairLayer(def, e.getEntityModels()));
        PlayerRenderer slim = e.getSkin("slim");
        if (slim != null) slim.addLayer(new SaiyanHairLayer(slim, e.getEntityModels()));
    }
}
