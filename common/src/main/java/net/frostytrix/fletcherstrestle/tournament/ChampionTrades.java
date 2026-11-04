package net.frostytrix.fletcherstrestle.tournament;

import net.frostytrix.fletcherstrestle.platform.Services;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.trades.RandomModularBowTrade;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.List;

/**
 * What a Fletcher sets aside once the village has a tournament champion: the
 * finest weapons it deals in, tuned close to perfect and enchanted. Added once
 * per Fletcher, the first time someone wins gold at a Range Post nearby.
 */
public final class ChampionTrades {
    private ChampionTrades() {
    }

    private static final String GIVEN = FletcherTrestle.MOD_ID + ".champion_trades";

    private static final List<VillagerTrades.ItemListing> OFFERS = List.of(
            new RandomModularBowTrade(ModItems.MODULAR_BOW, 16, 2, 30, true, 0.9f, 1.0f),
            new RandomModularBowTrade(ModItems.MODULAR_CROSSBOW, 18, 2, 30, true, 0.9f, 1.0f));

    /** Adds the champion's offers to a Fletcher that doesn't have them yet; true if it didn't. */
    public static boolean offer(Villager fletcher) {
        if (Services.PLATFORM.persistentData(fletcher).getBoolean(GIVEN)) {
            return false;
        }
        for (VillagerTrades.ItemListing listing : OFFERS) {
            MerchantOffer offer = listing.getOffer(fletcher, fletcher.getRandom());
            if (offer != null) {
                fletcher.getOffers().add(offer);
            }
        }
        Services.PLATFORM.persistentData(fletcher).putBoolean(GIVEN, true);
        return true;
    }
}
