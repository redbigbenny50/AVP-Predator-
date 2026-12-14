package com.predator.common.gameplay.item.combistick;

import com.predator.common.gameplay.entity.projectile.CombiStickProjectile;
import com.predator.common.registry.init.PredatorDataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The combi stick, a collapsible spear. It extends when held (combi.open, then combi.loop) and collapses when put away;
 * left-click stabs (swipe, swipe, stab combo) and a right-click hold throws, like a trident. The state lives on the
 * stack as a data component, so it survives being dropped, stored or handed to a yautja.
 */
public class CombiStickItem extends Item {

    /** Matches combi.open's 0.25 s. Attacks are refused until it elapses, so the blades are out before they cut. */
    public static final int OPEN_TICKS = 5;

    /** Matches combi.close's 0.17 s, rounded up. */
    public static final int CLOSE_TICKS = 4;

    /** Minimum hold before a throw is allowed, so a tap does not launch it; 10 ticks, as vanilla's trident. */
    private static final int THROW_WINDUP_TICKS = 10;

    /**
     * Ticks before it can be thrown again. Stands in for a trident's natural limit of losing it (matters in creative).
     */
    private static final int THROW_COOLDOWN_TICKS = 20;

    private static final float THROW_SPEED = 2.5F;

    /**
     * When each extending stick started, so the OPENING state can time out into EXTENDED. Transient, not a data
     * component (no reason to save or sync it); weak keys so a dropped stack does not pin an entry.
     */
    private static final Map<ItemStack, Integer> openedAtTick = new WeakHashMap<>();

    /**
     * Damage modifier: 11 total with the player's base 1, above a trident's 9 and the worshipper spears (veritanium 9,
     * xeno 10, see {@link SpearItem}).
     */
    private static final float ATTACK_DAMAGE = 10.0F;

    /**
     * Speed modifier: -3.0 gives 1.0 attacks/sec, a ~20 tick swing, mid-range for the reference spear mod's spears
     * (0.85 to 1.20/sec, set in its registration code, not its weapon_attributes jsons).
     */
    private static final float ATTACK_SPEED = -3.0F;

    public CombiStickItem() {
        this(ATTACK_DAMAGE, ATTACK_SPEED);
    }

    /**
     * For the worshipper spears ({@link SpearItem}): every combi-stick mechanic (the mixins all test
     * {@code instanceof CombiStickItem}) with their own damage and swing speed.
     *
     * @param attackDamage the item's damage modifier; the tooltip shows this + 1 (the player's base)
     * @param attackSpeed  the speed modifier; attacks per second = 4 + this
     */
    protected CombiStickItem(float attackDamage, float attackSpeed) {
        // The attack speed is what makes the stab readable: at the bare-hand 4/sec the thrust is over in about one
        // tick.
        // Damage is set too, because supplying a modifier list replaces the defaults.
        super(
            new Item.Properties()
                .stacksTo(1)
                .durability(512)
                .fireResistant()
                .attributes(
                    ItemAttributeModifiers.builder()
                        .add(
                            Attributes.ATTACK_DAMAGE,
                            new AttributeModifier(
                                BASE_ATTACK_DAMAGE_ID,
                                attackDamage,
                                AttributeModifier.Operation.ADD_VALUE
                            ),
                            EquipmentSlotGroup.MAINHAND
                        )
                        .add(
                            Attributes.ATTACK_SPEED,
                            new AttributeModifier(
                                BASE_ATTACK_SPEED_ID,
                                attackSpeed,
                                AttributeModifier.Operation.ADD_VALUE
                            ),
                            EquipmentSlotGroup.MAINHAND
                        )
                        .build()
                )
        );
    }

    /** {@return the stick's current mechanical state, defaulting to collapsed} */
    public static CombiStickState stateOf(ItemStack stack) {
        // The worshipper spears are fixed-length: always extended. Answered here so no caller needs to know.
        if (stack.getItem() instanceof SpearItem) {
            return CombiStickState.EXTENDED;
        }

        return stack.getOrDefault(PredatorDataComponents.COMBI_STICK_STATE.get(), CombiStickState.COLLAPSED);
    }

    public static void setState(ItemStack stack, CombiStickState state) {
        stack.set(PredatorDataComponents.COMBI_STICK_STATE.get(), state);
    }

    /**
     * Advances the extend/retract state for a stack held by any living thing: extends when in hand, collapses when not.
     * Public so a yautja can call it each tick for its main hand; vanilla only runs {@code inventoryTick} for players.
     */
    public static void tickState(ItemStack stack, Level level, LivingEntity holder, boolean inHand) {
        var state = stateOf(stack);

        if (inHand && state == CombiStickState.COLLAPSED) {
            setState(stack, CombiStickState.OPENING);
            openedAtTick.put(stack, holder.tickCount);
            level.playSound(null, holder.getX(), holder.getY(), holder.getZ(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 0.7F, 0.8F);
        } else if (inHand && state == CombiStickState.OPENING) {
            // Advance OPENING to EXTENDED once the open clip is done; canAttack() is false until then.
            // The start tick isn't saved: a stick loaded mid-open (relog, restart, chunk reload) starts its count now
            // rather than counting from "now" every tick and never opening.
            var since = holder.tickCount - openedAtTick.computeIfAbsent(stack, key -> holder.tickCount);

            if (since >= OPEN_TICKS) {
                setState(stack, CombiStickState.EXTENDED);
                openedAtTick.remove(stack);
            }
        } else if (!inHand && (state == CombiStickState.EXTENDED || state == CombiStickState.OPENING)) {
            // Straight to COLLAPSED rather than through CLOSING: only the holder's tick could advance a close.
            setState(stack, CombiStickState.COLLAPSED);
        }
    }

    @Override
    public void inventoryTick(
        @NotNull ItemStack stack,
        @NotNull Level level,
        @NotNull net.minecraft.world.entity.Entity entity,
        int slot,
        boolean selected
    ) {
        if (level.isClientSide || !(entity instanceof LivingEntity holder)) {
            return;
        }

        tickState(stack, level, holder, selected || holder.getOffhandItem() == stack);
    }

    /** SPEAR, so the throw gets the trident wind-up pose, which shows a throw is charging. */
    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.SPEAR;
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return 72000;
    }

    /** Ticks of hold for a full-power throw. */
    public static final int FULL_CHARGE_TICKS = 20;

    /**
     * The throw is a right-click hold (vanilla's use-hold). The worn gauntlet does not fire while it is held: the stick
     * is in BLOCKS_GAUNTLET_FIRE.
     */
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        var stack = player.getItemInHand(hand);

        if (hand != InteractionHand.MAIN_HAND || !isExtendedInHand(player)) {
            return InteractionResultHolder.pass(stack);
        }

        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return InteractionResultHolder.fail(stack);
        }

        // Riptide: like TridentItem.use, refuse to start the hold out of water and rain.
        if (
            net.minecraft.world.item.enchantment.EnchantmentHelper.getTridentSpinAttackStrength(stack, player) > 0.0F &&
                !player.isInWaterOrRain()
        ) {
            return InteractionResultHolder.fail(stack);
        }

        player.startUsingItem(hand);

        return InteractionResultHolder.consume(stack);
    }

    /**
     * Enchantable at the enchanting table (the vanilla default of 0 offers nothing). 11 is the veritanium tier's value
     * in PredatorTiers; the worshipper spears inherit it.
     */
    @Override
    public int getEnchantmentValue() {
        return 11;
    }

    @Override
    public void releaseUsing(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity, int remaining) {
        if (!(entity instanceof Player player)) {
            return;
        }

        // Riptide runs before the client-side return and on both sides, as in TridentItem.releaseUsing: the launch
        // moves
        // the player, and player movement is decided by the client.
        var spin = net.minecraft.world.item.enchantment.EnchantmentHelper.getTridentSpinAttackStrength(stack, player);

        if (spin > 0.0F) {
            riptide(stack, level, player, spin, getUseDuration(stack, entity) - remaining);

            return;
        }

        if (level.isClientSide) {
            return;
        }

        // A short wind-up so a tap does not throw.
        if (getUseDuration(stack, entity) - remaining < THROW_WINDUP_TICKS) {
            return;
        }

        // Power scales with the hold (1.6 to 3.0). As with a trident, the slot empties for the flight (except in
        // creative).
        var held = Mth.clamp(getUseDuration(stack, entity) - remaining, 0, FULL_CHARGE_TICKS);
        var power = 1.6F + 1.4F * (held / (float) FULL_CHARGE_TICKS);
        // Only on a successful throw: a refused (too short) hold must not lock the weapon.
        player.getCooldowns().addCooldown(stack.getItem(), THROW_COOLDOWN_TICKS);

        var spear = createProjectile(level, player, stack.copy());

        spear.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, power, 1.0F);

        if (player.getAbilities().instabuild) {
            spear.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.CREATIVE_ONLY;
        } else {
            player.getInventory().removeItem(stack);
        }

        level.addFreshEntity(spear);
        level.playSound(
            null,
            player.getX(),
            player.getY(),
            player.getZ(),
            SoundEvents.TRIDENT_THROW.value(),
            SoundSource.PLAYERS,
            1.0F,
            1.0F
        );
        player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
    }

    /**
     * The Riptide launch, copied from vanilla {@code TridentItem.releaseUsing}: same hold, water-or-rain rule,
     * durability cost, push, 20-tick spin, hop and sound. A Riptide spear does not throw. Spin damage is the holder's
     * own attack damage less 1 (vanilla passes a fixed 8), so each spear keeps its damage. CombiStickDelayedStrike lets
     * a spinning player's hit through undelayed.
     */
    private void riptide(ItemStack stack, Level level, Player player, float spin, int heldTicks) {
        if (heldTicks < THROW_WINDUP_TICKS || !player.isInWaterOrRain()) {
            return;
        }

        var sound = net.minecraft.world.item.enchantment.EnchantmentHelper.pickHighestLevel(
            stack,
            net.minecraft.world.item.enchantment.EnchantmentEffectComponents.TRIDENT_SOUND
        ).orElse(SoundEvents.TRIDENT_THROW);

        if (!level.isClientSide) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
        }

        player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));

        var yaw = player.getYRot();
        var pitch = player.getXRot();
        var x = -Mth.sin(yaw * Mth.DEG_TO_RAD) * Mth.cos(pitch * Mth.DEG_TO_RAD);
        var y = -Mth.sin(pitch * Mth.DEG_TO_RAD);
        var z = Mth.cos(yaw * Mth.DEG_TO_RAD) * Mth.cos(pitch * Mth.DEG_TO_RAD);
        var length = Mth.sqrt(x * x + y * y + z * z);

        x *= spin / length;
        y *= spin / length;
        z *= spin / length;

        var spinDamage = Math.max(1.0F, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) - 1.0F);

        player.push(x, y, z);
        player.startAutoSpinAttack(20, spinDamage, stack);

        if (player.onGround()) {
            player.move(net.minecraft.world.entity.MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0D, 1.1999999F, 0.0D));
        }

        level.playSound(null, player, sound.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** The thrown entity for this weapon; the worshipper spears return their own. */
    protected CombiStickProjectile createProjectile(Level level, LivingEntity thrower, ItemStack stack) {
        return new CombiStickProjectile(level, thrower, stack);
    }

    /**
     * {@return whether this player is holding an extended combi stick in the main hand} A collapsed baton neither stabs
     * nor throws, so the charge handler and the pose gate on this.
     */
    public static boolean isExtendedInHand(net.minecraft.world.entity.player.Player player) {
        var held = player.getMainHandItem();

        return held.getItem() instanceof CombiStickItem && stateOf(held).canAttack();
    }

    // The stab is vanilla's left-click attack; the throw is the right-click use-hold in use()/releaseUsing().
}
