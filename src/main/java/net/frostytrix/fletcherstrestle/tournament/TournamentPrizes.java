package net.frostytrix.fletcherstrestle.tournament;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Which in-game day each archer last took a tournament prize, so a medal pays
 * out once a day however many rounds they shoot. Kept with the overworld's data.
 */
public class TournamentPrizes extends SavedData {

    private static final String NAME = FletcherTrestle.MOD_ID + "_tournament_prizes";
    private final Map<UUID, Long> lastPrize = new HashMap<>();

    public static TournamentPrizes get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(TournamentPrizes::new, TournamentPrizes::load, null), NAME);
    }

    /** Takes today's prize for an archer: false if they've already had one today. */
    public boolean claim(UUID archer, long day) {
        Long last = lastPrize.get(archer);
        if (last != null && last == day) {
            return false;
        }
        lastPrize.put(archer, day);
        setDirty();
        return true;
    }

    /** Whether an archer has had today's prize, without taking it. */
    public boolean claimed(UUID archer, long day) {
        Long last = lastPrize.get(archer);
        return last != null && last == day;
    }

    private static TournamentPrizes load(CompoundTag tag, HolderLookup.Provider registries) {
        TournamentPrizes prizes = new TournamentPrizes();
        for (String key : tag.getAllKeys()) {
            prizes.lastPrize.put(UUID.fromString(key), tag.getLong(key));
        }
        return prizes;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        lastPrize.forEach((id, day) -> tag.putLong(id.toString(), day));
        return tag;
    }
}
