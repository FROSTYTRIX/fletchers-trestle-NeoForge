package net.frostytrix.fletcherstrestle.gametest;

import com.mojang.authlib.GameProfile;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.component.BowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.item.custom.ModularCrossbowItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** A modular crossbow reloads relative to the vanilla crossbow: vanilla's 1.25 s for oak at 100%, slower for heavy woods and poor tuning. */
@GameTestHolder(FletcherTrestle.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrossbowGameTests {
    private CrossbowGameTests() {
    }

    @GameTest(template = "range_test")
    public static void crossbowReloadFollowsWoodAndTuning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "reload_test"));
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

    @GameTest(template = "range_test")
    public static void crossbowLoadsAtItsOwnReload(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "reload_test"));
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

    /** A crossbow given with a bayonet carries its attack damage, as one fitted at the Crossbow Bench does. */
    @GameTest(template = "range_test")
    public static void givenBayonetCrossbowStabs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "bayonet_test"));
        checkGivenBayonet(helper, level, player);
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
}
