package net.frostytrix.fletcherstrestle.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Garrison Orders: players a Bolt Warden is told about, each a friend (never shot)
 * or a foe (shot on sight), and what it does about everyone else: shoot them on
 * sight, or, as with no orders at all, only if they attack. They are written on
 * the sheet, and kept by the warden and its statue once given.
 *
 * <p>A player the server has seen is remembered by UUID, so the orders survive a
 * change of name; one it hasn't is matched by name, ignoring case. Shooting on
 * sight also needs the server's {@code on_sight_orders}.</p>
 */
public record GarrisonOrders(List<Entry> players, boolean othersOnSight) {

    public static final int MAX_PLAYERS = 32;
    public static final GarrisonOrders NONE = new GarrisonOrders(List.of(), false);

    public GarrisonOrders {
        players = List.copyOf(players);
    }

    /** One player on the sheet. */
    public record Entry(String name, Optional<UUID> id, boolean foe) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(Entry::name),
                UUIDUtil.LENIENT_CODEC.optionalFieldOf("id").forGetter(Entry::id),
                Codec.BOOL.optionalFieldOf("foe", false).forGetter(Entry::foe)
        ).apply(instance, Entry::new));

        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(16), Entry::name,
                ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Entry::id,
                ByteBufCodecs.BOOL, Entry::foe,
                Entry::new);

        public boolean matches(UUID uuid, String playerName) {
            return id.isPresent() ? id.get().equals(uuid) : name.equalsIgnoreCase(playerName);
        }
    }

    public static final Codec<GarrisonOrders> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Entry.CODEC.listOf().optionalFieldOf("players", List.of()).forGetter(GarrisonOrders::players),
            Codec.BOOL.optionalFieldOf("others_on_sight", false).forGetter(GarrisonOrders::othersOnSight)
    ).apply(instance, GarrisonOrders::new));

    public static final StreamCodec<ByteBuf, GarrisonOrders> STREAM_CODEC = StreamCodec.composite(
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_PLAYERS)), GarrisonOrders::players,
            ByteBufCodecs.BOOL, GarrisonOrders::othersOnSight,
            GarrisonOrders::new);

    /** What the orders say about this player, or null if they don't name them. */
    @Nullable
    public Entry find(Player player) {
        UUID uuid = player.getUUID();
        String name = player.getGameProfile().getName();
        for (Entry entry : players) {
            if (entry.matches(uuid, name)) return entry;
        }
        return null;
    }

    /** No names, and everyone shot only if they attack: the same as no orders. */
    public boolean isEmpty() {
        return players.isEmpty() && !othersOnSight;
    }

    public int friends() {
        return (int) players.stream().filter(entry -> !entry.foe()).count();
    }

    public int foes() {
        return (int) players.stream().filter(Entry::foe).count();
    }

    /** Whether these orders have a warden shoot someone on sight, which the server may not allow. */
    public boolean shootsOnSight() {
        return othersOnSight || foes() > 0;
    }

    /** Valid player names only, each once, and no more than {@link #MAX_PLAYERS}. */
    public GarrisonOrders sanitized() {
        List<Entry> kept = new ArrayList<>();
        Set<String> names = new HashSet<>();
        Set<UUID> ids = new HashSet<>();
        for (Entry entry : players) {
            String name = entry.name().trim();
            if (name.isEmpty() || !StringUtil.isValidPlayerName(name) || !names.add(name.toLowerCase(Locale.ROOT))) continue;
            if (entry.id().isPresent() && !ids.add(entry.id().get())) continue;
            kept.add(new Entry(name, entry.id(), entry.foe()));
            if (kept.size() == MAX_PLAYERS) break;
        }
        return new GarrisonOrders(kept, othersOnSight);
    }

    /** "2 friends, 1 foe, everyone else on sight". */
    public Component summary() {
        return summary(friends(), foes(), othersOnSight);
    }

    /** The same from the counts alone, as the warden syncs them for Jade and WTHIT. */
    public static Component summary(int friends, int foes, boolean othersOnSight) {
        List<Component> parts = new ArrayList<>();
        if (friends > 0) {
            parts.add(Component.translatable(friends == 1 ? "orders.fletcherstrestle.friend" : "orders.fletcherstrestle.friends", friends));
        }
        if (foes > 0) {
            parts.add(Component.translatable(foes == 1 ? "orders.fletcherstrestle.foe" : "orders.fletcherstrestle.foes", foes));
        }
        String others = parts.isEmpty() ? "orders.fletcherstrestle.everyone" : "orders.fletcherstrestle.everyone_else";
        parts.add(Component.translatable(others + (othersOnSight ? ".on_sight" : ".if_attacked")));
        return ComponentUtils.formatList(parts, Component.literal(", "));
    }
}
