package net.frostytrix.fletcherstrestle.garrison;

import net.frostytrix.fletcherstrestle.block.entity.WardenStatueBlockEntity;
import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.frostytrix.fletcherstrestle.network.WindingPacket;
import net.frostytrix.fletcherstrestle.network.WindingScreenPayload;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.frostytrix.fletcherstrestle.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Winding a Bolt Warden, or a statue of one, from the winding screen.
 *
 * <p>The screen runs on the client: the player holds a key to wind the spring
 * and, if the server plays it with skill checks ({@code winding_minigame}), hits
 * a key as a needle crosses a mark on the dial. A great hit overwinds the spring
 * a little past full; a miss lets the ratchet slip back. The client reports where
 * it got to, and the server only believes as much as the time the screen was
 * open allows.</p>
 *
 * <p>A warden being wound stops what it's doing and turns its key to the
 * winder. A statue wound at all comes to life, and an unclaimed one becomes the
 * winder's.</p>
 */
public final class WardenWinding {

    /** Ticks of winding from run down to full. */
    public static final int FULL_WIND_TICKS = 140;
    public static final float WIND_RATE = 1.0f / FULL_WIND_TICKS;
    /** How much a great hit on a skill check overwinds the spring. */
    public static final float GREAT_BONUS = 0.05f;
    public static final float MAX_OVERWIND = GarrisonGolemEntity.MAX_SPRING - GarrisonGolemEntity.FULL_SPRING;
    /** Skill checks come at least this many ticks apart. */
    public static final int MIN_CHECK_GAP = 30;
    /** How far from the warden the winder can go before the screen closes. */
    private static final double REACH = 6.0;
    /** The longest the screen stays open. */
    private static final long MAX_TICKS = 1200;
    /** How long a session the server closed waits for the client's result. */
    private static final long CLOSE_GRACE = 40;
    private static final int SOUND_INTERVAL = 6;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private static final class Session {
        /** The warden's entity id, or -1 for a statue. */
        final int golem;
        @Nullable
        final BlockPos statue;
        final ResourceKey<Level> dimension;
        final long started;
        final float startSpring;
        final boolean minigame;
        boolean holding;
        /** When the server closed the screen, or -1 while it's open. */
        long closedAt = -1;

        Session(int golem, @Nullable BlockPos statue, ServerLevel level, float startSpring) {
            this.golem = golem;
            this.statue = statue;
            this.dimension = level.dimension();
            this.started = level.getGameTime();
            this.startSpring = startSpring;
            this.minigame = FletcherConfig.GARRISON_WINDING_MINIGAME.get();
        }

        boolean targets(int golem, @Nullable BlockPos statue) {
            return closedAt < 0 && (golem >= 0 ? this.golem == golem : statue != null && statue.equals(this.statue));
        }
    }

    private WardenWinding() {
    }

    // ---------------- starting ----------------

    public static void begin(ServerPlayer player, GarrisonGolemEntity golem) {
        if (busy(player, golem.getId(), null)) return;
        if (WardenTargeting.shouldShoot(golem, player)) {
            tell(player, "hostile");
            return;
        }
        float spring = golem.getSpring();
        if (spring >= GarrisonGolemEntity.FULL_SPRING - 0.005f) {
            tell(player, "full");
            return;
        }
        open(player, new Session(golem.getId(), null, player.serverLevel(), spring), spring, golem.getDisplayName());
    }

    public static void begin(ServerPlayer player, WardenStatueBlockEntity statue) {
        BlockPos pos = statue.getBlockPos().immutable();
        if (busy(player, -1, pos)) return;
        Component name = statue.getCustomName() != null ? statue.getCustomName()
                : statue.getBlockState().getBlock().getName();
        open(player, new Session(-1, pos, player.serverLevel(), 0.0f), 0.0f, name);
    }

    private static boolean busy(ServerPlayer player, int golem, @Nullable BlockPos statue) {
        for (Map.Entry<UUID, Session> entry : SESSIONS.entrySet()) {
            if (!entry.getKey().equals(player.getUUID()) && entry.getValue().targets(golem, statue)) {
                tell(player, "busy");
                return true;
            }
        }
        return false;
    }

    private static void open(ServerPlayer player, Session session, float spring, Component name) {
        Session old = SESSIONS.put(player.getUUID(), session);
        if (old != null) {
            setHolding(player, old, false);
        }
        Services.NETWORK.sendToPlayer(player, new WindingScreenPayload(true, spring, session.minigame, name));
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.fletcherstrestle.winding." + key), true);
    }

    // ---------------- from the screen ----------------

    public static void receive(ServerPlayer player, WindingPacket packet) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) return;
        switch (packet.action()) {
            case WindingPacket.HOLD -> {
                if (session.closedAt < 0) setHolding(player, session, true);
            }
            case WindingPacket.RELEASE -> setHolding(player, session, false);
            case WindingPacket.FINISH -> finish(player, session, packet);
            default -> {
            }
        }
    }

    private static void finish(ServerPlayer player, Session session, WindingPacket packet) {
        SESSIONS.remove(player.getUUID());
        setHolding(player, session, false);
        ServerLevel level = player.serverLevel();
        if (!level.dimension().equals(session.dimension)) return;

        // No more than the time the screen was open allows, with a little slack for lag.
        long end = session.closedAt >= 0 ? session.closedAt : level.getGameTime();
        long elapsed = Math.max(0, end - session.started);
        float most = Math.min(GarrisonGolemEntity.FULL_SPRING, session.startSpring + (elapsed + 5) * WIND_RATE * 1.1f);
        float progress = Mth.clamp(packet.progress(), session.startSpring, Math.max(session.startSpring, most));
        int greats = session.minigame ? Mth.clamp(packet.greats(), 0, (int) (elapsed / MIN_CHECK_GAP) + 1) : 0;
        float overwind = Mth.clamp(packet.overwind(), 0.0f, Math.min(MAX_OVERWIND, greats * GREAT_BONUS));
        float spring = progress + overwind;
        if (spring <= session.startSpring + 1.0e-3f) return;

        if (session.golem >= 0) {
            if (level.getEntity(session.golem) instanceof GarrisonGolemEntity golem && golem.isAlive()) {
                golem.setSpring(spring);
                if (golem.getOwner() == null && !Services.PLATFORM.isFakePlayer(player)) {
                    golem.setOwner(player);
                }
                level.playSound(null, golem.getX(), golem.getY(), golem.getZ(), ModSounds.GARRISON_WOUND.get(),
                        SoundSource.NEUTRAL, 1.0f, 1.0f);
            }
        } else if (session.statue != null) {
            if (spring < WardenStatues.MIN_TO_WAKE) {
                tell(player, "not_enough");
                return;
            }
            WardenStatues.wake(level, session.statue, spring, player);
        }
    }

    // ---------------- every tick ----------------

    /** Closes the screen if its warden is gone or out of reach, and lets others hear the winding. */
    public static void onPlayerTick(Player player) {
        if (SESSIONS.isEmpty() || !(player instanceof ServerPlayer serverPlayer)) return;
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) return;
        ServerLevel level = serverPlayer.serverLevel();
        long now = level.getGameTime();
        if (session.closedAt >= 0) {
            if (now - session.closedAt > CLOSE_GRACE) {
                SESSIONS.remove(player.getUUID());
            }
            return;
        }
        Vec3 at = level.dimension().equals(session.dimension) ? where(level, session) : null;
        if (at == null || !player.isAlive() || player.distanceToSqr(at) > REACH * REACH || now - session.started > MAX_TICKS) {
            close(serverPlayer, session, now);
            return;
        }
        if (session.holding && (now - session.started) % SOUND_INTERVAL == 0) {
            // The winder hears their own winding from the screen.
            level.playSound(player, at.x, at.y, at.z, ModSounds.GARRISON_WIND.get(), SoundSource.NEUTRAL, 0.7f,
                    0.95f + level.random.nextFloat() * 0.1f);
        }
    }

    /** A winder who gets hurt lets go. */
    public static void onPlayerHurt(Player player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session != null && session.closedAt < 0 && player instanceof ServerPlayer serverPlayer) {
            close(serverPlayer, session, serverPlayer.serverLevel().getGameTime());
        }
    }

    public static void onLogout(Player player) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session != null && player instanceof ServerPlayer serverPlayer) {
            setHolding(serverPlayer, session, false);
        }
    }

    private static void close(ServerPlayer player, Session session, long now) {
        session.closedAt = now;
        setHolding(player, session, false);
        Services.NETWORK.sendToPlayer(player, WindingScreenPayload.close());
    }

    @Nullable
    private static Vec3 where(ServerLevel level, Session session) {
        if (session.golem >= 0) {
            return level.getEntity(session.golem) instanceof GarrisonGolemEntity golem && golem.isAlive()
                    ? golem.position().add(0.0, 1.0, 0.0) : null;
        }
        return session.statue != null && level.getBlockEntity(session.statue) instanceof WardenStatueBlockEntity
                ? session.statue.getCenter().add(0.0, 0.5, 0.0) : null;
    }

    private static void setHolding(ServerPlayer player, Session session, boolean holding) {
        session.holding = holding;
        ServerLevel level = player.server.getLevel(session.dimension);
        if (level == null) return;
        if (session.golem >= 0) {
            if (level.getEntity(session.golem) instanceof GarrisonGolemEntity golem) {
                golem.setBeingWound(holding);
            }
        } else if (session.statue != null && level.getBlockEntity(session.statue) instanceof WardenStatueBlockEntity statue) {
            statue.setWinding(holding);
        }
    }

    // ---------------- for the warden ----------------

    /** The player winding this warden right now, if any. */
    @Nullable
    public static Player winderOf(GarrisonGolemEntity golem) {
        if (SESSIONS.isEmpty()) return null;
        for (Map.Entry<UUID, Session> entry : SESSIONS.entrySet()) {
            Session session = entry.getValue();
            if (session.targets(golem.getId(), null) && golem.level().dimension().equals(session.dimension)) {
                return golem.level().getPlayerByUUID(entry.getKey());
            }
        }
        return null;
    }
}
