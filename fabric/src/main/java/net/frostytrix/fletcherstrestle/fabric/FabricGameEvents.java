package net.frostytrix.fletcherstrestle.fabric;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.item.v1.EnchantmentEvents;
import net.fabricmc.fabric.api.util.TriState;
import net.frostytrix.fletcherstrestle.item.custom.ModularBowItem;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.frostytrix.fletcherstrestle.block.entity.RangePostBlockEntity;
import net.frostytrix.fletcherstrestle.event.GameEvents;
import net.minecraft.world.InteractionResult;

/**
 * Fabric API's events, handed to the mod's common {@link GameEvents}. The rest come from mixins in
 * {@code fabric/mixin}, where Fabric API has no event.
 */
public final class FabricGameEvents {
    private FabricGameEvents() {
    }

    public static void register() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            // NeoForge's LivingDamageEvent.Post only follows damage that went through.
            if (!blocked) {
                GameEvents.damageTaken(entity, source);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register(GameEvents::death);
        ServerTickEvents.END_WORLD_TICK.register(GameEvents::levelTick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> GameEvents.loggedIn(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> GameEvents.loggedOut(handler.player));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            InteractionResult result = GameEvents.useBlock(player, level, hand, hit.getBlockPos(), player.getItemInHand(hand));
            return result != null ? result : InteractionResult.PASS;
        });
        // Photosynthesis needs a wooden riser and Overworld limbs: NeoForge asks the bow (supportsEnchantment).
        EnchantmentEvents.ALLOW_ENCHANTING.register((enchantment, stack, context) ->
                stack.getItem() instanceof ModularBowItem bow && !bow.supportsEnchantment(stack, enchantment)
                        ? TriState.FALSE : TriState.DEFAULT);
        // NeoForge calls this as the chunk unloads; a Range Post resets its round then.
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((blockEntity, level) -> {
            if (blockEntity instanceof RangePostBlockEntity post) {
                post.onChunkUnloaded();
            }
        });
    }
}
