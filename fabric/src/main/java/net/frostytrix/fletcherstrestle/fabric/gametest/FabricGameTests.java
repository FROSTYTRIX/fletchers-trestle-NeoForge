package net.frostytrix.fletcherstrestle.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.item.custom.ModularBowItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.level.levelgen.Heightmap;
import net.frostytrix.fletcherstrestle.item.ModItems;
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

import java.util.ArrayList;
import java.util.List;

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
}
