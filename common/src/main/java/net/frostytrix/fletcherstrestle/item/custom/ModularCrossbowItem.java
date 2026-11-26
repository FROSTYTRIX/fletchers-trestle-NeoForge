package net.frostytrix.fletcherstrestle.item.custom;

import net.frostytrix.fletcherstrestle.platform.Services;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.attachment.CrossbowAttachmentDef;
import net.frostytrix.fletcherstrestle.attachment.ModCrossbowAttachments;
import net.frostytrix.fletcherstrestle.component.BowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.minecraft.resources.ResourceLocation;
import net.frostytrix.fletcherstrestle.material.BowLimbDef;
import net.frostytrix.fletcherstrestle.material.BowRiserDef;
import net.frostytrix.fletcherstrestle.material.BowStringDef;
import net.frostytrix.fletcherstrestle.material.Materials;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class ModularCrossbowItem extends CrossbowItem {
    public ModularCrossbowItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);

        BowAssembly assembly = stack.get(ModDataComponents.BOW_ASSEMBLY.get());

        if (assembly == null) {
            tooltipComponents.add(Component.translatable("gui.fletcherstrestle.unfinished_crossbow").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
            return;
        }

        net.frostytrix.fletcherstrestle.component.MakersStamp.appendTooltip(stack, tooltipComponents);

        if (!Screen.hasShiftDown()) {
            tooltipComponents.add(Component.translatable("gui.fletcherstrestle.hold_shift")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            return;
        }

        tooltipComponents.add(Component.translatable("gui.fletcherstrestle.assembly_parts").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        // A composite names both woods, exactly as the bow does: a crossbow
        // built from a composite bow keeps both.
        tooltipComponents.add(Component.literal("- ").append(Component.translatable("gui.fletcherstrestle.limbs")).append(": ")
                .append(Materials.bowLimbNames(assembly)).withStyle(ChatFormatting.GRAY));
        if (assembly.isComposite()) {
            tooltipComponents.add(Component.translatable("gui.fletcherstrestle.composite")
                    .withStyle(ChatFormatting.AQUA));
        }
        tooltipComponents.add(Component.literal("- ").append(Component.translatable("gui.fletcherstrestle.riser")).append(": ")
                .append(Materials.bowRiserName(assembly.riserMaterial())).withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(Component.literal("- ").append(Component.translatable("gui.fletcherstrestle.string")).append(": ")
                .append(Materials.bowStringName(assembly.stringMaterial())).withStyle(ChatFormatting.GRAY));

        int tuningPercent = (int) (assembly.tuning() * 100);
        tooltipComponents.add(Component.translatable("gui.fletcherstrestle.tuning").append(": " + tuningPercent + "%").withStyle(ChatFormatting.GREEN));

        ResourceLocation attId = stack.get(ModDataComponents.CROSSBOW_ATTACHMENT.get());
        if (attId != null) {
            tooltipComponents.add(Component.translatable("gui.fletcherstrestle.attachment").append(": ")
                    .append(ModCrossbowAttachments.displayName(attId)).withStyle(ChatFormatting.AQUA));
        }
    }

    // ---------------- Charging time ----------------

    /** A vanilla bow's full draw, in ticks: an oak limb's draw time. */
    private static final float VANILLA_BOW_DRAW = 20.0f;

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        // As in vanilla: the charge time, plus a few ticks to let go in.
        return requiredChargeTicks(stack, entity) + 3;
    }

    /**
     * Ticks this crossbow takes to load, relative to the vanilla crossbow: vanilla's
     * 1.25 s for oak limbs at 100% tuning, scaled by the limb's draw time against the
     * vanilla bow's (birch, at 10 ticks, reloads twice as fast; dark oak, at 35, takes
     * 1.75 times as long) and divided by the tuning. Quick Charge takes off the same share as on a vanilla
     * crossbow, and a magazine stretches it by its reload multiplier. Wardens crew
     * their posts at this speed too.
     */
    public int reloadTicks(ItemStack stack, LivingEntity entity) {
        float ticks = getChargeDuration(stack, entity);
        if (stack.has(ModDataComponents.BOW_ASSEMBLY.get())) {
            ticks *= getDrawTime(stack) / VANILLA_BOW_DRAW;
        }
        if (magazineSize(stack, entity) > 1) {
            ticks *= reloadMultiplier(stack, entity);
        }
        return Math.max(1, Math.round(ticks));
    }

    /**
     * Ticks the holder must draw before the crossbow loads: {@link #reloadTicks} for a
     * player. Other mobs (pillagers) load the vanilla way, since their AI lets go at
     * vanilla's charge time. Public so the client "pull" animation can divide by the
     * same value and stay in sync with the real draw time.
     */
    public int requiredChargeTicks(ItemStack stack, LivingEntity entity) {
        return entity instanceof Player ? reloadTicks(stack, entity) : getChargeDuration(stack, entity);
    }

    public float getDrawTime(ItemStack stack) {
        BowAssembly assembly = stack.get(ModDataComponents.BOW_ASSEMBLY.get());
        if (assembly != null) {
            float baseTime = net.frostytrix.fletcherstrestle.material.CompositeLimb.stats(assembly).drawTimeTicks();
            float tuning = Math.max(0.2f, assembly.tuning());
            return baseTime / tuning;
        }
        return 25.0f; // Vanilla crossbow default
    }

    // Overrides NeoForge's IItemExtension.getMaxDamage (no @Override: vanilla has no such method).
    public int getMaxDamage(ItemStack stack) {
        BowAssembly assembly = stack.get(ModDataComponents.BOW_ASSEMBLY.get());
        if (assembly != null) {
            return Materials.bowRiser(assembly.riserMaterial()).stats().maxDurability();
        }
        return stack.getOrDefault(net.minecraft.core.component.DataComponents.MAX_DAMAGE, 0);
    }

    // ---------------- Loading from the quiver ----------------
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entityLiving, int timeLeft) {
        if (!(entityLiving instanceof Player player)) {
            // A pillager (or any crossbow mob) loads the vanilla way: its AI releases
            // at the vanilla charge time and has no quiver to swap in.
            super.releaseUsing(stack, level, entityLiving, timeLeft);
            return;
        }

        // Ensure we actually pulled it back far enough to load. Until then we must
        // NOT fall through to super, which would load at vanilla's charge time.
        int required = requiredChargeTicks(stack, entityLiving);
        int chargeTicks = this.getUseDuration(stack, entityLiving) - timeLeft;
        if (chargeTicks < required) {
            return;
        }
        // Vanilla only loads once its own charge time has passed: a crossbow that
        // reloads faster than that is handed a draw at least that long.
        int vanillaTimeLeft = this.getUseDuration(stack, entityLiving)
                - Math.max(chargeTicks, getChargeDuration(stack, entityLiving));

        // Quiver swap: put the selected arrows where vanilla looks for ammo.
        CarriedQuiver quiver = null;
        int quiverSelectedIdx = -1;
        ItemStack extractedArrow = ItemStack.EMPTY;

        for (CarriedQuiver carried : CarriedQuiver.all(player)) {
            int selected = carried.stack().getOrDefault(ModDataComponents.QUIVER_SELECTED_SLOT.get(), 0);
            List<ItemStack> list = ModularQuiverItem.getQuiverContents(carried.stack());

            if (selected >= 0 && selected < list.size() && !list.get(selected).isEmpty() && list.get(selected).getItem() instanceof net.minecraft.world.item.ArrowItem) {
                quiver = carried;
                quiverSelectedIdx = selected;
                extractedArrow = list.get(selected).copy();
                break;
            }
        }

        // SWAP IN
        ItemStack displaced = quiver != null ? quiver.lend(player, stack, extractedArrow) : ItemStack.EMPTY;

        // Vanilla loading.
        super.releaseUsing(stack, level, entityLiving, vanillaTimeLeft);

        // Put the quiver back.
        if (quiver != null) {
            ItemStack modifiedArrow = quiver.takeBack(player, stack, displaced);
            List<ItemStack> list = ModularQuiverItem.getQuiverContents(quiver.stack());
            list.set(quiverSelectedIdx, modifiedArrow.isEmpty() ? ItemStack.EMPTY : modifiedArrow);
            ModularQuiverItem.saveQuiverContents(quiver.stack(), list);
            quiver.changed(player);
        }

        // MAGAZINE: top up the charge to magazine_size, consuming one extra
        // arrow per added bolt (creative doesn't consume). Only magazine
        // crossbows enter this; normal crossbows are unaffected.
        int mag = magazineSize(stack, entityLiving);
        if (mag > 1 && isCharged(stack)) {
            ChargedProjectiles cp = stack.get(DataComponents.CHARGED_PROJECTILES);
            if (cp != null && !cp.isEmpty()) {
                List<ItemStack> bolts = new ArrayList<>(cp.getItems());
                while (bolts.size() < mag) {
                    if (player.getAbilities().instabuild) {
                        bolts.add(bolts.get(0).copy());
                        continue;
                    }
                    ItemStack arrow = tryConsumeOneArrow(player);
                    if (arrow.isEmpty()) break;
                    bolts.add(arrow);
                }
                stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(bolts));
            }
        }
    }

    // ---------------- Bayonet attachment ----------------

    private static final ResourceLocation BAYONET_DAMAGE_ID =
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "bayonet_attack_damage");
    private static final ResourceLocation BAYONET_SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "bayonet_attack_speed");

    /**
     * Fits an attachment (or none) to a crossbow: sets the component and the main-hand attack modifiers that
     * come with the attachment's {@code melee_damage} stat, which is what makes a bayonet a real melee weapon.
     * Everything that fits an attachment goes through here (the bench, {@code /ft give}, JEI's samples), so
     * the modifiers always match the component.
     */
    public static void fitAttachment(ItemStack crossbow, @Nullable ResourceLocation id, @Nullable CrossbowAttachmentDef def) {
        if (id == null) {
            crossbow.remove(ModDataComponents.CROSSBOW_ATTACHMENT.get());
        } else {
            crossbow.set(ModDataComponents.CROSSBOW_ATTACHMENT.get(), id);
        }
        float melee = id != null && def != null ? def.stats().meleeDamage() : 0.0f;
        if (melee > 0.0f) {
            crossbow.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                    .add(Attributes.ATTACK_DAMAGE,
                            new AttributeModifier(BAYONET_DAMAGE_ID, melee, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND)
                    .add(Attributes.ATTACK_SPEED,
                            new AttributeModifier(BAYONET_SPEED_ID, -2.4, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND)
                    .build());
        } else {
            crossbow.remove(DataComponents.ATTRIBUTE_MODIFIERS);
        }
    }

    /** Bonus melee damage from the installed attachment def, or 0 if none. */
    private static float meleeDamage(ItemStack stack, LivingEntity entity) {
        ResourceLocation id = stack.get(ModDataComponents.CROSSBOW_ATTACHMENT.get());
        if (id == null) return 0.0f;
        var def = entity.level().registryAccess()
                .registryOrThrow(ModCrossbowAttachments.CROSSBOW_ATTACHMENT).get(id);
        return def != null ? def.stats().meleeDamage() : 0.0f;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        // A fitted bayonet makes the crossbow a real melee weapon (attack damage is
        // applied via the bench-set attribute modifiers); stabbing wears it down.
        if (meleeDamage(stack, attacker) > 0.0f) {
            stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
            return true;
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    // ---------------- Magazine attachment ----------------

    /** Magazine capacity from the installed attachment def, or 1 if none. */
    public static int magazineSize(ItemStack stack, LivingEntity entity) {
        ResourceLocation id = stack.get(ModDataComponents.CROSSBOW_ATTACHMENT.get());
        if (id == null) return 1;
        var def = entity.level().registryAccess()
                .registryOrThrow(ModCrossbowAttachments.CROSSBOW_ATTACHMENT).get(id);
        return def != null ? Math.max(1, def.stats().magazineSize()) : 1;
    }

    /** Charge-time multiplier from the installed attachment def, or 1.0 if none. */
    private static float reloadMultiplier(ItemStack stack, LivingEntity entity) {
        ResourceLocation id = stack.get(ModDataComponents.CROSSBOW_ATTACHMENT.get());
        if (id == null) return 1.0f;
        var def = entity.level().registryAccess()
                .registryOrThrow(ModCrossbowAttachments.CROSSBOW_ATTACHMENT).get(id);
        return def != null ? Math.max(1.0f, def.stats().reloadMultiplier()) : 1.0f;
    }

    /** Pulls a single arrow from the selected quiver slot, else plain inventory. */
    private static ItemStack tryConsumeOneArrow(Player player) {
        for (CarriedQuiver carried : CarriedQuiver.all(player)) {
            ItemStack inv = carried.stack();
            int sel = inv.getOrDefault(ModDataComponents.QUIVER_SELECTED_SLOT.get(), 0);
            List<ItemStack> list = ModularQuiverItem.getQuiverContents(inv);
            if (sel >= 0 && sel < list.size() && !list.get(sel).isEmpty()
                    && list.get(sel).getItem() instanceof ArrowItem) {
                ItemStack one = list.get(sel).copy();
                one.setCount(1);
                ItemStack remaining = list.get(sel).copy();
                remaining.shrink(1);
                list.set(sel, remaining.isEmpty() ? ItemStack.EMPTY : remaining);
                ModularQuiverItem.saveQuiverContents(inv, list);
                carried.changed(player);
                return one;
            }
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack inv = player.getInventory().getItem(i);
            if (!inv.isEmpty() && inv.getItem() instanceof ArrowItem) {
                ItemStack one = inv.copy();
                one.setCount(1);
                inv.shrink(1);
                return one;
            }
        }
        return ItemStack.EMPTY;
    }

    // Repeating fire: a magazine crossbow shoots ONE bolt per click and keeps
    // the rest charged, instead of vanilla's fire-all-at-once. Normal crossbows
    // fall through to super.
    @Override
    public void performShooting(Level level, LivingEntity shooter, InteractionHand hand,
                                ItemStack weapon, float velocity, float inaccuracy, @Nullable LivingEntity target) {
        if (magazineSize(weapon, shooter) <= 1) {
            super.performShooting(level, shooter, hand, weapon, velocity, inaccuracy, target);
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        ChargedProjectiles cp = weapon.get(DataComponents.CHARGED_PROJECTILES);
        if (cp == null || cp.isEmpty()) {
            return;
        }
        List<ItemStack> items = new ArrayList<>(cp.getItems());
        ItemStack first = items.remove(0);
        weapon.set(DataComponents.CHARGED_PROJECTILES,
                items.isEmpty() ? ChargedProjectiles.EMPTY : ChargedProjectiles.of(items));
        this.shoot(serverLevel, shooter, hand, weapon, List.of(first), velocity, inaccuracy,
                shooter instanceof Player, target);
        if (shooter instanceof ServerPlayer sp) {
            CriteriaTriggers.SHOT_CROSSBOW.trigger(sp, weapon);
            sp.awardStat(Stats.ITEM_USED.get(weapon.getItem()));
        }
    }

    @Override
    protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean isCrit) {
        Projectile projectile = super.createProjectile(level, shooter, weapon, ammo, isCrit);
        BowAssembly assembly = weapon.get(ModDataComponents.BOW_ASSEMBLY.get());

        if (assembly != null && projectile instanceof AbstractArrow arrow) {
            BowLimbDef limb = net.frostytrix.fletcherstrestle.material.CompositeLimb.effective(assembly);
            BowRiserDef riser = Materials.bowRiser(assembly.riserMaterial());
            BowStringDef string = Materials.bowString(assembly.stringMaterial());

            arrow.setBaseDamage(arrow.getBaseDamage() * limb.stats().damageMultiplier());

            // Archery skill: crit chance.
            if (shooter instanceof Player p) {
                net.frostytrix.fletcherstrestle.progression.ArcheryProgression.rollCrit(p, arrow);
            }

            // Amphibious lives on stats, not effects.
            if (limb.stats().amphibious()) {
                Services.PLATFORM.persistentData(arrow).putBoolean("fletcherstrestle:amphibious", true);
            }

            // On-fire effects: ignite, no-gravity, flag-set, etc.
            limb.effects().forEach(e -> e.onProjectileFired(shooter, weapon, arrow));
            riser.effects().forEach(e -> e.onProjectileFired(shooter, weapon, arrow));
            string.effects().forEach(e -> e.onProjectileFired(shooter, weapon, arrow));
        }

        return projectile;
    }

    // ---------------- Firing ----------------
    @Override
    protected void shootProjectile(LivingEntity shooter, Projectile projectile, int index, float velocity, float inaccuracy, float angle, @Nullable LivingEntity target) {
        ItemStack crossbowStack = shooter.getMainHandItem();
        BowAssembly assembly = crossbowStack.get(ModDataComponents.BOW_ASSEMBLY.get());
        float finalVelocity = velocity;
        float finalInaccuracy = inaccuracy;


        if (assembly != null) {
            BowLimbDef limb = net.frostytrix.fletcherstrestle.material.CompositeLimb.effective(assembly);
            BowRiserDef riser = Materials.bowRiser(assembly.riserMaterial());
            BowStringDef string = Materials.bowString(assembly.stringMaterial());

            // Crossbow damage inherently scales with velocity in vanilla.
            // We multiply by both String Speed AND Limb Damage.
            finalVelocity = velocity * string.stats().velocityFor(shooter);
            finalInaccuracy = inaccuracy * riser.stats().inaccuracyMultiplier();

            // Shooter-targeting effects (acacia speed buff, …) fire here.
            limb.effects().forEach(e -> e.onBowRelease(shooter, crossbowStack));
            riser.effects().forEach(e -> e.onBowRelease(shooter, crossbowStack));
            string.effects().forEach(e -> e.onBowRelease(shooter, crossbowStack));

            // Apply Durability Cost
            int durCost = string.stats().durabilityCost();
            if (durCost > 1 && shooter instanceof Player player) {
                crossbowStack.hurtAndBreak(durCost - 1, player, LivingEntity.getSlotForHand(shooter.getUsedItemHand()));
            }
        }

        // Archery skill: steadier aim with level.
        if (shooter instanceof Player p) {
            finalInaccuracy *= net.frostytrix.fletcherstrestle.progression.ArcheryProgression.inaccuracyMultiplier(p);
            // Dead Calm capstone: still and sneaking means dead on.
            if (net.frostytrix.fletcherstrestle.progression.DeadCalm.isCalm(p)) {
                finalInaccuracy = 0.0f;
            }
        }

        super.shootProjectile(shooter, projectile, index, finalVelocity, finalInaccuracy, angle, target);
        if (shooter instanceof Player player) {
            int quiverInvSlot = -1;
            ItemStack quiverStack = ItemStack.EMPTY;
            int quiverSelectedIdx = -1;
            ItemStack extractedArrow = ItemStack.EMPTY;

            // Search the inventory for a quiver
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack invStack = player.getInventory().getItem(i);
                if (invStack.getItem() instanceof ModularQuiverItem) {
                    int selected = invStack.getOrDefault(ModDataComponents.QUIVER_SELECTED_SLOT.get(), 0);
                    List<ItemStack> list = ModularQuiverItem.getQuiverContents(invStack);

                    // If the selected slot has an arrow, pull it out.
                    if (selected >= 0 && selected < list.size() && !list.get(selected).isEmpty() && list.get(selected).getItem() instanceof net.minecraft.world.item.ArrowItem) {
                        quiverInvSlot = i;
                        quiverStack = invStack;
                        quiverSelectedIdx = selected;
                        extractedArrow = list.get(selected).copy();
                        break;
                    }
                }
            }

            // SWAP: Temporarily place the selected arrow directly into the player's inventory
            if (quiverInvSlot != -1) {
                player.getInventory().setItem(quiverInvSlot, extractedArrow);
            }

            if (quiverInvSlot != -1) {
                // Get the arrow back (it might be shrunken by 1 now)
                ItemStack modifiedArrow = player.getInventory().getItem(quiverInvSlot);

                // Put it back inside the Quiver's container
                List<ItemStack> list = ModularQuiverItem.getQuiverContents(quiverStack);
                list.set(quiverSelectedIdx, modifiedArrow.isEmpty() ? ItemStack.EMPTY : modifiedArrow);
                ModularQuiverItem.saveQuiverContents(quiverStack, list);

                // SWAP: Put the Quiver back into the player's inventory
                player.getInventory().setItem(quiverInvSlot, quiverStack);
            }
        }
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int count) {
        // Vanilla plays the loading sounds a fifth and half of the way through its own
        // charge time: hand it a tick count that puts this crossbow's reload on that scale.
        int duration = getUseDuration(stack, livingEntity);
        float elapsed = (duration - count) * (float) getChargeDuration(stack, livingEntity)
                / requiredChargeTicks(stack, livingEntity);
        super.onUseTick(level, livingEntity, stack, duration - Math.round(elapsed));

        if (livingEntity instanceof Player player) {
            BowAssembly assembly = stack.get(ModDataComponents.BOW_ASSEMBLY.get());
            if (assembly != null) {
                BowLimbDef limb = net.frostytrix.fletcherstrestle.material.CompositeLimb.effective(assembly);

                // Slow-falling-while-aiming is stats-driven (cherry limb sets it).
                if (limb.stats().givesSlowFalling() && !player.onGround()) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 5, 2, false, false, false));
                }
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // If it's already loaded, bypass the ammo check and shoot it.
        if (isCharged(stack)) {
            return super.use(level, player, hand);
        }

        boolean hasNormalArrow = !player.getProjectile(stack).isEmpty();
        boolean hasQuiverArrow = false;

        for (CarriedQuiver carried : CarriedQuiver.all(player)) {
            int selected = carried.stack().getOrDefault(ModDataComponents.QUIVER_SELECTED_SLOT.get(), 0);
            List<ItemStack> list = ModularQuiverItem.getQuiverContents(carried.stack());

            if (selected >= 0 && selected < list.size() && !list.get(selected).isEmpty() && list.get(selected).getItem() instanceof net.minecraft.world.item.ArrowItem) {
                hasQuiverArrow = true;
                break;
            }
        }

        if (!player.getAbilities().instabuild && !hasNormalArrow && !hasQuiverArrow) {
            return InteractionResultHolder.fail(stack);
        } else {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
    }

}