package net.frostytrix.fletcherstrestle.menu;

import net.frostytrix.fletcherstrestle.registry.Registrar;
import net.frostytrix.fletcherstrestle.registry.RegistryEntry;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public class ModMenuTypes {
    public static final Registrar<MenuType<?>> MENUS =
            Registrar.create(Registries.MENU);

    public static final RegistryEntry<MenuType<?>, MenuType<FletchingMenu>> FLETCHING_MENU =
            MENUS.register("fletching_menu", () -> new MenuType<>(FletchingMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final java.util.function.Supplier<net.minecraft.world.inventory.MenuType<net.frostytrix.fletcherstrestle.menu.QuiverMenu>> QUIVER_MENU =
            MENUS.register("quiver_menu", () -> new net.minecraft.world.inventory.MenuType<>(
                    net.frostytrix.fletcherstrestle.menu.QuiverMenu::new,
                    net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS
            ));

    public static final RegistryEntry<MenuType<?>, MenuType<ArcheryTargetMenu>> ARCHERY_TARGET_MENU =
            MENUS.register("archery_target_menu",
                    () -> new MenuType<>(ArcheryTargetMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryEntry<MenuType<?>, MenuType<CrossbowBenchMenu>> CROSSBOW_BENCH_MENU =
            MENUS.register("crossbow_bench_menu",
                    () -> new MenuType<>(CrossbowBenchMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static void register() {
    }
}