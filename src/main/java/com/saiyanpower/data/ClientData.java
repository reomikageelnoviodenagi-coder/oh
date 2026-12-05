package com.saiyanpower.data;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Client-side copy of the data (plain fields only, safe to load anywhere). */
public final class ClientData {
    public static final int CUTSCENE_TICKS = 70;

    public static final int[] levels = new int[PlayerStats.STAT_COUNT];
    public static int exp = 0;
    public static int form = 0;
    public static float ki = PlayerStats.MAX_KI;
    public static int cutsceneTicks = 0;

    /** Forms of every player we know about (used to draw the golden hair). */
    public static final Map<UUID, Integer> FORMS = new HashMap<>();

    private ClientData() {}

    public static int getForm(UUID id) { return FORMS.getOrDefault(id, 0); }

    public static void reset() {
        for (int i = 0; i < levels.length; i++) levels[i] = 0;
        exp = 0;
        form = 0;
        ki = PlayerStats.MAX_KI;
        cutsceneTicks = 0;
        FORMS.clear();
    }
}
