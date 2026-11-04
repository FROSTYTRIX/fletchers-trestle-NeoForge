package net.frostytrix.fletcherstrestle.loot;

import com.mojang.serialization.MapCodec;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.Set;

/** Turns a parrot's plain feathers into a coloured feather matching its colour (same count). */
public final class ParrotFeatherFunction implements LootItemFunction {
    public static final ParrotFeatherFunction INSTANCE = new ParrotFeatherFunction();
    public static final MapCodec<ParrotFeatherFunction> CODEC = MapCodec.unit(INSTANCE);

    private ParrotFeatherFunction() {
    }

    @Override
    public LootItemFunctionType<ParrotFeatherFunction> getType() {
        return ModLootFunctions.PARROT_FEATHER.get();
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.THIS_ENTITY);
    }

    @Override
    public ItemStack apply(ItemStack stack, LootContext context) {
        return colour(stack, context);
    }

    public static ItemStack colour(ItemStack stack, LootContext context) {
        if (!stack.is(Items.FEATHER) || !(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof Parrot parrot)) {
            return stack;
        }
        Item feather = switch (parrot.getVariant()) {
            case RED_BLUE -> ModItems.RED_FEATHER.get();
            case BLUE -> ModItems.BLUE_FEATHER.get();
            case GREEN -> ModItems.GREEN_FEATHER.get();
            case YELLOW_BLUE -> ModItems.CYAN_FEATHER.get();
            case GRAY -> ModItems.LIGHT_GRAY_FEATHER.get();
        };
        return new ItemStack(feather, stack.getCount());
    }
}
