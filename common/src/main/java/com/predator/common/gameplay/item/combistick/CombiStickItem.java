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
 * The combi stick — a collapsible spear.
 * <h2>His spec</h2> "when you equip it you play the combi.open animation, when its equipped it does the combi.loop, you
 * put it away too fast for the close to be noticeable but if possible play combi.close when you put it away." Two
 * attacks, a swipe and a stab, the stab dealing knockback, combined like the punches: swipe, swipe, stab.
 * <h2>⚠⚠ THE STATE LIVES ON THE STACK, NOT ON THE HOLDER</h2> A data component rather than a field or a map: it
 * survives being dropped, put in a chest, handed to another player and picked up by a yautja. A collapsed stick that
 * "remembered" being extended because the last holder had it out would be an invisible desync between the model and the
 * damage it deals.
 * <h2>Why it extends on equip rather than on use</h2> ⚠ Right-click is the THROW, matching the trident and the
 * shuriken. If right-click also had to extend it, the first click of every fight would be wasted — so holding it is
 * what opens it, and that is also what his spec asks for.
 */
public class CombiStickItem extends Item {

    /** ⚠ Matches combi.open's 0.25s. Attacks are refused until it elapses, so the blades are out before they cut. */
    public static final int OPEN_TICKS = 5;

    /** Matches combi.close's 0.17s. */
    public static final int CLOSE_TICKS = 4;

    /** Ticks of wind-up before a throw releases, so a tap does not launch it. */
    /**
     * Minimum hold before a throw is allowed.
     * <p>
     * ⚠⚠ TEN, TO MATCH THE TRIDENT. Vanilla's trident refuses a throw under 10 ticks of draw; this was FIVE, so the
     * combi stick could be thrown twice as fast as the weapon it is modelled on — [stated] "In creative you can repeat
     * throw combi sticks faster than tridents".
     */
    private static final int THROW_WINDUP_TICKS = 10;

    /**
     * Ticks before it can be thrown again.
     * <p>
     * 🚨🚨 NOTHING EVER SET A COOLDOWN. The use() check for one has always been there, but no code path armed it, so it
     * could never fire — in creative, where the stick is not consumed, that meant unlimited throws at click speed. A
     * trident is rate-limited by losing it; this needs a real cooldown to stand in for that.
     */
    private static final int THROW_COOLDOWN_TICKS = 20;

    private static final float THROW_SPEED = 2.5F;

    /**
     * When each extending stick started, so the OPENING state can time out into EXTENDED.
     * <p>
     * ⚠ Not a data component: this is transient timing that nobody needs on disk or over the wire, and writing a
     * component every tick during the extend would sync the stack five times for nothing. ⚠ Weak keys, so a dropped or
     * destroyed stack does not pin an entry.
     */
    private static final Map<ItemStack, Integer> openedAtTick = new WeakHashMap<>();

    /**
     * [stated] Oct 29: it hit far softer than a trident - raise it to at least a trident's and a bit higher. A trident
     * is 9 total (8 + the player's base 1).
     * <p>
     * [stated] Nov 8: "raise the combi stick to 11" - 11 total (10 + 1), above the two worshipper spears: the
     * veritanium spear 9 and the xeno spear 10 (see {@link SpearItem}). It was 10 (9 + 1).
     */
    private static final float ATTACK_DAMAGE = 10.0F;

    /**
     * ⚠⚠ TAKEN FROM THE REFERENCE JAR, not from the trident. Its {@code registerSpearRaw} builds the modifier as
     * {@code attackSpeed - 4.0}, so the literals at its call sites are attacks-per-second directly:
     *
     * <pre>
     *   copper_spear    0.85/sec   modifier -3.15
     *   electrum_spear  1.05/sec   modifier -2.95
     *   dragon_spear    1.20/sec   modifier -2.80
     *   enderite_spear  1.20/sec   modifier -2.80
     * </pre>
     *
     * -3.0 puts the combi stick at 1.0/sec — the middle of their own range, a ~20 tick swing.
     * <p>
     * ⚠ The weapon_attributes jsons only say {@code "parent": "bettercombat:spear"}, so the numbers are NOT there; they
     * are in the registration code, which is where I finally read them.
     */
    private static final float ATTACK_SPEED = -3.0F;

    public CombiStickItem() {
        this(ATTACK_DAMAGE, ATTACK_SPEED);
    }

    /**
     * Nov 8 - for the worshipper spears ({@link SpearItem}): every combi-stick mechanic (left-click stab combo,
     * right-click charged throw, the poses and swing timing in the mixins, which all test
     * {@code instanceof CombiStickItem}) with their own damage and swing speed.
     *
     * @param attackDamage the item's damage modifier; the tooltip shows this + 1 (the player's base)
     * @param attackSpeed  the speed modifier; attacks per second = 4 + this
     */
    protected CombiStickItem(float attackDamage, float attackSpeed) {
        // ⚠⚠ THE ATTACK SPEED IS WHAT MAKES THE STAB READABLE. With no attribute at all the combi stick swung at
        // the BARE-HAND rate of 4/sec, so a whole swing lasted ~5 ticks and the ported thrust — a squared ramp
        // across 5%-20% of it — was over in about ONE tick. The animation was correct; there was no time to see it.
        //
        // ⚠ -2.9 matches the vanilla TRIDENT (1.1 attacks/sec, ~18 tick swing), which is the closest weapon in
        // reach and weight and is what the reference spear mod's own weapons sit near.
        // ⚠ Damage is set alongside it because supplying an attribute modifier list REPLACES the defaults; setting
        // speed alone would silently drop the item to 1 damage.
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
        // Nov 8 - the worshipper spears are fixed-length: always out, never collapsed, nothing to telescope. Answered
        // here, where every caller (mixins, yautja AI, renderers) already asks, so none of them needs to know.
        if (stack.getItem() instanceof SpearItem) {
            return CombiStickState.EXTENDED;
        }

        return stack.getOrDefault(PredatorDataComponents.COMBI_STICK_STATE.get(), CombiStickState.COLLAPSED);
    }

    public static void setState(ItemStack stack, CombiStickState state) {
        stack.set(PredatorDataComponents.COMBI_STICK_STATE.get(), state);
    }

    /**
     * ⚠ Extends the moment it is held and collapses when it is not.
     * <p>
     * {@code inventoryTick} is the only hook that fires for a stack sitting in a hand, which is what "when you equip
     * it" means — there is no equip event for a hotbar slot.
     */
    /**
     * Advances the extend/retract state for a stack held by ANY living thing.
     * <p>
     * 🚨🚨 PULLED OUT OF inventoryTick SO A YAUTJA CAN CALL IT. Vanilla only ever runs {@code inventoryTick} for items
     * in a PLAYER's inventory — a mob's held item is never ticked. So a combi stick handed to a yautja stayed in
     * whatever state it arrived in, which from the creative menu is COLLAPSED, forever: the throw goal requires an
     * extended stick and quietly refused every time. [stated] "it didnt even try to throw the combi stick so it must
     * not know its also a distance weapon." It knew; the stick was simply never opened. The yautja now calls this each
     * tick for its main hand, exactly as the player's inventory does.
     */
    public static void tickState(ItemStack stack, Level level, LivingEntity holder, boolean inHand) {
        var state = stateOf(stack);

        if (inHand && state == CombiStickState.COLLAPSED) {
            setState(stack, CombiStickState.OPENING);
            openedAtTick.put(stack, holder.tickCount);
            level.playSound(null, holder.getX(), holder.getY(), holder.getZ(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 0.7F, 0.8F);
        } else if (inHand && state == CombiStickState.OPENING) {
            // ⚠⚠ SOMETHING HAS TO ADVANCE OPENING -> EXTENDED OR IT NEVER ATTACKS. The open clip is 5 ticks of
            // telescoping and canAttack() is false throughout, so without this the stick extends visually and
            // then stays permanently unusable — a bug that looks like the attack code is broken rather than
            // the state machine.
            var since = holder.tickCount - openedAtTick.getOrDefault(stack, holder.tickCount);

            if (since >= OPEN_TICKS) {
                setState(stack, CombiStickState.EXTENDED);
                openedAtTick.remove(stack);
            }
        } else if (!inHand && (state == CombiStickState.EXTENDED || state == CombiStickState.OPENING)) {
            // ⚠ Straight to COLLAPSED rather than through CLOSING: nobody is looking at a stack that has left the
            // hand, and leaving it mid-close would strand it in a state that only the holder's tick can advance.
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

    /**
     * ⚠ SPEAR, so the throw gets the trident wind-up for free — the same choice the shuriken uses. The pose is what
     * tells the player a throw is charging; without it, holding right-click looks like nothing is happening.
     */
    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.SPEAR;
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return 72000;
    }

    /**
     * Throws the spear.
     * <p>
     * ⚠⚠ THE SLOT DOES EMPTY FOR THE FLIGHT, AND THAT IS THE LOYALTY BEHAVIOUR, NOT A DEPARTURE FROM IT. Vanilla's
     * trident does the same — {@code Inventory.removeItem} on release, and Loyalty flies it back and re-adds it. The
     * player never LOSES the spear, which is what "it has loyalty on it already" buys, but they are without it
     * mid-flight.
     * <p>
     * ⚠ Keeping the stack in hand instead would mean a spear visibly in the hand AND in the air at once, and would let
     * a player fill the sky with them. If that IS what you want, this is the method to change.
     * <p>
     * ⚠ The yautja does NOT go through here. It builds a fresh stack and never touches its hand, exactly as vanilla's
     * Drowned does with its trident.
     */
    /** Ticks of hold for a full-power throw. */
    public static final int FULL_CHARGE_TICKS = 20;

    /**
     * ⚠⚠ THE THROW IS A RIGHT-CLICK HOLD NOW. [stated] "we need to make the combistick stab with left click and throw
     * holding down right click." It was a LEFT-click hold, which needed a hand-polled input handler, a Minecraft mixin
     * and a packet, because vanilla has no left-hold API. Right click IS vanilla's use-hold, so all of that is deleted
     * and this is the whole trigger.
     * <p>
     * ⚠ THE GAUNTLET WILL NOT FIRE WHILE THIS IS HELD, and that is accepted — [stated] "which means the gauntlet wont
     * work with it anymore." The stick is also kept in BLOCKS_GAUNTLET_FIRE so the worn gauntlet never steals the click
     * on the ticks this one passes.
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

        // Nov 27 - Riptide. Vanilla's TridentItem.use (read from its bytecode) refuses to start the hold when the
        // trident has a spin-attack strength and the player is not in water or rain; a Riptide spear does the same.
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
     * Nov 27 - [stated] the combi stick and the other spears "should be" enchantable. They already sat in the trident
     * and durability enchantable tags, so books on an anvil worked, but the ENCHANTING TABLE offered nothing: checked
     * in vanilla's bytecode, {@code EnchantmentHelper.getEnchantmentCost} and {@code selectEnchantment} both return
     * nothing when this is 0, and {@code Item} returns 0 unless overridden (a trident overrides it to 1). 11 is the
     * veritanium tier's own value in PredatorTiers. SpearItem extends this class, so all three spears share it.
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

        // Nov 27 - [stated] "add a spin attack so riptide can work". This runs BEFORE the client-side return below
        // and on BOTH sides, exactly as TridentItem.releaseUsing does: the launch is a push on the player, and player
        // movement is decided by the client, so a server-only launch would not move anyone.
        var spin = net.minecraft.world.item.enchantment.EnchantmentHelper.getTridentSpinAttackStrength(stack, player);

        if (spin > 0.0F) {
            riptide(stack, level, player, spin, getUseDuration(stack, entity) - remaining);

            return;
        }

        if (level.isClientSide) {
            return;
        }

        // A short wind-up so a tap does not throw — the same shape the shuriken uses.
        if (getUseDuration(stack, entity) - remaining < THROW_WINDUP_TICKS) {
            return;
        }

        // ⚠ POWER SCALES WITH THE HOLD, exactly as the old left-click path did (1.6 to 3.0) — losing that would have
        // made every throw identical and the wind-up pose a lie.
        var held = Mth.clamp(getUseDuration(stack, entity) - remaining, 0, FULL_CHARGE_TICKS);
        var power = 1.6F + 1.4F * (held / (float) FULL_CHARGE_TICKS);
        // ⚠ ARMED HERE, on a successful throw only — a refused one (too short a hold) must not lock the weapon.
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
     * The Riptide launch, copied step for step from vanilla {@code TridentItem.releaseUsing} (read from its bytecode):
     * the same 10-tick hold, the same water-or-rain rule, 1 durability, the same push along the look direction scaled
     * by the enchantment's strength, a 20-tick spin, the 1.2 hop off the ground, and the enchantment's own sound.
     * <p>
     * ⚠ A Riptide spear does not throw, as a Riptide trident does not.
     * <p>
     * ⚠ SPIN DAMAGE. Vanilla passes a fixed 8 - the trident's 9 melee less the player's 1 - and {@code Player.attack}
     * uses that number in place of the attack-damage attribute while spinning. Passing 8 here would make every spear
     * hit like a trident, so this passes the holder's own attack damage less 1, which keeps the 9 / 10 / 11 ladder.
     * <p>
     * ⚠ The spin's hit goes through {@code Player.attack}, which CombiStickDelayedStrike would hold back 5 ticks; that
     * class now lets a spinning player's hit straight through.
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
     * {@return whether this player is holding an EXTENDED combi stick in the main hand}
     * <p>
     * ⚠ Extended only. A collapsed baton neither stabs nor throws, so the charge handler and the pose both gate on this
     * rather than on the item alone.
     */
    public static boolean isExtendedInHand(net.minecraft.world.entity.player.Player player) {
        var held = player.getMainHandItem();

        return held.getItem() instanceof CombiStickItem && stateOf(held).canAttack();
    }

    // ⚠⚠ THERE IS NO use() OVERRIDE, DELIBERATELY. His ruling: "left click stabs, holding down left click charges it
    // up for the throw, so right click never occurs." The throw used to live on right-click via startUsingItem, which
    // was wrong — it meant the spear could not be swung and thrown with the same button the rest of melee uses.
    //
    // The stab is vanilla's own attack on left-click press. The THROW is a right-click hold — vanilla's use-hold —
    // so no charge polling exists any more; CombiStickCharge reads the same state for the pose.
    // throw is a packet on release. Nothing here needs a use action, and adding one back would reintroduce the bug.
}
