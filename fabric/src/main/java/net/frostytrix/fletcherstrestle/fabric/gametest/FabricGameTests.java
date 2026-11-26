package net.frostytrix.fletcherstrestle.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.item.custom.ModularBowItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.levelgen.Heightmap;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.material.Materials;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.block.entity.SteamBoxBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluids;

import net.frostytrix.fletcherstrestle.component.BowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.ProjectileUtil;

import dev.emi.trinkets.api.TrinketsApi;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.loader.api.FabricLoader;
import net.frostytrix.fletcherstrestle.item.custom.CarriedQuiver;

import net.frostytrix.fletcherstrestle.block.entity.ArrowSlitBlockEntity;
import net.minecraft.world.level.ExplosionDamageCalculator;

import net.frostytrix.fletcherstrestle.enchantment.ModEnchantments;
import net.frostytrix.fletcherstrestle.item.custom.ModularQuiverItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;

import net.frostytrix.fletcherstrestle.component.ArrowAssembly;
import net.frostytrix.fletcherstrestle.entity.ArrowTraits;
import net.frostytrix.fletcherstrestle.entity.custom.ModularArrowEntity;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Husk;

import net.frostytrix.fletcherstrestle.material.ModMaterialRegistries;
import net.frostytrix.fletcherstrestle.trades.RandomModularArrowTrade;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import net.frostytrix.fletcherstrestle.item.custom.ModularCrossbowItem;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.enchantment.Enchantments;

import com.mojang.authlib.GameProfile;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/** The same checks as NeoForge's game tests, run on Fabric with ./gradlew :fabric:runGametest. */
public class FabricGameTests implements FabricGameTest {
    @GameTest(template = "fletcherstrestle:range_test")
    public void eaglesUseTheirOwnSpawnRule(GameTestHelper helper) {
        helper.assertTrue(SpawnPlacements.getPlacementType(ModEntities.EAGLE.get()) == SpawnPlacementTypes.NO_RESTRICTIONS,
                "eagles spawn with " + SpawnPlacements.getPlacementType(ModEntities.EAGLE.get()));
        helper.assertTrue(SpawnPlacements.getHeightmapType(ModEntities.EAGLE.get()) == Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                "eagles spawn on the " + SpawnPlacements.getHeightmapType(ModEntities.EAGLE.get()) + " heightmap");
        helper.succeed();
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void spawnedSkeletonCarriesModularBow(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        Skeleton skeleton = EntityType.SKELETON.spawn(helper.getLevel(), at, MobSpawnType.SPAWN_EGG);
        helper.assertTrue(skeleton != null, "the skeleton didn't spawn");
        helper.succeedWhen(() -> helper.assertTrue(skeleton.getMainHandItem().getItem() instanceof ModularBowItem,
                "the skeleton holds " + skeleton.getMainHandItem()));
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void fletcherChestsHoldFlax(GameTestHelper helper) {
        LootParams params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
                .create(LootContextParamSets.CHEST);
        List<ItemStack> loot = roll(helper, BuiltInLootTables.VILLAGE_FLETCHER, params, 40);
        helper.assertTrue(loot.stream().anyMatch(stack -> stack.is(ModItems.FLAX.get())), "40 fletcher chests held no flax");
        helper.succeed();
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void grassDropsFlaxSeeds(GameTestHelper helper) {
        LootParams params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
                .withParameter(LootContextParams.BLOCK_STATE, Blocks.SHORT_GRASS.defaultBlockState())
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                .create(LootContextParamSets.BLOCK);
        List<ItemStack> loot = roll(helper, Blocks.SHORT_GRASS.getLootTable(), params, 200);
        helper.assertTrue(loot.stream().anyMatch(stack -> stack.is(ModItems.FLAX_SEEDS.get())), "200 grass tufts dropped no flax seeds");
        helper.succeed();
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void parrotsDropTheirOwnFeathers(GameTestHelper helper) {
        Parrot parrot = helper.spawn(EntityType.PARROT, new BlockPos(3, 2, 3));
        parrot.setVariant(Parrot.Variant.BLUE);
        LootParams params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.THIS_ENTITY, parrot)
                .withParameter(LootContextParams.ORIGIN, parrot.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, helper.getLevel().damageSources().generic())
                .create(LootContextParamSets.ENTITY);
        List<ItemStack> loot = roll(helper, parrot.getLootTable(), params, 30);
        helper.assertTrue(loot.stream().anyMatch(stack -> stack.is(ModItems.BLUE_FEATHER.get())), "a blue parrot dropped no blue feathers");
        helper.assertTrue(loot.stream().noneMatch(stack -> stack.is(Items.FEATHER)), "a blue parrot dropped plain feathers");
        helper.succeed();
    }

    private static List<ItemStack> roll(GameTestHelper helper, ResourceKey<LootTable> key, LootParams params, int times) {
        LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
        List<ItemStack> loot = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            loot.addAll(table.getRandomItems(params));
        }
        return loot;
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void steamBoxTakesWaterAndRawLimbsFromPipes(GameTestHelper helper) {
        BlockPos at = new BlockPos(3, 2, 3);
        helper.setBlock(at, ModBlocks.STEAM_BOX.get());
        BlockPos pos = helper.absolutePos(at);
        var fluids = FluidStorage.SIDED.find(helper.getLevel(), pos, Direction.UP);
        var items = ItemStorage.SIDED.find(helper.getLevel(), pos, Direction.UP);
        helper.assertTrue(fluids != null && items != null, "the steam box offers no storage");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(fluids.insert(FluidVariant.of(Fluids.LAVA), FluidConstants.BUCKET, transaction) == 0, "the steam box took lava");
            helper.assertTrue(fluids.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, transaction) == FluidConstants.BUCKET,
                    "the steam box didn't take a bucket of water");
            helper.assertTrue(items.insert(ItemVariant.of(Items.STICK), 1, transaction) == 0, "the steam box took a stick");
            helper.assertTrue(items.insert(ItemVariant.of(ModItems.ROUGH_OAK_LIMB.get()), 1, transaction) == 1,
                    "the steam box didn't take a raw limb");
            transaction.commit();
        }
        SteamBoxBlockEntity box = (SteamBoxBlockEntity) helper.getBlockEntity(at);
        helper.assertTrue(box.getFluidTank().getFluidAmount() == 1000, "the tank holds " + box.getFluidTank().getFluidAmount() + " mB");
        try (Transaction transaction = Transaction.openOuter()) {
            fluids.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, transaction);
            // Not committed: the tank goes back to one bucket.
        }
        helper.assertTrue(box.getFluidTank().getFluidAmount() == 1000, "an aborted fill left " + box.getFluidTank().getFluidAmount() + " mB");
        helper.succeed();
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void modularWeaponsCountAsBowsAndCrossbows(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        zombie.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MODULAR_BOW.get()));
        helper.assertTrue(zombie.isHolding(Items.BOW), "a modular bow doesn't count as holding a bow");
        helper.assertTrue(ProjectileUtil.getWeaponHoldingHand(zombie, Items.BOW) == InteractionHand.MAIN_HAND,
                "the modular bow isn't the hand holding the bow");
        zombie.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MODULAR_CROSSBOW.get()));
        helper.assertTrue(zombie.isHolding(Items.CROSSBOW), "a modular crossbow doesn't count as holding a crossbow");
        helper.assertFalse(zombie.isHolding(Items.BOW), "a modular crossbow counts as a bow");
        helper.succeed();
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void riserSetsDurability(GameTestHelper helper) {
        ItemStack bow = new ItemStack(ModItems.MODULAR_BOW.get());
        bow.set(ModDataComponents.BOW_ASSEMBLY.get(), new BowAssembly("oak", "iron", "flax", 1.0f));
        helper.assertTrue(bow.getMaxDamage() == 750, "an iron-riser bow has " + bow.getMaxDamage() + " durability");
        helper.succeed();
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void quiverWornInTrinketsIsCarried(GameTestHelper helper) {
        if (!FabricLoader.getInstance().isModLoaded("trinkets")) {
            helper.succeed(); // nothing to test without Trinkets (the bare production run)
            return;
        }
        FakePlayer player = FakePlayer.get(helper.getLevel());
        var slots = TrinketsApi.getTrinketComponent(player).orElseThrow().getInventory();
        helper.assertTrue(slots.containsKey("chest") && slots.get("chest").containsKey("back"), "players have no back slot: " + slots.keySet());
        slots.get("chest").get("back").setItem(0, new ItemStack(ModItems.LEATHER_QUIVER.get()));
        CarriedQuiver carried = CarriedQuiver.first(player);
        helper.assertTrue(carried != null && carried.worn(), "the worn quiver isn't the one the archer reaches for: " + carried);
        helper.succeed();
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void disguisedArrowSlitResistsExplosionsLikeItsDisguise(GameTestHelper helper) {
        BlockPos tough = new BlockPos(5, 2, 3);
        helper.setBlock(tough, ModBlocks.ARROW_SLIT.get());
        ((ArrowSlitBlockEntity) helper.getBlockEntity(tough)).setMimic(Blocks.OBSIDIAN.defaultBlockState());
        BlockPos toughPos = helper.absolutePos(tough);
        float resistance = new ExplosionDamageCalculator().getBlockExplosionResistance(null, helper.getLevel(), toughPos,
                helper.getLevel().getBlockState(toughPos), helper.getLevel().getFluidState(toughPos)).orElse(0f);
        helper.assertTrue(resistance == Blocks.OBSIDIAN.getExplosionResistance(), "an obsidian slit resists explosions like " + resistance);
        helper.succeed();
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void gatheringQuiverTakesAStuckArrow(GameTestHelper helper) {
        FakePlayer player = FakePlayer.get(helper.getLevel());
        player.moveTo(helper.absoluteVec(new Vec3(3.5, 2, 3.5)));
        ItemStack quiver = new ItemStack(ModItems.LEATHER_QUIVER.get());
        quiver.enchant(helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(ModEnchantments.GATHERING), 1);
        player.getInventory().setItem(9, quiver);

        Arrow arrow = new Arrow(helper.getLevel(), player.getX(), player.getY(), player.getZ(),
                new ItemStack(Items.ARROW), null);
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        arrow.inGround = true;
        helper.getLevel().addFreshEntity(arrow);
        arrow.playerTouch(player);

        int held = ModularQuiverItem.getQuiverContents(player.getInventory().getItem(9)).stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(held == 1, "the Gathering quiver holds " + held + " arrows");
        helper.assertTrue(player.getInventory().countItem(Items.ARROW) == 0, "the arrow went to the inventory");
        helper.succeed();
    }

    /** Its own batch: the storm would rain on every test running beside it. */
    @GameTest(template = "fletcherstrestle:range_test", batch = "thunder")
    public void conductiveHitCallsLightning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.setWeatherParameters(0, 600, true, true);
        level.setRainLevel(1.0F);
        level.setThunderLevel(1.0F);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, 2, 9.5));
        ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
        ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly("flint", "oak", "feather"));
        Vec3 from = helper.absoluteVec(new Vec3(3.5, 3.0, 5.5));
        ModularArrowEntity arrow = new ModularArrowEntity(level, from.x, from.y, from.z, ammo, null);
        Services.PLATFORM.persistentData(arrow).putBoolean(ArrowTraits.CONDUCTIVE, true);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0.0, 0.0, 2.0);
        level.addFreshEntity(arrow);
        float full = husk.getHealth();
        helper.runAfterDelay(ArrowTraits.STRIKE_DELAY + 10, () -> {
            level.setWeatherParameters(6000, 0, false, false);
            level.setRainLevel(0.0F);
            level.setThunderLevel(0.0F);
            // a flint arrow at 2 blocks a tick does 4 and a strike 5, both less the husk's 2 armour
            float dealt = full - husk.getHealth();
            helper.assertTrue(dealt > 8.0F && dealt < 9.5F, "the arrow and its lightning did " + dealt
                    + " damage, not 4 + 5 less armour");
            helper.succeed();
        });
    }

    /** Power on the bow adds to a modular arrow's damage (Minecraft only counts it for #minecraft:arrows). */
    @GameTest(template = "fletcherstrestle:range_test")
    public void powerAddsToModularArrows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack powered = new ItemStack(ModItems.MODULAR_BOW.get());
        powered.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.POWER), 5);
        Husk plainTarget = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(1.5, 2, 9.5));
        Husk poweredTarget = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(5.5, 2, 9.5));
        shootFrom(helper, 1.5, new ItemStack(ModItems.MODULAR_BOW.get()));
        shootFrom(helper, 5.5, powered);
        float full = plainTarget.getHealth();
        helper.runAfterDelay(5, () -> {
            // at about 2 blocks a tick a flint arrow does 2 x 2 = 4, and Power V adds 2.5 to the 2: 9, less armour
            float plain = full - plainTarget.getHealth();
            float power = full - poweredTarget.getHealth();
            helper.assertTrue(plain > 3.5F && plain < 4.5F, "an arrow from a plain bow did " + plain + ", not 4");
            helper.assertTrue(power > 8.5F && power < 9.5F, "an arrow from a Power V bow did " + power + ", not 9");
            helper.succeed();
        });
    }

    private static void shootFrom(GameTestHelper helper, double x, ItemStack bow) {
        ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
        ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly("flint", "oak", "feather"));
        Vec3 from = helper.absoluteVec(new Vec3(x, 3.0, 5.5));
        ModularArrowEntity arrow = new ModularArrowEntity(helper.getLevel(), from.x, from.y, from.z, ammo, bow);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0.0, 0.0, 2.0);
        helper.getLevel().addFreshEntity(arrow);
    }

    /** A mob that walks onto the spot an arrow starts its next tick from: the arrow begins inside its hitbox. */
    @GameTest(template = "fletcherstrestle:range_test")
    public void arrowStartingInsideMobHits(GameTestHelper helper) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, 2, 9.5));
        ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
        ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly("flint", "oak", "feather"));
        Vec3 from = helper.absoluteVec(new Vec3(3.5, 3.0, 9.3));
        ModularArrowEntity arrow = new ModularArrowEntity(helper.getLevel(), from.x, from.y, from.z, ammo, null);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0.0, 0.0, 2.0);
        helper.getLevel().addFreshEntity(arrow);
        float full = husk.getHealth();
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(husk.getHealth() < full, "the arrow flew out of the husk without hitting it");
            helper.succeed();
        });
    }

    /** A shaft falls at its listed multiple of an arrow's gravity, and an arrow with no gravity flies level. */
    @GameTest(template = "fletcherstrestle:range_test")
    public void shaftGravityMatchesItsStat(GameTestHelper helper) {
        ModularArrowEntity spruce = levelArrow(helper, "spruce", 1.5);
        ModularArrowEntity birch = levelArrow(helper, "birch", 5.5);
        birch.setNoGravity(true);
        double gravity = 0.05 * Materials.arrowShaft("spruce").stats().gravityMultiplier();
        helper.runAfterDelay(2, () -> {
            double before = spruce.getDeltaMovement().y;
            helper.runAfterDelay(1, () -> {
                // a flying arrow keeps 99% of its speed each tick, then gravity pulls it down
                double fell = 0.99 * before - spruce.getDeltaMovement().y;
                helper.assertTrue(Math.abs(fell - gravity) < 1.0E-4,
                        "a spruce arrow fell " + fell + " a tick, not " + gravity);
                helper.assertTrue(birch.getDeltaMovement().y == 0.0,
                        "a birch arrow with no gravity moves " + birch.getDeltaMovement().y + " a tick up or down");
                helper.succeed();
            });
        });
    }

    /**
     * A jungle shaft comes off a wall at its retention of the speed it hit with and keeps flying. It used to be left
     * stuck in the wall, and dropped out of it at a fifth of that speed or less on the next tick.
     */
    @GameTest(template = "fletcherstrestle:range_test")
    public void jungleArrowBouncesOffWall(GameTestHelper helper) {
        List<ModularArrowEntity> arrows = new ArrayList<>();
        for (int x = 0; x < 7; x++) {
            helper.setBlock(new BlockPos(x, 2 + 1, 8), Blocks.STONE);
            ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
            ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly("flint", "jungle", "feather"));
            Vec3 from = helper.absoluteVec(new Vec3(x + 0.5, 2 + 1.5, 5.5));
            ModularArrowEntity arrow = new ModularArrowEntity(helper.getLevel(), from.x, from.y, from.z, ammo, null);
            arrow.setNoGravity(true);
            arrow.setDeltaMovement(0.0, 0.0, 2.0);
            helper.getLevel().addFreshEntity(arrow);
            arrows.add(arrow);
        }
        // the arrows reach the wall on their second tick, and the shaft bounces 85% of the time; two ticks
        // later a bounced one is back about 4 blocks from the wall, well inside the structure
        helper.runAfterDelay(4, () -> {
            int bounced = 0;
            for (ModularArrowEntity arrow : arrows) {
                if (arrow.getBounceCount() == 0) continue;
                bounced++;
                double back = -arrow.getDeltaMovement().z;
                helper.assertTrue(back > 0.3 && !arrow.isInGroundPublic(),
                        "a bounced arrow moves " + back + " blocks a tick away from the wall");
            }
            helper.assertTrue(bounced > 0, "no arrow bounced");
            helper.succeed();
        });
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void arrowTradeNeverSellsBlackHole(GameTestHelper helper) {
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
    @GameTest(template = "fletcherstrestle:range_test")
    public void savedBlackHoleOfferIsRerolled(GameTestHelper helper) {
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

    @GameTest(template = "fletcherstrestle:range_test")
    public void crossbowReloadFollowsWoodAndTuning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = reloadTester(level);
        ModularCrossbowItem item = (ModularCrossbowItem) ModItems.MODULAR_CROSSBOW.get();
        reload(helper, item, player, crossbow("oak", 1.0f), 25);
        reload(helper, item, player, crossbow("oak", 0.5f), 50);
        reload(helper, item, player, crossbow("birch", 1.0f), 13);
        reload(helper, item, player, crossbow("dark_oak", 1.0f), 44);
        ItemStack quickCharge = crossbow("oak", 1.0f);
        quickCharge.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.QUICK_CHARGE), 3);
        reload(helper, item, player, quickCharge, 10);
        // a pillager's AI lets go at vanilla's charge time, so it keeps that
        Pillager pillager = new Pillager(EntityType.PILLAGER, level);
        int mob = item.requiredChargeTicks(crossbow("oak", 0.5f), pillager);
        helper.assertTrue(mob == 25, "a pillager's crossbow needs " + mob + " ticks, not vanilla's 25");
        helper.succeed();
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void crossbowLoadsAtItsOwnReload(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = reloadTester(level);
        player.getInventory().add(new ItemStack(Items.ARROW, 64));
        ModularCrossbowItem item = (ModularCrossbowItem) ModItems.MODULAR_CROSSBOW.get();

        ItemStack quick = crossbow("birch", 1.0f);
        item.releaseUsing(quick, level, player, item.getUseDuration(quick, player) - 14);
        helper.assertTrue(CrossbowItem.isCharged(quick), "a birch crossbow at 100% didn't load after 14 ticks");

        ItemStack slow = crossbow("oak", 0.5f);
        item.releaseUsing(slow, level, player, item.getUseDuration(slow, player) - 30);
        helper.assertFalse(CrossbowItem.isCharged(slow), "an oak crossbow at 50% loaded after 30 ticks");
        item.releaseUsing(slow, level, player, item.getUseDuration(slow, player) - 50);
        helper.assertTrue(CrossbowItem.isCharged(slow), "an oak crossbow at 50% didn't load after 50 ticks");
        helper.succeed();
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void givenBayonetCrossbowStabs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "bayonet_test"));
        checkGivenBayonet(helper, level, player);
    }

    /** A fake player of its own: the default one is shared with the other tests, inventory and all. */
    private static FakePlayer reloadTester(ServerLevel level) {
        return FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "reload_test"));
    }

    private static ItemStack crossbow(String limb, float tuning) {
        ItemStack stack = new ItemStack(ModItems.MODULAR_CROSSBOW.get());
        stack.set(ModDataComponents.BOW_ASSEMBLY.get(), new BowAssembly(limb, "wood", "flax", tuning));
        return stack;
    }

    private static void reload(GameTestHelper helper, ModularCrossbowItem item, Player player, ItemStack stack, int expected) {
        int ticks = item.requiredChargeTicks(stack, player);
        helper.assertTrue(ticks == expected,
                stack.get(ModDataComponents.BOW_ASSEMBLY.get()) + " reloads in " + ticks + " ticks, not " + expected);
    }

    /** {@code /ft give crossbow oak wood flax bayonet}: the crossbow it gives adds the bayonet's 4 attack damage. */
    private static void checkGivenBayonet(GameTestHelper helper, ServerLevel level, Player player) {
        level.getServer().getCommands().performPrefixedCommand(
                player.createCommandSourceStack().withPermission(2).withSuppressedOutput(), "ft give crossbow oak wood flax bayonet");
        ItemStack given = ItemStack.EMPTY;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.MODULAR_CROSSBOW.get())) given = stack;
        }
        helper.assertFalse(given.isEmpty(), "/ft give crossbow ... bayonet gave no crossbow");
        double damage = given.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().stream()
                .filter(entry -> entry.attribute().is(Attributes.ATTACK_DAMAGE))
                .mapToDouble(entry -> entry.modifier().amount()).sum();
        helper.assertTrue(damage == 4.0, "a crossbow given with a bayonet adds " + damage + " attack damage, not the bayonet's 4");
        helper.succeed();
    }

    /** A flint arrow with the given shaft, flying level down the range at a block a tick. */
    private static ModularArrowEntity levelArrow(GameTestHelper helper, String shaft, double x) {
        ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
        ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly("flint", shaft, "feather"));
        Vec3 from = helper.absoluteVec(new Vec3(x, 4.0, 1.5));
        ModularArrowEntity arrow = new ModularArrowEntity(helper.getLevel(), from.x, from.y, from.z, ammo, null);
        arrow.setDeltaMovement(0.0, 0.0, 1.0);
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }
}
