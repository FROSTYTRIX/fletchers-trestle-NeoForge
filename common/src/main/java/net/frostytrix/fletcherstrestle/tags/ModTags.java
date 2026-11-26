package net.frostytrix.fletcherstrestle.tags;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class ModTags {
    public static class Blocks {
        /** Blocks a Bolt Warden can be built from: stripped logs and woods by default. */
        public static final TagKey<net.minecraft.world.level.block.Block> GARRISON_GOLEM_BODY = TagKey.create(
                Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "garrison_golem_body"));
        /** The clockwork in a Bolt Warden's chest, between its arms: a gold block by default. */
        public static final TagKey<net.minecraft.world.level.block.Block> GARRISON_GOLEM_CORE = TagKey.create(
                Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "garrison_golem_core"));
    }

    public static class EntityTypes {
        /** Shot by garrisons even though they aren't hostile mobs. */
        public static final TagKey<net.minecraft.world.entity.EntityType<?>> GARRISON_TARGETS = TagKey.create(
                Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "garrison_targets"));
        /** Never shot by garrisons, hostile or not. */
        public static final TagKey<net.minecraft.world.entity.EntityType<?>> GARRISON_IGNORES = TagKey.create(
                Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "garrison_ignores"));
        /** Wild animals worth hunting: the antler head hits these harder. */
        public static final TagKey<net.minecraft.world.entity.EntityType<?>> GAME = TagKey.create(
                Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "game"));
    }

    /** Tags on the six material registries: bow limbs, risers, strings, arrow heads, shafts and fletchings. */
    public static class Materials {
        /**
         * {@code #fletcherstrestle:never_random}: parts the mod never picks at random, so the Fletcher never
         * sells them and Trial Chamber weapons never carry them. The black hole head (made from a barrier) is in it.
         */
        public static <T> TagKey<T> neverRandom(ResourceKey<? extends Registry<T>> registry) {
            return TagKey.create(registry, ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "never_random"));
        }
    }

    public static class Items {
        // Define our custom tags
        public static final TagKey<Item> BOW_LIMBS = create("bow_limbs");
        public static final TagKey<Item> BOW_RISERS = create("bow_risers");
        public static final TagKey<Item> BOW_STRINGS = create("bow_strings");
        public static final TagKey<Item> ROUGH_LIMBS = create("rough_limbs");
        public static final TagKey<Item> ARROW_HEADS = create("arrow_heads");
        public static final TagKey<Item> ARROW_FLETCHING = create("arrow_fletching");
        /** All linen blocks (undyed + every dyed colour): lets dye recipes re-colour any of them. */
        public static final TagKey<Item> LINEN = create("linen");
        /** Strings a garland can be woven on. */
        public static final TagKey<Item> GARLAND_STRINGS = create("garland_strings");
        /** The clockwork part that fits the Crossbow Bench. */
        public static final TagKey<Item> MECHANISMS = create("mechanisms");

        /** Every quiver: leather, iron, diamond and netherite. */
        public static final TagKey<Item> QUIVERS = create("quivers");
        /** What the quiver enchantments (Gathering, Sorting) go on. */
        public static final TagKey<Item> QUIVER_ENCHANTABLE = create("enchantable/quiver");

        /** What deer breed on and eat from your hand. */
        public static final TagKey<Item> DEER_FOOD = create("deer_food");
        /** What pheasants breed on. */
        public static final TagKey<Item> PHEASANT_FOOD = create("pheasant_food");
        /** Meat a tamed eagle can be healed with, besides rabbit and fish. */
        public static final TagKey<Item> EAGLE_FOOD = create("eagle_food");
        /** Head and body pieces that hide a hunter: each one worn counts for half. */
        public static final TagKey<Item> HUNTING_GARB = create("hunting_garb");

        private static TagKey<Item> create(String name) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, name));
        }
    }
}
