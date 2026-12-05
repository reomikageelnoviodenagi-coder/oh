package com.saiyanpower.client;

import com.saiyanpower.data.ClientData;
import com.saiyanpower.network.FormPacket;
import com.saiyanpower.network.SyncPacket;
import net.minecraft.client.Minecraft;

/** Only ever called on the client (through DistExecutor). */
public final class ClientHandler {
    private ClientHandler() {}

    public static void onSync(SyncPacket m) {
        System.arraycopy(m.levels, 0, ClientData.levels, 0, ClientData.levels.length);
        ClientData.exp = m.exp;
        ClientData.form = m.form;
        ClientData.ki = m.ki;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) ClientData.FORMS.put(mc.player.getUUID(), m.form);
        if (m.cutscene) ClientData.cutsceneTicks = ClientData.CUTSCENE_TICKS;
    }

    public static void onForm(FormPacket m) {
        ClientData.FORMS.put(m.uuid, m.form);
    }
}
