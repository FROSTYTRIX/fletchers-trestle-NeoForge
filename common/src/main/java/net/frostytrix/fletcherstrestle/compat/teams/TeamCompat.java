package net.frostytrix.fletcherstrestle.compat.teams;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.PlayerTeam;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.UUID;

/**
 * Whether two players are on the same team: a vanilla scoreboard team, or an
 * FTB Teams party. FTB Teams is read through its public API by reflection, so
 * nothing here needs it installed.
 */
public final class TeamCompat {

    @Nullable
    private static final MethodHandle FTB_API;
    @Nullable
    private static final MethodHandle FTB_LOADED;
    @Nullable
    private static final MethodHandle FTB_MANAGER;
    @Nullable
    private static final MethodHandle FTB_SAME_TEAM;

    static {
        MethodHandle api = null, loaded = null, manager = null, sameTeam = null;
        if (Services.PLATFORM.isModLoaded("ftbteams")) {
            try {
                Class<?> apiClass = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI");
                Class<?> apiType = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI$API");
                Class<?> managerType = Class.forName("dev.ftb.mods.ftbteams.api.TeamManager");
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                api = lookup.findStatic(apiClass, "api", MethodType.methodType(apiType));
                loaded = lookup.findVirtual(apiType, "isManagerLoaded", MethodType.methodType(boolean.class));
                manager = lookup.findVirtual(apiType, "getManager", MethodType.methodType(managerType));
                sameTeam = lookup.findVirtual(managerType, "arePlayersInSameTeam",
                        MethodType.methodType(boolean.class, UUID.class, UUID.class));
            } catch (ReflectiveOperationException | RuntimeException e) {
                FletcherTrestle.LOGGER.warn("FTB Teams is installed but its API couldn't be read; wardens won't know its teams", e);
                api = null;
            }
        }
        FTB_API = api;
        FTB_LOADED = loaded;
        FTB_MANAGER = manager;
        FTB_SAME_TEAM = sameTeam;
    }

    private TeamCompat() {
    }

    /** Whether the player {@code owner} (by id and name) and {@code other} share a team. */
    public static boolean sameTeam(Level level, UUID owner, String ownerName, Player other) {
        if (owner.equals(other.getUUID())) return true;
        if (!ownerName.isEmpty()) {
            PlayerTeam ownerTeam = level.getScoreboard().getPlayersTeam(ownerName);
            if (ownerTeam != null && ownerTeam == other.getTeam()) return true;
        }
        return ftbSameTeam(owner, other.getUUID());
    }

    /**
     * Whether a vanilla team stops the owner's side from hurting {@code other}:
     * both on one team that has friendly fire turned off.
     */
    public static boolean friendlyFireBlocked(Level level, String ownerName, Player other) {
        if (ownerName.isEmpty()) return false;
        PlayerTeam ownerTeam = level.getScoreboard().getPlayersTeam(ownerName);
        return ownerTeam != null && ownerTeam == other.getTeam() && !ownerTeam.isAllowFriendlyFire();
    }

    private static boolean ftbSameTeam(UUID a, UUID b) {
        if (FTB_API == null || FTB_LOADED == null || FTB_MANAGER == null || FTB_SAME_TEAM == null) return false;
        try {
            Object api = FTB_API.invoke();
            if (!(boolean) FTB_LOADED.invoke(api)) return false;
            return (boolean) FTB_SAME_TEAM.invoke(FTB_MANAGER.invoke(api), a, b);
        } catch (Throwable e) {
            return false;
        }
    }
}
