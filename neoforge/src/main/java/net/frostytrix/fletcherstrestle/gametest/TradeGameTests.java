package net.frostytrix.fletcherstrestle.gametest;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.component.ArrowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.material.ModMaterialRegistries;
import net.frostytrix.fletcherstrestle.trades.RandomModularArrowTrade;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

/** The Fletcher's arrow trade never sells a part tagged #fletcherstrestle:never_random (the black hole head). */
@GameTestHolder(FletcherTrestle.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TradeGameTests {
    private TradeGameTests() {
    }

    @GameTest(template = "range_test")
    public static void arrowTradeNeverSellsBlackHole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager fletcher = new Villager(EntityType.VILLAGER, level);
        RandomModularArrowTrade trade = new RandomModularArrowTrade(1, 12, 12, 1);
        RandomSource random = RandomSource.create(42);
        Set<String> heads = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            MerchantOffer offer = trade.getOffer(fletcher, random);
            helper.assertTrue(offer != null, "the arrow trade gave no offer");
            heads.add(offer.getResult().get(ModDataComponents.ARROW_ASSEMBLY.get()).head());
        }
        helper.assertFalse(heads.contains("black_hole"), "the fletcher sells black hole arrows");
        int expected = level.registryAccess().registryOrThrow(ModMaterialRegistries.ARROW_HEAD).size() - 1;
        helper.assertTrue(heads.size() == expected, "2000 trades rolled " + heads.size() + " heads, not " + expected + ": " + heads);
        helper.succeed();
    }

    /** A fletcher saved by an older version loses its black hole offer; a new one keeps an offer given on purpose. */
    @GameTest(template = "range_test")
    public static void savedBlackHoleOfferIsRerolled(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // saved without the "checked" flag, as an older version saved it, then loaded the way a chunk loads it
        CompoundTag saved = new CompoundTag();
        fletcherSelling(helper, "black_hole").save(saved);
        Villager loaded = (Villager) EntityType.create(saved, level).orElseThrow();
        level.addLegacyChunkEntities(Stream.<Entity>of(loaded));
        ArrowAssembly after = loaded.getOffers().get(0).getResult().get(ModDataComponents.ARROW_ASSEMBLY.get());
        helper.assertFalse("black_hole".equals(after.head()), "the loaded fletcher still sells black hole arrows");
        helper.assertTrue(after.shaft().equals("oak") && after.fletching().equals("feather"),
                "the re-roll changed more than the head: " + after);
        helper.assertTrue(loaded.getOffers().get(0).getResult().getCount() == 12, "the offer lost its count");

        Villager fresh = fletcherSelling(helper, "black_hole");
        level.addFreshEntity(fresh);
        ArrowAssembly kept = fresh.getOffers().get(0).getResult().get(ModDataComponents.ARROW_ASSEMBLY.get());
        helper.assertTrue("black_hole".equals(kept.head()), "a new villager's own offer was changed: " + kept);

        loaded.discard();
        fresh.discard();
        helper.succeed();
    }

    private static Villager fletcherSelling(GameTestHelper helper, String head) {
        Villager villager = new Villager(EntityType.VILLAGER, helper.getLevel());
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FLETCHER));
        ItemStack arrows = new ItemStack(ModItems.MODULAR_ARROW.get(), 12);
        arrows.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly(head, "oak", "feather"));
        MerchantOffers offers = new MerchantOffers();
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 1), arrows, 12, 1, 0.05f));
        villager.setOffers(offers);
        Vec3 at = helper.absoluteVec(new Vec3(3.5, 2, 3.5));
        villager.moveTo(at.x, at.y, at.z, 0, 0);
        villager.setNoAi(true);
        return villager;
    }
}
