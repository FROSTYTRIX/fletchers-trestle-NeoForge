package net.frostytrix.fletcherstrestle.trades;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.component.ArrowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.material.ModMaterialRegistries;
import net.frostytrix.fletcherstrestle.material.RandomWeapon;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Before 2.10.0 the Fletcher's arrow trade could roll any arrow part, the black hole head
 * included. A fletcher saved by an older version has its offers checked once, the first time
 * it loads: any part tagged {@code #fletcherstrestle:never_random} is re-rolled, and the rest
 * of the offer (price, uses) stays as it was. Villagers that join new are only marked as
 * checked, so offers someone gave a villager on purpose with commands are left alone.
 */
public final class ArrowOfferCleanup {
    private static final String CHECKED = FletcherTrestle.MOD_ID + ".arrow_offers_checked";

    private ArrowOfferCleanup() {
    }

    public static void onVillagerJoin(Entity entity, Level level, boolean loadedFromDisk) {
        if (level.isClientSide() || !(entity instanceof Villager villager)) return;
        CompoundTag data = Services.PLATFORM.persistentData(villager);
        if (data.getBoolean(CHECKED)) return;
        data.putBoolean(CHECKED, true);
        if (loadedFromDisk && villager.getVillagerData().getProfession() == VillagerProfession.FLETCHER) {
            reroll(villager);
        }
    }

    /** Re-rolls the never_random parts of a merchant's arrow offers. Returns how many offers changed. */
    public static int reroll(AbstractVillager merchant) {
        RegistryAccess access = merchant.level().registryAccess();
        RandomSource random = merchant.getRandom();
        int changed = 0;
        for (MerchantOffer offer : merchant.getOffers()) {
            ItemStack result = offer.getResult();
            ArrowAssembly assembly = result.get(ModDataComponents.ARROW_ASSEMBLY.get());
            if (assembly == null) continue;
            ArrowAssembly fixed = new ArrowAssembly(
                    part(access, ModMaterialRegistries.ARROW_HEAD, assembly.head(), random),
                    part(access, ModMaterialRegistries.ARROW_SHAFT, assembly.shaft(), random),
                    part(access, ModMaterialRegistries.ARROW_FLETCHING, assembly.fletching(), random));
            if (!fixed.equals(assembly)) {
                result.set(ModDataComponents.ARROW_ASSEMBLY.get(), fixed);
                changed++;
            }
        }
        return changed;
    }

    private static <T> String part(RegistryAccess access, ResourceKey<Registry<T>> registry, String id, RandomSource random) {
        if (!RandomWeapon.neverRandom(access, registry, id)) return id;
        List<ResourceKey<T>> keys = RandomWeapon.rollable(access.registryOrThrow(registry));
        return RandomWeapon.stored(keys.get(random.nextInt(keys.size())));
    }
}
