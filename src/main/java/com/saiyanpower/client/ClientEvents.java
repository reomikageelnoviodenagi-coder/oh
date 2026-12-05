package com.saiyanpower.client;

import com.saiyanpower.SaiyanMod;
import com.saiyanpower.data.ClientData;
import com.saiyanpower.data.PlayerStats;
import com.saiyanpower.network.ActionPacket;
import com.saiyanpower.network.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SaiyanMod.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    private static void send(int action) {
        Network.CHANNEL.sendToServer(new ActionPacket(action));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (ClientData.cutsceneTicks > 0) ClientData.cutsceneTicks--;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        while (Keys.MENU.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new StatsScreen());
        }
        while (Keys.SSJ.consumeClick()) send(Network.ACTION_SSJ);
        while (Keys.KAIOKEN.consumeClick()) send(Network.ACTION_KAIOKEN);
        while (Keys.KAMEHAMEHA.consumeClick()) send(Network.ACTION_KAMEHAMEHA);
        while (Keys.GENKIDAMA.consumeClick()) send(Network.ACTION_GENKIDAMA);
        // ki blasts can be held down
        while (Keys.KI_BLAST.consumeClick()) { /* clear queued clicks */ }
        if (mc.screen == null && Keys.KI_BLAST.isDown()) send(Network.ACTION_KI_BLAST);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        GuiGraphics g = e.getGuiGraphics();
        int w = e.getWindow().getGuiScaledWidth();
        int h = e.getWindow().getGuiScaledHeight();

        if (ClientData.cutsceneTicks > 0) {
            CutsceneRenderer.render(g, w, h, e.getPartialTick());
            return;
        }
        if (mc.options.hideGui || ClientData.form == PlayerStats.FORM_NONE) return;

        boolean ssj = ClientData.form == PlayerStats.FORM_SSJ;
        int x = w - 112;
        int y = h - 34;
        g.drawString(mc.font, ssj ? "SUPER SAIYAN" : "KAIOKEN", x, y - 11, ssj ? 0xFFD21A : 0xFF4040, true);
        if (ssj) {
            int bw = 100;
            g.fill(x - 1, y - 1, x + bw + 1, y + 7, 0xFF000000);
            g.fill(x, y, x + bw, y + 6, 0xFF333333);
            g.fill(x, y, x + (int) (bw * (ClientData.ki / PlayerStats.MAX_KI)), y + 6, 0xFF3FA9FF);
            g.drawString(mc.font, "KI", x - 14, y - 1, 0x3FA9FF, true);
        }
    }

    /** With 4x speed the vanilla FOV effect becomes extreme, so keep it tame. */
    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent e) {
        e.setNewFovModifier(Mth.clamp(e.getNewFovModifier(), 0.9F, 1.2F));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientData.reset();
    }
}
