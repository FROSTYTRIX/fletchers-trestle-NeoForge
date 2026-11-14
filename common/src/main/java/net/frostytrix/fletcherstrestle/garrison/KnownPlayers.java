package net.frostytrix.fletcherstrestle.garrison;

import com.mojang.authlib.GameProfile;
import net.frostytrix.fletcherstrestle.component.GarrisonOrders;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.util.StringUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Players the server knows, for Garrison Orders: those online, then those in its
 * profile cache ({@code usercache.json}: everyone who has joined lately). It never
 * asks Mojang, which would hold up the server, and an offline-mode server would
 * vouch for any name at all: a name nobody has played under here stays unknown.
 */
public final class KnownPlayers {

    private KnownPlayers() {
    }

    @Nullable
    public static GameProfile byName(MinecraftServer server, String name) {
        if (name.isEmpty() || !StringUtil.isValidPlayerName(name)) return null;
        ServerPlayer online = server.getPlayerList().getPlayerByName(name);
        if (online != null) return online.getGameProfile();
        GameProfileCache cache = server.getProfileCache();
        if (cache == null) return null;
        GameProfileCache.GameProfileInfo cached = cache.profilesByName.get(name.toLowerCase(Locale.ROOT));
        return cached != null ? cached.getProfile() : null;
    }

    /** A known player's name now, which may have changed since they went on a sheet. */
    @Nullable
    public static String nameOf(MinecraftServer server, UUID id) {
        ServerPlayer online = server.getPlayerList().getPlayer(id);
        if (online != null) return online.getGameProfile().getName();
        GameProfileCache cache = server.getProfileCache();
        return cache != null ? cache.get(id).map(GameProfile::getName).orElse(null) : null;
    }

    /**
     * The orders as written, with the UUIDs of the players the server knows, their
     * names spelt as they spell them. A name already on the sheet keeps its UUID,
     * so someone who has changed their name since is still them. Names the server
     * doesn't know stay as written, matched by name until it does.
     */
    public static GarrisonOrders resolve(MinecraftServer server, GarrisonOrders written, GarrisonOrders before) {
        List<GarrisonOrders.Entry> resolved = new ArrayList<>();
        for (GarrisonOrders.Entry entry : written.sanitized().players()) {
            Optional<UUID> id = before.players().stream()
                    .filter(old -> old.id().isPresent() && old.name().equalsIgnoreCase(entry.name()))
                    .findFirst().flatMap(GarrisonOrders.Entry::id);
            String name = entry.name();
            if (id.isPresent()) {
                String now = nameOf(server, id.get());
                if (now != null && StringUtil.isValidPlayerName(now)) name = now;
            } else {
                GameProfile profile = byName(server, name);
                if (profile != null && StringUtil.isValidPlayerName(profile.getName())) {
                    id = Optional.of(profile.getId());
                    name = profile.getName();
                }
            }
            resolved.add(new GarrisonOrders.Entry(name, id, entry.foe()));
        }
        return new GarrisonOrders(resolved, written.othersOnSight()).sanitized();
    }
}
