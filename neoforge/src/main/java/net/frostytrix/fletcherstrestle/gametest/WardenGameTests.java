package net.frostytrix.fletcherstrestle.gametest;

import com.mojang.authlib.GameProfile;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.block.custom.WardenStatueBlock;
import net.frostytrix.fletcherstrestle.block.entity.WardenStatueBlockEntity;
import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.component.GarrisonOrders;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.component.WardenData;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.frostytrix.fletcherstrestle.garrison.KnownPlayers;
import net.frostytrix.fletcherstrestle.garrison.WardenPose;
import net.frostytrix.fletcherstrestle.garrison.WardenStatues;
import net.frostytrix.fletcherstrestle.garrison.WardenTargeting;
import net.frostytrix.fletcherstrestle.garrison.WardenWinding;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.item.custom.GarrisonOrdersItem;
import net.frostytrix.fletcherstrestle.network.WindingPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Bolt Wardens: building one, statues, winding, running down, which players they shoot, and their orders. */
@GameTestHolder(FletcherTrestle.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WardenGameTests {
    private WardenGameTests() {
    }

    private static final int GROUND = 2;
    /** Where the bottom log of the T goes, and so the statue's lower half. */
    private static final BlockPos STEM = new BlockPos(3, GROUND, 3);

    /** Stripped oak round a gold block, then a carved pumpkin on top, facing south. */
    private static void build(GameTestHelper helper, Block core) {
        t(helper, core);
        helper.setBlock(STEM.above(2), Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.SOUTH));
    }

    /** The T alone, waiting for its pumpkin. */
    private static void t(GameTestHelper helper, Block core) {
        BlockState arm = Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        helper.setBlock(STEM, Blocks.STRIPPED_OAK_LOG);
        helper.setBlock(STEM.above(), core);
        helper.setBlock(STEM.above().east(), arm);
        helper.setBlock(STEM.above().west(), arm);
    }

    private static WardenStatueBlockEntity statue(GameTestHelper helper, BlockPos pos) {
        BlockEntity entity = helper.getBlockEntity(pos);
        if (entity instanceof WardenStatueBlockEntity statue) return statue;
        throw new GameTestAssertException("no statue at " + pos);
    }

    private static WardenData oak(float health) {
        return new WardenData("oak", Optional.of(ResourceLocation.withDefaultNamespace("stripped_oak_log")), health,
                Optional.empty(), "");
    }

    /**
     * A real (not fake) player who never logs in, so nothing gets sent to them.
     * Changing their game mode would tell everyone, so creative is a flag here.
     */
    private static final class Bystander extends ServerPlayer {
        boolean creative;

        Bystander(ServerLevel level, String name) {
            super(level.getServer(), level, new GameProfile(UUID.randomUUID(), name), ClientInformation.createDefault());
        }

        @Override
        public boolean isCreative() {
            return creative;
        }
    }

    private static Bystander player(GameTestHelper helper, String name, Vec3 at) {
        Bystander player = new Bystander(helper.getLevel(), name);
        Vec3 pos = helper.absoluteVec(at);
        // Not moveTo: a server player's resets its connection, and this one has none.
        player.setPos(pos.x, pos.y, pos.z);
        return player;
    }

    @GameTest(template = "range_test")
    public static void pumpkinBuildsAStatue(GameTestHelper helper) {
        build(helper, Blocks.GOLD_BLOCK);
        BlockState lower = helper.getBlockState(STEM);
        helper.assertTrue(lower.is(ModBlocks.WARDEN_STATUE.get()) && WardenStatueBlock.isLower(lower),
                "no statue where the bottom log was");
        helper.assertTrue(lower.getValue(WardenStatueBlock.POSE) == WardenPose.ATTENTION, "a new statue isn't standing to attention");
        helper.assertTrue(lower.getValue(WardenStatueBlock.FACING) == Direction.SOUTH, "the statue doesn't face the pumpkin's way");
        helper.assertBlockPresent(ModBlocks.WARDEN_STATUE.get(), STEM.above());
        helper.assertBlockPresent(Blocks.AIR, STEM.above(2));
        helper.assertBlockPresent(Blocks.AIR, STEM.above().east());
        helper.assertBlockPresent(Blocks.AIR, STEM.above().west());
        WardenStatueBlockEntity statue = statue(helper, STEM);
        helper.assertTrue("oak".equals(statue.getWood()), "the statue isn't oak: " + statue.getWood());
        helper.assertTrue(statue.getOwner() == null, "nobody placed the pumpkin, yet the statue has an owner");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(IronGolem.class,
                new AABB(helper.absolutePos(STEM)).inflate(4)).isEmpty(), "an iron golem came of it");
        helper.succeed();
    }

    /** A dispenser facing the top of a T places its pumpkin there, and the statue belongs to nobody. */
    @GameTest(template = "range_test")
    public static void dispenserFinishesAStatue(GameTestHelper helper) {
        t(helper, Blocks.GOLD_BLOCK);
        BlockPos dispenser = STEM.above(2).north();
        helper.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.SOUTH));
        if (!(helper.getBlockEntity(dispenser) instanceof DispenserBlockEntity box)) {
            throw new GameTestAssertException("no dispenser");
        }
        box.setItem(0, new ItemStack(Items.CARVED_PUMPKIN));
        helper.setBlock(dispenser.north(), Blocks.REDSTONE_BLOCK);
        helper.succeedWhen(() -> {
            BlockState lower = helper.getBlockState(STEM);
            helper.assertTrue(lower.is(ModBlocks.WARDEN_STATUE.get()) && WardenStatueBlock.isLower(lower),
                    "the dispensed pumpkin didn't make a statue");
            helper.assertBlockPresent(Blocks.AIR, STEM.above(2));
            helper.assertTrue(box.isEmpty(), "the dispenser still has its pumpkin");
            helper.assertTrue(statue(helper, STEM).getOwner() == null, "a dispensed statue has an owner");
        });
    }

    /** A warden saved before springs existed loads fully wound. */
    @GameTest(template = "range_test")
    public static void oldWardensLoadWound(GameTestHelper helper) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "fletcherstrestle:garrison_golem");
        tag.putString("Wood", "oak");
        Entity entity = EntityType.loadEntityRecursive(tag, helper.getLevel(), loaded -> loaded);
        helper.assertTrue(entity instanceof GarrisonGolemEntity golem && golem.getSpring() == GarrisonGolemEntity.FULL_SPRING
                && !golem.isRunDown(), "an old warden didn't load fully wound");
        helper.succeed();
    }

    @GameTest(template = "range_test")
    public static void noGoldNoWarden(GameTestHelper helper) {
        build(helper, Blocks.IRON_BLOCK);
        helper.assertBlockPresent(Blocks.CARVED_PUMPKIN, STEM.above(2));
        helper.assertBlockPresent(Blocks.STRIPPED_OAK_LOG, STEM);
        helper.succeed();
    }

    /** Breaking either half drops one statue that keeps the warden, its name and its pose. */
    @GameTest(template = "range_test")
    public static void statueDropsWithItsWarden(GameTestHelper helper) {
        build(helper, Blocks.GOLD_BLOCK);
        ServerLevel level = helper.getLevel();
        WardenStatueBlockEntity statue = statue(helper, STEM);
        statue.setData(oak(17.0f));
        statue.setCustomName(Component.literal("Sentry"));
        BlockPos base = helper.absolutePos(STEM);
        level.setBlock(base, level.getBlockState(base).setValue(WardenStatueBlock.POSE, WardenPose.SALUTE), Block.UPDATE_ALL);
        helper.assertTrue(helper.getBlockState(STEM.above()).getValue(WardenStatueBlock.POSE) == WardenPose.SALUTE,
                "the top half didn't follow the pose");

        level.destroyBlock(base.above(), true);
        helper.assertBlockPresent(Blocks.AIR, STEM);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(2));
        helper.assertTrue(drops.size() == 1, "expected one statue, got " + drops.size() + " drops");
        ItemStack stack = drops.get(0).getItem();
        helper.assertTrue(stack.is(ModItems.WARDEN_STATUE.get()), "dropped " + stack);
        WardenData data = stack.get(ModDataComponents.WARDEN.get());
        helper.assertTrue(data != null && data.health() == 17.0f, "the item lost the warden's health: " + data);
        helper.assertTrue("Sentry".equals(stack.getHoverName().getString()), "the item lost the name");
        BlockItemStateProperties state = stack.get(DataComponents.BLOCK_STATE);
        helper.assertTrue(state != null && "salute".equals(state.properties().get("pose")), "the item lost the pose: " + state);
        helper.succeed();
    }

    @GameTest(template = "range_test")
    public static void planksPatchUpAStatue(GameTestHelper helper) {
        build(helper, Blocks.GOLD_BLOCK);
        WardenStatueBlockEntity statue = statue(helper, STEM);
        statue.setData(oak(20.0f));
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "carpenter"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPRUCE_PLANKS, 4));
        helper.useBlock(STEM.above(), player);
        helper.assertTrue(statue.getHealth() == 20.0f + GarrisonGolemEntity.REPAIR_AMOUNT, "planks didn't patch it: " + statue.getHealth());
        helper.assertTrue(player.getMainHandItem().getCount() == 3, "the plank wasn't used up");
        helper.succeed();
    }

    @GameTest(template = "range_test")
    public static void sneakingChangesThePose(GameTestHelper helper) {
        build(helper, Blocks.GOLD_BLOCK);
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "sculptor"));
        player.setShiftKeyDown(true);
        helper.useBlock(STEM.above(), player);
        helper.assertTrue(helper.getBlockState(STEM).getValue(WardenStatueBlock.POSE) == WardenPose.SALUTE, "the pose didn't change");
        helper.assertTrue(helper.getBlockState(STEM.above()).getValue(WardenStatueBlock.POSE) == WardenPose.SALUTE,
                "the top half kept the old pose");
        helper.succeed();
    }

    /** A woken warden keeps the statue's cracks; once its spring runs out it turns back into a statue, slumped. */
    @GameTest(template = "range_test", timeoutTicks = 240)
    public static void runsDownIntoAStatue(GameTestHelper helper) {
        build(helper, Blocks.GOLD_BLOCK);
        statue(helper, STEM).setData(oak(30.0f));
        GarrisonGolemEntity golem = WardenStatues.wake(helper.getLevel(), helper.absolutePos(STEM), 0.5f, null);
        helper.assertTrue(golem != null, "the statue didn't wake");
        helper.assertBlockPresent(Blocks.AIR, STEM);
        helper.assertBlockPresent(Blocks.AIR, STEM.above());
        helper.assertTrue(golem.getHealth() == 30.0f, "the warden lost the statue's cracks: " + golem.getHealth());
        helper.assertTrue(Math.abs(golem.getSpring() - 0.5f) < 1.0e-4f, "wound to " + golem.getSpring());

        golem.setSpring(1.0e-6f);
        helper.succeedWhen(() -> {
            helper.assertFalse(golem.isAlive(), "the warden is still about");
            for (BlockPos pos : BlockPos.betweenClosed(STEM.offset(-3, 0, -3), STEM.offset(3, 1, 3))) {
                BlockState state = helper.getBlockState(pos);
                if (state.is(ModBlocks.WARDEN_STATUE.get()) && WardenStatueBlock.isLower(state)) {
                    helper.assertTrue(state.getValue(WardenStatueBlock.POSE) == WardenPose.RUN_DOWN, "it froze in " + state);
                    helper.assertTrue(statue(helper, pos.immutable()).getHealth() == 30.0f, "the statue lost the cracks");
                    return;
                }
            }
            throw new GameTestAssertException("no statue where the warden ran down");
        });
    }

    /** The server only believes as much winding as the time the screen was open allows. */
    @GameTest(template = "range_test", timeoutTicks = 100)
    public static void windingIsCheckedByTheServer(GameTestHelper helper) {
        build(helper, Blocks.GOLD_BLOCK);
        ServerLevel level = helper.getLevel();
        FakePlayer winder = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "winder"));
        Vec3 at = helper.absoluteVec(new Vec3(3.5, GROUND, 5.5));
        winder.moveTo(at.x, at.y, at.z);
        level.addNewPlayer(winder);
        WardenWinding.begin(winder, statue(helper, STEM));
        helper.runAfterDelay(40, () -> {
            // Two seconds in, the client claims a full wind with ten great checks.
            WardenWinding.receive(winder, new WindingPacket(WindingPacket.FINISH, 1.0f, 0.25f, 10));
            List<GarrisonGolemEntity> golems = level.getEntitiesOfClass(GarrisonGolemEntity.class,
                    new AABB(helper.absolutePos(STEM)).inflate(3));
            helper.assertTrue(golems.size() == 1, "the statue didn't wake");
            // At most 45 ticks of winding with 10% slack (0.35) and two checks' overwind (0.1).
            float spring = golems.get(0).getSpring();
            helper.assertTrue(spring > 0.3f && spring < 0.5f, "the server believed the client: " + spring);
            helper.assertTrue(golems.get(0).getOwner() == null, "a fake player claimed the warden");
            helper.succeed();
        });
    }

    /**
     * Like a dog: it goes for a player who hurts its owner or itself, never for its
     * owner or their teammates, nor for whoever its owner attacks, nor for anyone in
     * creative, nor at all with pvp off.
     */
    @GameTest(template = "range_test")
    public static void wardenPicksItsFights(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        boolean pvp = server.isPvpAllowed();
        Scoreboard board = level.getScoreboard();
        PlayerTeam team = board.addPlayerTeam("warden_test_" + UUID.randomUUID().toString().substring(0, 8));
        server.setPvpAllowed(true);
        try {
            GarrisonGolemEntity golem = helper.spawn(ModEntities.GARRISON_GOLEM.get(), new Vec3(3.5, GROUND, 3.5));
            Bystander owner = player(helper, "owner", new Vec3(3.5, GROUND, 6.5));
            Bystander stranger = player(helper, "stranger", new Vec3(3.5, GROUND, 9.5));
            Bystander passerby = player(helper, "passerby", new Vec3(5.5, GROUND, 9.5));
            Bystander teammate = player(helper, "teammate", new Vec3(1.5, GROUND, 9.5));
            golem.setOwner(owner);

            helper.assertFalse(WardenTargeting.shouldShoot(golem, stranger), "it shot a stranger who did nothing");
            WardenTargeting.onPlayerHurt(owner, level.damageSources().playerAttack(stranger));
            helper.assertTrue(WardenTargeting.shouldShoot(golem, stranger), "it let its owner's attacker be");

            WardenTargeting.onPlayerHurt(passerby, level.damageSources().playerAttack(owner));
            helper.assertFalse(WardenTargeting.shouldShoot(golem, passerby), "it joined in on its owner's fight");
            golem.invulnerableTime = 0;
            golem.hurt(level.damageSources().playerAttack(owner), 1.0f);
            helper.assertFalse(WardenTargeting.shouldShoot(golem, owner), "it turned on its owner");
            golem.invulnerableTime = 0;
            golem.hurt(level.damageSources().playerAttack(passerby), 1.0f);
            helper.assertTrue(WardenTargeting.shouldShoot(golem, passerby), "it let a player who hit it be");

            board.addPlayerToTeam(owner.getScoreboardName(), team);
            board.addPlayerToTeam(teammate.getScoreboardName(), team);
            golem.invulnerableTime = 0;
            golem.hurt(level.damageSources().playerAttack(teammate), 1.0f);
            helper.assertTrue(WardenTargeting.isFriend(golem, teammate), "its owner's teammate isn't a friend");
            helper.assertFalse(WardenTargeting.shouldShoot(golem, teammate), "it shot its owner's teammate");

            stranger.creative = true;
            helper.assertFalse(WardenTargeting.shouldShoot(golem, stranger), "it shot a player in creative");
            stranger.creative = false;
            helper.assertTrue(WardenTargeting.shouldShoot(golem, stranger), "the grudge didn't last");

            server.setPvpAllowed(false);
            helper.assertFalse(WardenTargeting.shouldShoot(golem, stranger), "it shot a player with pvp off");
        } finally {
            server.setPvpAllowed(pvp);
            board.removePlayerTeam(team);
        }
        helper.succeed();
    }

    /**
     * Orders: a friend is never shot and is stood up for; a foe, and with "everyone
     * else on sight" anyone the orders don't name, is shot on sight, but only while
     * the server allows on-sight orders. Never the owner.
     */
    @GameTest(template = "range_test")
    public static void ordersPickFriendsAndFoes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        boolean pvp = server.isPvpAllowed();
        boolean onSight = FletcherConfig.GARRISON_ON_SIGHT_ORDERS.get();
        server.setPvpAllowed(true);
        try {
            GarrisonGolemEntity golem = helper.spawn(ModEntities.GARRISON_GOLEM.get(), new Vec3(3.5, GROUND, 3.5));
            Bystander owner = player(helper, "owner", new Vec3(3.5, GROUND, 6.5));
            Bystander ally = player(helper, "Ally", new Vec3(1.5, GROUND, 9.5));
            Bystander raider = player(helper, "raider", new Vec3(3.5, GROUND, 9.5));
            Bystander walker = player(helper, "walker", new Vec3(5.5, GROUND, 9.5));
            golem.setOwner(owner);
            // The ally by name, as if the server had never seen them; the raider by UUID, under an old name.
            golem.setOrders(new GarrisonOrders(List.of(
                    new GarrisonOrders.Entry("ally", Optional.empty(), false),
                    new GarrisonOrders.Entry("old_name", Optional.of(raider.getUUID()), true)), false));

            FletcherConfig.GARRISON_ON_SIGHT_ORDERS.set(false);
            helper.assertTrue(WardenTargeting.isFriend(golem, ally), "a friend named on its orders isn't a friend");
            helper.assertFalse(WardenTargeting.shouldShoot(golem, raider), "it shot a foe on sight with on-sight orders off");

            FletcherConfig.GARRISON_ON_SIGHT_ORDERS.set(true);
            helper.assertTrue(WardenTargeting.shouldShoot(golem, raider), "it let a foe be");
            helper.assertFalse(WardenTargeting.shouldShoot(golem, walker), "it shot someone its orders don't name");
            golem.invulnerableTime = 0;
            golem.hurt(level.damageSources().playerAttack(ally), 1.0f);
            helper.assertFalse(WardenTargeting.shouldShoot(golem, ally), "it shot a friend who hit it");
            WardenTargeting.onPlayerHurt(ally, level.damageSources().playerAttack(walker));
            helper.assertTrue(WardenTargeting.shouldShoot(golem, walker), "it didn't stand up for a friend");

            golem.setOrders(new GarrisonOrders(golem.getOrders().players(), true));
            Bystander stranger = player(helper, "stranger", new Vec3(5.5, GROUND, 7.5));
            helper.assertTrue(WardenTargeting.shouldShoot(golem, stranger), "everyone else on sight let a stranger be");
            helper.assertFalse(WardenTargeting.shouldShoot(golem, ally), "everyone else on sight shot a friend");
            helper.assertFalse(WardenTargeting.shouldShoot(golem, owner), "everyone else on sight shot its owner");
            FletcherConfig.GARRISON_ON_SIGHT_ORDERS.set(false);
            helper.assertFalse(WardenTargeting.shouldShoot(golem, stranger), "everyone else on sight worked with on-sight orders off");
        } finally {
            server.setPvpAllowed(pvp);
            FletcherConfig.GARRISON_ON_SIGHT_ORDERS.set(onSight);
        }
        helper.succeed();
    }

    /** Only its owner gives a warden orders or copies them back onto a sheet, and the sheet is kept. */
    @GameTest(template = "range_test")
    public static void ordersComeFromTheOwner(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GarrisonGolemEntity golem = helper.spawn(ModEntities.GARRISON_GOLEM.get(), new Vec3(3.5, GROUND, 3.5));
        FakePlayer owner = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "captain"));
        FakePlayer stranger = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "meddler"));
        golem.setOwner(owner);
        GarrisonOrders orders = new GarrisonOrders(List.of(new GarrisonOrders.Entry("Ally", Optional.empty(), false)), true);

        ItemStack forged = new ItemStack(ModItems.GARRISON_ORDERS.get());
        forged.set(ModDataComponents.ORDERS.get(), new GarrisonOrders(List.of(), true));
        stranger.setItemInHand(InteractionHand.MAIN_HAND, forged);
        golem.interact(stranger, InteractionHand.MAIN_HAND);
        helper.assertTrue(golem.getOrders().isEmpty(), "a stranger gave the warden orders");

        ItemStack sheet = new ItemStack(ModItems.GARRISON_ORDERS.get());
        sheet.set(ModDataComponents.ORDERS.get(), orders);
        owner.setItemInHand(InteractionHand.MAIN_HAND, sheet);
        golem.interact(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(golem.getOrders().equals(orders), "it didn't take its owner's orders: " + golem.getOrders());
        helper.assertTrue(owner.getMainHandItem().is(ModItems.GARRISON_ORDERS.get()), "the sheet was used up");

        ItemStack blank = new ItemStack(ModItems.GARRISON_ORDERS.get());
        stranger.setItemInHand(InteractionHand.MAIN_HAND, blank);
        stranger.setShiftKeyDown(true);
        golem.interact(stranger, InteractionHand.MAIN_HAND);
        helper.assertTrue(GarrisonOrdersItem.orders(blank).isEmpty(), "a stranger copied its orders");
        owner.setItemInHand(InteractionHand.MAIN_HAND, blank);
        owner.setShiftKeyDown(true);
        golem.interact(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(GarrisonOrdersItem.orders(blank).equals(orders), "its owner couldn't copy its orders");
        helper.succeed();
    }

    /** A statue keeps its orders: given to the statue, on its item, set down again, woken and run down. */
    @GameTest(template = "range_test")
    public static void statuesKeepTheirOrders(GameTestHelper helper) {
        build(helper, Blocks.GOLD_BLOCK);
        ServerLevel level = helper.getLevel();
        GarrisonOrders orders = new GarrisonOrders(List.of(new GarrisonOrders.Entry("Raider", Optional.empty(), true)), false);
        // Nobody owns this statue yet, so anyone may give it orders.
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "quartermaster"));
        ItemStack sheet = new ItemStack(ModItems.GARRISON_ORDERS.get());
        sheet.set(ModDataComponents.ORDERS.get(), orders);
        player.setItemInHand(InteractionHand.MAIN_HAND, sheet);
        helper.useBlock(STEM.above(), player);
        helper.assertTrue(statue(helper, STEM).getOrders().equals(orders), "the statue didn't take the orders");

        BlockPos base = helper.absolutePos(STEM);
        level.destroyBlock(base.above(), true);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(2));
        helper.assertTrue(drops.size() == 1, "expected one statue, got " + drops.size() + " drops");
        ItemStack item = drops.get(0).getItem();
        helper.assertTrue(orders.equals(item.get(ModDataComponents.ORDERS.get())), "the statue's item lost its orders");
        drops.get(0).discard();

        build(helper, Blocks.GOLD_BLOCK);
        statue(helper, STEM).applyComponentsFromItemStack(item);
        helper.assertTrue(statue(helper, STEM).getOrders().equals(orders), "a statue set down lost its orders");
        GarrisonGolemEntity golem = WardenStatues.wake(level, base, 0.5f, null);
        helper.assertTrue(golem != null && golem.getOrders().equals(orders), "the warden woke without its orders");
        helper.assertTrue(WardenStatues.freeze(golem), "no room to freeze the warden");
        helper.assertTrue(level.getBlockEntity(golem.blockPosition()) instanceof WardenStatueBlockEntity frozen
                && frozen.getOrders().equals(orders), "the warden ran down into a statue without its orders");
        helper.succeed();
    }

    /** What the sheet keeps: valid names, each once; a name already on it keeps its UUID; nobody new gets one. */
    @GameTest(template = "range_test")
    public static void sheetsKeepTheirNamesTidy(GameTestHelper helper) {
        UUID known = UUID.randomUUID();
        GarrisonOrders before = new GarrisonOrders(List.of(new GarrisonOrders.Entry("Ally", Optional.of(known), false)), false);
        GarrisonOrders written = new GarrisonOrders(List.of(
                new GarrisonOrders.Entry("ally", Optional.empty(), true),
                new GarrisonOrders.Entry("ALLY", Optional.empty(), false),
                new GarrisonOrders.Entry("not a name", Optional.empty(), true),
                new GarrisonOrders.Entry("Newcomer", Optional.empty(), true)), true);
        GarrisonOrders kept = KnownPlayers.resolve(helper.getLevel().getServer(), written, before);
        helper.assertTrue(kept.players().size() == 2, "kept " + kept.players());
        GarrisonOrders.Entry ally = kept.players().get(0);
        helper.assertTrue(ally.id().equals(Optional.of(known)) && ally.foe(), "the ally lost their UUID or side: " + ally);
        helper.assertTrue(kept.players().get(1).id().isEmpty(), "a name nobody has played under got a UUID");
        helper.assertTrue(kept.othersOnSight(), "everyone else on sight was lost");
        GarrisonOrders decoded = GarrisonOrders.CODEC.parse(NbtOps.INSTANCE,
                GarrisonOrders.CODEC.encodeStart(NbtOps.INSTANCE, kept).getOrThrow()).getOrThrow();
        helper.assertTrue(decoded.equals(kept), "the codec changed the orders: " + decoded);
        helper.succeed();
    }
}
