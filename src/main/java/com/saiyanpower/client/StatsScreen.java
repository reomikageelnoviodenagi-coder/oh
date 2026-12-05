package com.saiyanpower.client;

import com.saiyanpower.data.ClientData;
import com.saiyanpower.data.PlayerStats;
import com.saiyanpower.network.ActionPacket;
import com.saiyanpower.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The upgrade menu (U). */
public class StatsScreen extends Screen {
    private static final int ROW = 30;

    public StatsScreen() {
        super(Component.literal("Saiyan Power"));
    }

    @Override
    protected void init() {
        int top = this.height / 2 - 55;
        for (int i = 0; i < PlayerStats.STAT_COUNT; i++) {
            final int stat = i;
            this.addRenderableWidget(Button.builder(Component.literal("+"),
                            b -> Network.CHANNEL.sendToServer(new ActionPacket(stat)))
                    .bounds(this.width / 2 + 110, top + i * ROW - 5, 22, 20)
                    .build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g);
        int cx = this.width / 2;
        int top = this.height / 2 - 55;

        g.drawCenteredString(this.font, "SAIYAN POWER", cx, top - 44, 0xFFD21A);
        g.drawCenteredString(this.font, "Power EXP: " + ClientData.exp, cx, top - 30, 0xFFFFFF);

        for (int i = 0; i < PlayerStats.STAT_COUNT; i++) {
            int lvl = ClientData.levels[i];
            String cost = lvl >= PlayerStats.MAX_LEVEL ? "MAX" : "Cost: " + PlayerStats.upgradeCost(lvl);
            g.drawString(this.font, PlayerStats.NAMES[i] + "   Lv " + lvl + "/" + PlayerStats.MAX_LEVEL, cx - 130, top + i * ROW, 0xFFFFFF);
            g.drawString(this.font, cost, cx + 30, top + i * ROW, 0xAAAAAA);
        }

        int min = Math.min(Math.min(ClientData.levels[0], ClientData.levels[1]), Math.min(ClientData.levels[2], ClientData.levels[3]));
        int y = top + 4 * ROW + 6;
        g.drawCenteredString(this.font, (ClientData.levels[PlayerStats.SPEED] >= PlayerStats.FLY_LEVEL ? "Flight: UNLOCKED (double-tap jump)" : "Flight: Speed Lv 20"), cx, y, 0xA0E0FF);
        g.drawCenteredString(this.font, (min >= PlayerStats.KAIOKEN_LEVEL ? "Kaioken: UNLOCKED (K)" : "Kaioken: all stats Lv 10"), cx, y + 12, 0xFF6060);
        g.drawCenteredString(this.font, (min >= PlayerStats.SSJ_LEVEL ? "Super Saiyan: UNLOCKED (O)" : "Super Saiyan: all stats Lv 20"), cx, y + 24, 0xFFD21A);

        int bonus = (int) Math.round((PlayerStats.skillMult(ClientData.levels[PlayerStats.STRENGTH]) - 1.0) * 100.0);
        g.drawCenteredString(this.font, "Skill damage bonus: +" + bonus + "% (grows with Strength above Lv 20)", cx, y + 40, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Keys.MENU.matches(key, scan)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
