package com.saiyanpower.server;

import com.saiyanpower.data.PlayerStats;
import com.saiyanpower.entity.GenkidamaEntity;
import com.saiyanpower.entity.KiBlastEntity;
import com.saiyanpower.entity.ModEntities;
import com.saiyanpower.network.FormPacket;
import com.saiyanpower.network.Network;
import com.saiyanpower.network.SyncPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Everything the server does: upgrades, transformations, skills, attributes, flight, syncing. */
public final class ServerLogic {
    private static final UUID STR_ID = UUID.fromString("5b3e0a46-6f7a-4c0e-9d54-0a1b2c3d4e01");
    private static final UUID SPD_ID = UUID.fromString("5b3e0a46-6f7a-4c0e-9d54-0a1b2c3d4e02");
    private static final UUID HP_ID = UUID.fromString("5b3e0a46-6f7a-4c0e-9d54-0a1b2c3d4e03");

    private static final Map<UUID, long[]> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Float> LAST_KI = new HashMap<>();

    private ServerLogic() {}

    // ------------------------------------------------------------------ actions

    public static void handleAction(ServerPlayer p, int action) {
        if (action >= 0 && action < PlayerStats.STAT_COUNT) {
            upgrade(p, action);
        } else if (action == Network.ACTION_SSJ) {
            toggleSsj(p);
        } else if (action == Network.ACTION_KAIOKEN) {
            toggleKaioken(p);
        } else if (action == Network.ACTION_KAMEHAMEHA || action == Network.ACTION_KI_BLAST || action == Network.ACTION_GENKIDAMA) {
            useSkill(p, action);
        }
    }

    private static void upgrade(ServerPlayer p, int stat) {
        int lvl = PlayerStats.getLevel(p, stat);
        if (lvl >= PlayerStats.MAX_LEVEL) return;
        int cost = PlayerStats.upgradeCost(lvl);
        int exp = PlayerStats.getExp(p);
        if (exp < cost) {
            bar(p, "Not enough Power EXP! You need " + cost, ChatFormatting.RED);
            return;
        }
        int before = PlayerStats.minLevel(p);
        PlayerStats.setExp(p, exp - cost);
        PlayerStats.setLevel(p, stat, lvl + 1);
        int after = PlayerStats.minLevel(p);

        applyStats(p);
        sync(p, false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);

        if (before < PlayerStats.KAIOKEN_LEVEL && after >= PlayerStats.KAIOKEN_LEVEL) {
            p.sendSystemMessage(Component.literal("KAIOKEN unlocked! Press K to use it.").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
        if (before < PlayerStats.SSJ_LEVEL && after >= PlayerStats.SSJ_LEVEL) {
            p.sendSystemMessage(Component.literal("SUPER SAIYAN unlocked! Press O to transform.").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
    }

    private static void toggleSsj(ServerPlayer p) {
        int form = PlayerStats.getForm(p);
        if (form == PlayerStats.FORM_SSJ) {
            changeForm(p, PlayerStats.FORM_NONE, false);
            bar(p, "You powered down.", ChatFormatting.GRAY);
            return;
        }
        if (PlayerStats.minLevel(p) < PlayerStats.SSJ_LEVEL) {
            bar(p, "You need level " + PlayerStats.SSJ_LEVEL + " in ALL stats to become a Super Saiyan!", ChatFormatting.RED);
            return;
        }
        changeForm(p, PlayerStats.FORM_SSJ, true);
        PlayerStats.setKi(p, PlayerStats.MAX_KI);
        sync(p, true);

        ServerLevel level = p.serverLevel();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(p.getX(), p.getY(), p.getZ());
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.5F, 0.8F);
        // Invulnerable and rooted during the cutscene
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4, false, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 6, false, false, false));
    }

    private static void toggleKaioken(ServerPlayer p) {
        int form = PlayerStats.getForm(p);
        if (form == PlayerStats.FORM_KAIOKEN) {
            changeForm(p, PlayerStats.FORM_NONE, false);
            bar(p, "Kaioken released.", ChatFormatting.GRAY);
            return;
        }
        if (form == PlayerStats.FORM_SSJ) {
            bar(p, "Power down from Super Saiyan first (press O).", ChatFormatting.RED);
            return;
        }
        if (PlayerStats.minLevel(p) < PlayerStats.KAIOKEN_LEVEL) {
            bar(p, "You need level " + PlayerStats.KAIOKEN_LEVEL + " in ALL stats to use Kaioken!", ChatFormatting.RED);
            return;
        }
        changeForm(p, PlayerStats.FORM_KAIOKEN, false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.6F);
        bar(p, "KAIOKEN!", ChatFormatting.RED);
    }

    private static void changeForm(ServerPlayer p, int form, boolean delaySync) {
        PlayerStats.setForm(p, form);
        applyStats(p);
        if (!delaySync) sync(p, false);
        broadcastForm(p);
    }

    // ------------------------------------------------------------------ skills

    private static void useSkill(ServerPlayer p, int action) {
        if (PlayerStats.getForm(p) != PlayerStats.FORM_SSJ) {
            bar(p, "Skills only work as a Super Saiyan (press O).", ChatFormatting.RED);
            return;
        }
        int skill;
        float cost;
        int cooldown;
        if (action == Network.ACTION_KAMEHAMEHA) {
            skill = 0; cost = 30.0F; cooldown = Beams.DURATION + 40;
        } else if (action == Network.ACTION_GENKIDAMA) {
            skill = 1; cost = 60.0F; cooldown = 240;
        } else {
            skill = 2; cost = 6.0F; cooldown = 6;
        }

        float ki = PlayerStats.getKi(p);
        if (ki < cost) {
            bar(p, "Not enough ki!", ChatFormatting.RED);
            return;
        }
        if (!ready(p, skill, cooldown)) return;
        PlayerStats.setKi(p, ki - cost);
        syncKiIfChanged(p);

        ServerLevel level = p.serverLevel();
        double skillMult = PlayerStats.skillMultFor(p);
        Vec3 look = p.getLookAngle();
        Vec3 eye = p.getEyePosition();

        if (action == Network.ACTION_KAMEHAMEHA) {
            Beams.start(p);
            level.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 1.5F);
            bar(p, "KA-ME-HA-ME-HAAAA!!!", ChatFormatting.AQUA);
        } else if (action == Network.ACTION_GENKIDAMA) {
            GenkidamaEntity g = new GenkidamaEntity(ModEntities.GENKIDAMA.get(), level);
            Vec3 pos = eye.add(look.scale(4.0));
            g.setPos(pos.x, pos.y - 0.5, pos.z);
            g.setOwner(p);
            g.setDamage((float) (GenkidamaEntity.DAMAGE * skillMult));
            g.setDeltaMovement(look.scale(0.9));
            level.addFreshEntity(g);
            level.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 3.0F, 0.5F);
            bar(p, "GENKIDAMA!", ChatFormatting.BLUE);
        } else {
            for (int i = 0; i < 5; i++) {
                KiBlastEntity b = new KiBlastEntity(ModEntities.KI_BLAST.get(), level);
                b.setOwner(p);
                b.setDamage((float) (KiBlastEntity.DAMAGE * skillMult));
                b.setPos(eye.x + look.x * 0.8, eye.y - 0.3 + look.y * 0.8, eye.z + look.z * 0.8);
                b.shootFromRotation(p, p.getXRot(), p.getYRot(), 0.0F, 2.2F, 6.0F);
                level.addFreshEntity(b);
            }
            level.playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 1.6F);
        }
    }

    private static boolean ready(ServerPlayer p, int skill, int cooldownTicks) {
        long now = p.level().getGameTime();
        long[] c = COOLDOWNS.computeIfAbsent(p.getUUID(), k -> new long[3]);
        if (now < c[skill]) return false;
        c[skill] = now + cooldownTicks;
        return true;
    }

    // ------------------------------------------------------------------ stats / flight

    public static void applyStats(ServerPlayer p) {
        int form = PlayerStats.getForm(p);

        double str = (1.0 + PlayerStats.getLevel(p, PlayerStats.STRENGTH) * 0.5) * PlayerStats.strengthMult(form);
        setModifier(p, Attributes.ATTACK_DAMAGE, STR_ID, "Saiyan strength", str - 1.0, AttributeModifier.Operation.ADDITION);

        double spd = (1.0 + PlayerStats.getLevel(p, PlayerStats.SPEED) * 0.01) * PlayerStats.speedMult(form);
        setModifier(p, Attributes.MOVEMENT_SPEED, SPD_ID, "Saiyan speed", spd - 1.0, AttributeModifier.Operation.MULTIPLY_BASE);

        double hp = (20.0 + PlayerStats.getLevel(p, PlayerStats.HEALTH)) * PlayerStats.healthMult(form);
        setModifier(p, Attributes.MAX_HEALTH, HP_ID, "Saiyan health", hp - 20.0, AttributeModifier.Operation.ADDITION);

        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        updateFlight(p);
    }

    private static void setModifier(ServerPlayer p, Attribute attr, UUID id, String name, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (amount != 0.0) inst.addTransientModifier(new AttributeModifier(id, name, amount, op));
    }

    /** Speed level 20 = flight (double-tap jump, like creative). */
    public static void updateFlight(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator()) return;
        Abilities a = p.getAbilities();
        int speedLevel = PlayerStats.getLevel(p, PlayerStats.SPEED);
        int form = PlayerStats.getForm(p);
        boolean changed = false;

        if (speedLevel >= PlayerStats.FLY_LEVEL) {
            if (!a.mayfly) {
                a.mayfly = true;
                changed = true;
            }
            PlayerStats.tag(p).putBoolean("flyGranted", true);
            float formMult = form == PlayerStats.FORM_SSJ ? 3.0F : form == PlayerStats.FORM_KAIOKEN ? 1.8F : 1.0F;
            float target = (0.05F + 0.0015F * speedLevel) * formMult;
            if (Math.abs(a.getFlyingSpeed() - target) > 0.0005F) {
                a.setFlyingSpeed(target);
                changed = true;
            }
        } else if (PlayerStats.tag(p).getBoolean("flyGranted")) {
            a.mayfly = false;
            a.flying = false;
            a.setFlyingSpeed(0.05F);
            PlayerStats.tag(p).putBoolean("flyGranted", false);
            changed = true;
        }
        if (changed) p.onUpdateAbilities();
    }

    // ------------------------------------------------------------------ exp

    public static void onMobKilled(ServerPlayer p, LivingEntity victim) {
        int gain = Math.max(5, (int) victim.getMaxHealth());
        PlayerStats.setExp(p, Math.min(1_000_000, PlayerStats.getExp(p) + gain));
        sync(p, false);
        bar(p, "+" + gain + " Power EXP", ChatFormatting.GOLD);
    }

    // ------------------------------------------------------------------ syncing

    public static void sync(ServerPlayer p, boolean cutscene) {
        int[] lv = new int[PlayerStats.STAT_COUNT];
        for (int i = 0; i < lv.length; i++) lv[i] = PlayerStats.getLevel(p, i);
        float ki = PlayerStats.getKi(p);
        LAST_KI.put(p.getUUID(), ki);
        Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
                new SyncPacket(lv, PlayerStats.getExp(p), PlayerStats.getForm(p), ki, cutscene));
    }

    public static void syncKiIfChanged(ServerPlayer p) {
        Float last = LAST_KI.get(p.getUUID());
        float now = PlayerStats.getKi(p);
        if (last == null || Math.abs(last - now) > 0.01F) sync(p, false);
    }

    public static void broadcastForm(ServerPlayer p) {
        Network.CHANNEL.send(PacketDistributor.ALL.noArg(), new FormPacket(p.getUUID(), PlayerStats.getForm(p)));
    }

    public static void sendFormTo(ServerPlayer receiver, ServerPlayer other) {
        Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver),
                new FormPacket(other.getUUID(), PlayerStats.getForm(other)));
    }

    public static void forget(UUID id) {
        COOLDOWNS.remove(id);
        LAST_KI.remove(id);
        Beams.remove(id);
    }

    private static void bar(ServerPlayer p, String text, ChatFormatting color) {
        p.displayClientMessage(Component.literal(text).withStyle(color), true);
    }
}
