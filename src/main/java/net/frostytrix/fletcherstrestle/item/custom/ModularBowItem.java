package net.frostytrix.fletcherstrestle.item.custom;

import net.frostytrix.fletcherstrestle.component.ArrowAssembly;
import net.frostytrix.fletcherstrestle.component.BowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.enchantment.ModEnchantments;
import net.frostytrix.fletcherstrestle.material.BowLimbDef;
import net.frostytrix.fletcherstrestle.material.BowRiserDef;
import net.frostytrix.fletcherstrestle.material.BowStringDef;
import net.frostytrix.fletcherstrestle.material.Materials;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class ModularBowItem extends BowItem {

    public ModularBowItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        if (enchantment.is(ModEnchantments.PHOTOSYNTHESIS)) {
            BowAssembly assembly = stack.get(ModDataComponents.BOW_ASSEMBLY.get());
            if (assembly != null) {
                return canPhotosynthesize(assembly);
            }
        }
        return super.supportsEnchantment(stack, enchantment);
    }

    /**
     * Photosynthesis needs living wood: a non-metal riser and Overworld limbs. A
     * composite checks both woods. Used by the enchanting check and the daylight
     * repair tick.
     */
    public static boolean canPhotosynthesize(BowAssembly assembly) {
        if (Materials.bowRiser(assembly.riserMaterial()).stats().metal()) {
            return false;
        }
        // The composite blend only keeps photosynthetic when both woods have it.
        return net.frostytrix.fletcherstrestle.material.CompositeLimb.stats(assembly).photosynthetic();
    }

    /**
     * Ticks after full draw in which a release still counts as a Snap Shot. About
     * a third of a second: generous enough to hit on purpose, tight enough that
     * holding the draw forfeits it.
     */
    private static final int SNAP_SHOT_WINDOW = 6;

    /**
     * Set for the length of one release when it's a Snap Shot, so the projectile
     * hooks that vanilla calls mid-release can read it. Server thread only.
     */
    private static final ThreadLocal<Boolean> SNAP_SHOT = ThreadLocal.withInitial(() -> false);

    private static boolean isSnapShot(Player player, int chargeTicks, float fullDraw) {
        return net.frostytrix.fletcherstrestle.progression.ArcheryProgression.hasCapstone(
                        player, net.frostytrix.fletcherstrestle.progression.ArcherySkill.DRAW)
                && chargeTicks >= fullDraw && chargeTicks <= fullDraw + SNAP_SHOT_WINDOW;
    }

    @Override
    protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean isCrit) {
        Projectile projectile = super.createProjectile(level, shooter, weapon, ammo, isCrit);
        if (weapon != null && projectile instanceof AbstractArrow arrow) {
            applyAssembly(shooter, weapon, arrow);
        }
        return projectile;
    }

    /**
     * Skeletons and other bow mobs don't go through {@link #createProjectile}: they
     * build their arrow themselves and hand it here. Players also pass through here
     * (vanilla's {@code createProjectile} calls it), so player arrows are skipped to
     * keep the parts from applying twice.
     */
    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack projectileStack, ItemStack weaponStack) {
        AbstractArrow result = super.customArrow(arrow, projectileStack, weaponStack);
        if (result.getOwner() instanceof LivingEntity owner && !(owner instanceof Player)) {
            applyAssembly(owner, weaponStack, result);
        }
        return result;
    }

    /** Puts the bow's parts into a freshly made arrow: damage, crit roll, traits and on-fire effects. */
    private static void applyAssembly(LivingEntity shooter, ItemStack weapon, AbstractArrow arrow) {
        BowAssembly assembly = weapon.get(ModDataComponents.BOW_ASSEMBLY.get());
        if (assembly == null) {
            return;
        }
        BowLimbDef limb = net.frostytrix.fletcherstrestle.material.CompositeLimb.effective(assembly);
        BowRiserDef riser = Materials.bowRiser(assembly.riserMaterial());
        BowStringDef string = Materials.bowString(assembly.stringMaterial());

        // Damage.
        arrow.setBaseDamage(arrow.getBaseDamage() * limb.stats().damageMultiplier());
        if (SNAP_SHOT.get()) {
            arrow.setBaseDamage(arrow.getBaseDamage() * 1.1);
        }

        // Archery skill: crit chance.
        if (shooter instanceof net.minecraft.world.entity.player.Player p) {
            net.frostytrix.fletcherstrestle.progression.ArcheryProgression.rollCrit(p, arrow);
        }

        // Amphibious lives on stats, not effects.
        if (limb.stats().amphibious()) {
            arrow.getPersistentData().putBoolean("fletcherstrestle:amphibious", true);
        }

        // --- ON-FIRE EFFECTS: ignite (crimson), no-gravity (warped),
        //     flag-set (spruce punch, copper conductive), …
        limb.effects().forEach(e -> e.onProjectileFired(shooter, weapon, arrow));
        riser.effects().forEach(e -> e.onProjectileFired(shooter, weapon, arrow));
        string.effects().forEach(e -> e.onProjectileFired(shooter, weapon, arrow));
    }

    @Override
    protected void shootProjectile(LivingEntity shooter, Projectile projectile, int index, float velocity, float inaccuracy, float angle, @Nullable LivingEntity target) {
        ItemStack bowStack = shooter.getUseItem();
        if (bowStack.isEmpty()) bowStack = shooter.getMainHandItem(); // Fallback for edge cases

        BowAssembly assembly = bowStack.get(ModDataComponents.BOW_ASSEMBLY.get());
        // getPickResult() is null for a plain vanilla Arrow (only our
        // ModularArrowEntity overrides it), so a vanilla or creative-default
        // arrow would NPE here and cancel the whole shot. Guard it.
        ItemStack pickResult = projectile.getPickResult();
        ArrowAssembly Assembly = pickResult != null
                ? pickResult.get(ModDataComponents.ARROW_ASSEMBLY.get())
                : null;
        float finalVelocity = velocity;
        float finalInaccuracy = inaccuracy;

        if (assembly != null) {
            BowStringDef string = Materials.bowString(assembly.stringMaterial());
            BowRiserDef riser = Materials.bowRiser(assembly.riserMaterial());
            // Fletching can be null if the ammo isn't a modular arrow.
            float fletchInacc = Assembly != null
                    ? Materials.arrowFletching(Assembly.fletching()).stats().inaccuracyMultiplier()
                    : 1.0f;

            // Velocity and spread.
            finalVelocity = velocity * string.stats().velocityMultiplier();
            finalInaccuracy = inaccuracy * riser.stats().inaccuracyMultiplier() * fletchInacc;
        }

        // Archery skill: steadier aim with level.
        if (shooter instanceof net.minecraft.world.entity.player.Player p) {
            finalInaccuracy *= net.frostytrix.fletcherstrestle.progression.ArcheryProgression.inaccuracyMultiplier(p);
            // Capstones: a Snap Shot or a dead-calm archer puts it exactly where they look.
            if (SNAP_SHOT.get() || net.frostytrix.fletcherstrestle.progression.DeadCalm.isCalm(p)) {
                finalInaccuracy = 0.0f;
            }
        }

        super.shootProjectile(shooter, projectile, index, finalVelocity, finalInaccuracy, angle, target);
    }


    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);

        BowAssembly assembly = stack.get(ModDataComponents.BOW_ASSEMBLY.get());

        if (assembly == null) {
            tooltipComponents.add(Component.translatable("gui.fletcherstrestle.unfinished_bow").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
            return;
        }

        net.frostytrix.fletcherstrestle.component.MakersStamp.appendTooltip(stack, tooltipComponents);

        if (!Screen.hasShiftDown()) {
            tooltipComponents.add(Component.translatable("gui.fletcherstrestle.hold_shift")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            return;
        }

        tooltipComponents.add(Component.translatable("gui.fletcherstrestle.assembly_parts").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        // A composite names both woods, so the tooltip never hides half of what
        // the bow is actually made from.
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
    }


    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entityLiving, int timeLeft) {
        if (!(entityLiving instanceof Player player)) return;
        BowAssembly assembly = stack.get(ModDataComponents.BOW_ASSEMBLY.get());

        // Quiver swap: put the selected arrows where vanilla looks for ammo.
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

                // Take from the selected slot, or the next one that still has
                // arrows. Without this fallback a quiver goes dead the moment
                // the selected slot empties, even with arrows in other slots.
                int usable = firstUsableSlot(list, selected);
                if (usable >= 0) {
                    if (usable != selected) {
                        invStack.set(ModDataComponents.QUIVER_SELECTED_SLOT.get(), usable);
                    }
                    quiverInvSlot = i;
                    quiverStack = invStack;
                    quiverSelectedIdx = usable;
                    extractedArrow = list.get(usable).copy();
                    break;
                }
            }
        }

        // SWAP: Temporarily place the selected arrow directly into the player's inventory
        if (quiverInvSlot != -1) {
            player.getInventory().setItem(quiverInvSlot, extractedArrow);
        }

        // Vanilla firing.
        // Vanilla finds the arrow we just placed, shoots it, and consumes it.
        int chargeTicks = this.getUseDuration(stack, entityLiving) - timeLeft;
        // Archery skill: faster draw shrinks the effective draw time.
        float customDrawTime = getDrawTime(stack)
                * net.frostytrix.fletcherstrestle.progression.ArcheryProgression.drawMultiplier(player);
        int scaledCharge = (int) ((chargeTicks / customDrawTime) * 20.0f);
        int fakeTimeLeft = this.getUseDuration(stack, entityLiving) - scaledCharge;

        boolean snapShot = !level.isClientSide() && isSnapShot(player, chargeTicks, customDrawTime);
        SNAP_SHOT.set(snapShot);
        try {
            release(stack, level, player, fakeTimeLeft, assembly);
        } finally {
            SNAP_SHOT.set(false);
        }
        if (snapShot && level instanceof net.minecraft.server.level.ServerLevel serverLevel
                && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            // Feedback: a glint off the string and a chime for the archer.
            var muzzle = player.getEyePosition().add(player.getLookAngle().scale(0.8));
            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                    muzzle.x, muzzle.y, muzzle.z, 5, 0.05, 0.05, 0.05, 0.02);
            serverPlayer.playNotifySound(net.frostytrix.fletcherstrestle.sound.ModSounds.CAPSTONE.get(),
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.4f);
        }

        // Put the quiver back.
        if (quiverInvSlot != -1) {
            // Get the arrow back (it might be shrunken by 1 now)
            ItemStack modifiedArrow = player.getInventory().getItem(quiverInvSlot);

            // Put it back inside the Quiver's container
            List<ItemStack> list = ModularQuiverItem.getQuiverContents(quiverStack);
            list.set(quiverSelectedIdx, modifiedArrow.isEmpty() ? ItemStack.EMPTY : modifiedArrow);

            // Quick Nock: move to the next loaded arrow type after every shot,
            // so an enchanted bow cycles through the quiver as you fire.
            if (hasEnchant(level, stack, net.frostytrix.fletcherstrestle.enchantment.ModEnchantments.QUICK_NOCK)) {
                int next = firstUsableSlot(list, quiverSelectedIdx + 1);
                if (next >= 0) {
                    quiverStack.set(ModDataComponents.QUIVER_SELECTED_SLOT.get(), next);
                }
            }
            // Saved after the selection moves: a Sorting quiver tidies as it saves
            // and carries the selection along with the arrow it points at.
            ModularQuiverItem.saveQuiverContents(quiverStack, list);

            // SWAP: Put the Quiver back into the player's inventory
            player.getInventory().setItem(quiverInvSlot, quiverStack);
        }

        // Release effects on the shooter.
        if (assembly != null) {
            BowLimbDef limb = net.frostytrix.fletcherstrestle.material.CompositeLimb.effective(assembly);
            BowRiserDef riser = Materials.bowRiser(assembly.riserMaterial());
            BowStringDef string = Materials.bowString(assembly.stringMaterial());

            // Effects that target the shooter (acacia speed buff) or
            // anything else attached to a limb/riser/string def with an
            // onBowRelease handler.
            limb.effects().forEach(e -> e.onBowRelease(player, stack));
            riser.effects().forEach(e -> e.onBowRelease(player, stack));
            string.effects().forEach(e -> e.onBowRelease(player, stack));

            int durCost = string.stats().durabilityCost();
            if (durCost > 1) {
                stack.hurtAndBreak(durCost - 1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
            }
        }
    }

    /**
     * Vanilla's {@code BowItem.releaseUsing}, except that the release sound comes
     * from the string.
     */
    private void release(ItemStack stack, Level level, Player player, int timeLeft, @Nullable BowAssembly assembly) {
        ItemStack ammo = player.getProjectile(stack);
        if (ammo.isEmpty()) return;

        int charge = this.getUseDuration(stack, player) - timeLeft;
        charge = net.neoforged.neoforge.event.EventHooks.onArrowLoose(stack, level, player, charge, true);
        if (charge < 0) return;

        float power = getPowerForTime(charge);
        if (power < 0.1f) return;

        List<ItemStack> projectiles = draw(stack, ammo, player);
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel && !projectiles.isEmpty()) {
            this.shoot(serverLevel, player, player.getUsedItemHand(), stack, projectiles,
                    power * 3.0F, 1.0F, power == 1.0F, null);
        }
        if (!level.isClientSide()) {
            net.frostytrix.fletcherstrestle.sound.WorkshopSounds.playRelease(level, player, assembly, power);
        }
        player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
    }

    /**
     * The first slot at or after {@code from} (wrapping) that holds arrows, or
     * -1 when the quiver is empty.
     */
    private static int firstUsableSlot(List<ItemStack> contents, int from) {
        if (contents.isEmpty()) {
            return -1;
        }
        int size = contents.size();
        int start = Math.floorMod(from, size);
        for (int step = 0; step < size; step++) {
            int idx = (start + step) % size;
            ItemStack candidate = contents.get(idx);
            if (!candidate.isEmpty() && candidate.getItem() instanceof net.minecraft.world.item.ArrowItem) {
                return idx;
            }
        }
        return -1;
    }

    /** True when the stack carries the given enchantment. */
    private static boolean hasEnchant(Level level, ItemStack stack,
                                      net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
        return enchantLevel(level, stack, key) > 0;
    }

    /** Level of the given enchantment on the stack, or 0. */
    public static int enchantLevel(Level level, ItemStack stack,
                                   net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
        var registry = level.registryAccess()
                .registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        return registry.getHolder(key)
                .map(stack::getEnchantmentLevel)
                .orElse(0);
    }

    public float getDrawTime(ItemStack stack) {
        BowAssembly assembly = stack.get(ModDataComponents.BOW_ASSEMBLY.get());

        if (assembly != null) {
            float baseTime = net.frostytrix.fletcherstrestle.material.CompositeLimb.stats(assembly).drawTimeTicks();

            float tuning = Math.max(0.2f, assembly.tuning());

            return baseTime / tuning;
        }

        return 20.0f; // Vanilla standard fallback
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        BowAssembly assembly = stack.get(ModDataComponents.BOW_ASSEMBLY.get());
        if (assembly != null) {
            return Materials.bowRiser(assembly.riserMaterial()).stats().maxDurability();
        }
        return super.getMaxDamage(stack);
    }


    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int count) {
        super.onUseTick(level, livingEntity, stack, count);

        if (livingEntity instanceof Player player) {
            BowAssembly assembly = stack.get(ModDataComponents.BOW_ASSEMBLY.get());
            if (assembly != null) {
                BowLimbDef limb = net.frostytrix.fletcherstrestle.material.CompositeLimb.effective(assembly);

                if (limb.stats().givesSlowFalling() && !player.onGround()) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 2, 2, false, false, true));
                }

                int ticksDrawn = this.getUseDuration(stack, player) - count;
                float maxDrawTime = getDrawTime(stack)
                        * net.frostytrix.fletcherstrestle.progression.ArcheryProgression.drawMultiplier(player);

                // A shaky string (flax) jitters the aim if the player overdraws. The
                // AIM skill elongates the grace period before the shake kicks in.
                int flaxGrace = net.frostytrix.fletcherstrestle.progression.ArcheryProgression.flaxGraceTicks(player);
                if (Materials.bowString(assembly.stringMaterial()).stats().overdrawShake() && ticksDrawn > (maxDrawTime + flaxGrace)
                        && !net.frostytrix.fletcherstrestle.progression.DeadCalm.isCalm(player)) {
                    player.setYRot(player.getYRot() + (level.random.nextFloat() - 0.5F) * 3.0F);
                    player.setXRot(player.getXRot() + (level.random.nextFloat() - 0.5F) * 3.0F);
                }
            }
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity,
                              int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide) {
            // Keeps the baked Tinker's Mark bonus in step with the enchantment,
            // including when it is removed at a grindstone.
            net.frostytrix.fletcherstrestle.enchantment.TinkersMark.reconcile(level, stack);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Check if the player has a normal arrow in their open inventory
        boolean hasNormalArrow = !player.getProjectile(stack).isEmpty();

        // Check if the player has a Quiver with an arrow selected
        boolean hasQuiverArrow = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack invStack = player.getInventory().getItem(i);
            if (invStack.getItem() instanceof ModularQuiverItem) {
                int selected = invStack.getOrDefault(ModDataComponents.QUIVER_SELECTED_SLOT.get(), 0);
                List<ItemStack> list = ModularQuiverItem.getQuiverContents(invStack);

                // The selected slot has an arrow.
                if (selected >= 0 && selected < list.size() && !list.get(selected).isEmpty() && list.get(selected).getItem() instanceof net.minecraft.world.item.ArrowItem) {
                    hasQuiverArrow = true;
                    break;
                }
            }
        }

        // If they are in Survival and have NO ammo anywhere, block the shot.
        if (!player.getAbilities().instabuild && !hasNormalArrow && !hasQuiverArrow) {
            return InteractionResultHolder.fail(stack);
        } else {
            // Otherwise start drawing.
            player.startUsingItem(hand);
            if (!level.isClientSide()) {
                net.frostytrix.fletcherstrestle.sound.WorkshopSounds.playDraw(level, player, getDrawTime(stack));
            }
            return InteractionResultHolder.consume(stack);
        }
    }
}
