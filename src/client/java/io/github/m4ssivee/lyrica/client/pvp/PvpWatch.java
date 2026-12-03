package io.github.m4ssivee.lyrica.client.pvp;

import io.github.m4ssivee.lyrica.client.compat.Mc;
import io.github.m4ssivee.lyrica.client.Keys;
import io.github.m4ssivee.lyrica.client.Guard;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.core.pvp.FightStyle;
import io.github.m4ssivee.lyrica.core.pvp.FightTracker;
import io.github.m4ssivee.lyrica.core.pvp.PvpMode;
import io.github.m4ssivee.lyrica.core.settings.Settings;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@Environment(EnvType.CLIENT)
public final class PvpWatch {
    private static final double NEAR = 6.0;
    private static final FightTracker TRACKER = new FightTracker();
    private static Object level;
    private static int lastHurtTime;
    private static long fightStartMs = Long.MIN_VALUE;
    private static boolean wasFight;
    private static ServerData hostFor;
    private static String host = "";

    private PvpWatch() {
    }

    public static void install() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            Guard.run("pvp.attack", () -> {
                if (world.isClientSide() && entity instanceof Player && entity != player) {
                    TRACKER.hitPlayer(System.currentTimeMillis());
                }
            });

            return InteractionResult.PASS;
        });
    }

    public static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (mc.level != level) {
            level = mc.level;
            TRACKER.reset();
            lastHurtTime = 0;
            wasFight = false;
        }

        LocalPlayer p = mc.player;
        Settings s = Session.get().settings();
        if (p != null && mc.level != null) {
            if (p.hurtTime > lastHurtTime && hurtByPlayer(mc, p)) {
                TRACKER.hurtByPlayer(now);
            }

            lastHurtTime = p.hurtTime;
            float health = p.getMaxHealth() > 0.0F ? p.getHealth() / p.getMaxHealth() : 1.0F;
            TRACKER.tick(now, weapon(p.getMainHandItem()), health, onListedServer(mc, s), s.fightTriggers, s.pvpMode, s.calmSeconds);
            boolean fight = TRACKER.inFight();
            if (fight && !wasFight) {
                fightStartMs = now;
            }

            wasFight = fight;
        }
    }

    public static void keyToggle(Minecraft mc) {
        TRACKER.keyToggle(System.currentTimeMillis());
        Component msg = Session.get().settings().pvpMode == PvpMode.OFF
            ? Component.translatable("lyrica.pvp.keyOff")
            : Component.translatable(TRACKER.inFight() ? "lyrica.pvp.keyOn" : "lyrica.pvp.keyDone", Keys.PVP.getTranslatedKeyMessage());
        Mc.actionBar(msg);
    }

    public static float blend() {
        return TRACKER.blend(System.currentTimeMillis());
    }

    public static long fightAgeMs() {
        return TRACKER.inFight() ? System.currentTimeMillis() - fightStartMs : Long.MAX_VALUE;
    }

    public static FightStyle style() {
        return Session.get().settings().fightStyle;
    }

    static boolean weapon(ItemStack st) {
        return st.is(ItemTags.SWORDS)
            || st.is(ItemTags.AXES)
            || st.is(Items.MACE)
            || st.is(Items.TRIDENT)
            || st.is(Items.BOW)
            || st.is(Items.CROSSBOW)
            || st.is(Items.END_CRYSTAL);
    }

    private static boolean hurtByPlayer(Minecraft mc, LocalPlayer p) {
        DamageSource src = p.getLastDamageSource();
        if (src == null) {
            LivingEntity by = p.getLastHurtByMob();
            return by != null ? by instanceof Player : otherPlayerNear(mc, p);
        } else {
            return src.getEntity() instanceof Player o && o != p;
        }
    }

    private static boolean otherPlayerNear(Minecraft mc, LocalPlayer me) {
        for (Player o : mc.level.players()) {
            if (o != me && !o.isSpectator() && o.distanceToSqr(me) <= 36.0) {
                return true;
            }
        }

        return false;
    }

    private static boolean onListedServer(Minecraft mc, Settings s) {
        ServerData d = mc.getCurrentServer();
        if (d != null && (s.fightTriggers & 8) != 0 && !s.pvpServers.isEmpty()) {
            if (d != hostFor) {
                hostFor = d;
                host = hostOf(d.ip);
            }

            return s.pvpServers.contains(host);
        } else {
            return false;
        }
    }

    public static String hostOf(String address) {
        String h = address == null ? "" : address.trim().toLowerCase(Locale.ROOT);
        int colon = h.lastIndexOf(58);
        if (colon > 0 && h.indexOf(58) == colon) {
            h = h.substring(0, colon);
        }

        return h;
    }
}
