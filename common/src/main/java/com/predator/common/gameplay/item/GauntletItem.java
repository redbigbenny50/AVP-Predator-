package com.predator.common.gameplay.item;

import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehavior;
import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;
import com.predator.common.gameplay.block.entity.GauntletBlockEntity;
import com.predator.common.gameplay.gauntlet.destruct.GauntletSelfDestruct;
import com.predator.common.gameplay.item.gauntlet.GauntletAmmo;
import com.predator.common.gameplay.menu.GauntletContents;
import com.predator.common.gameplay.menu.GauntletMenu;
import com.predator.common.registry.init.PredatorBlocks;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorItems;
import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * The player's wrist gauntlet. Equipped means in the offhand and nothing else ({@link #isEquipped}): only then does it
 * render on the arm and fire. In the main hand it is inert cargo. Right-click fires, shift+right-click cycles the
 * selection.
 */
public class GauntletItem extends Item {

    public GauntletItem() {
        super(new Item.Properties().stacksTo(1).fireResistant());
    }

    /**
     * {@return whether this stack is the one worn in the player's offhand} Compared by value, not reference: the
     * renderer may get a copy of the stack, and a false result there hid the whole arm model. Two identical gauntlets
     * both report equipped, which is harmless. The menu's {@code stillValid} keeps strict identity on purpose.
     */
    public static boolean isEquipped(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        var offhand = player.getOffhandItem();

        return offhand == stack
            || (offhand.is(PredatorItems.GAUNTLET.get()) && ItemStack.isSameItemSameComponents(offhand, stack));
    }

    /**
     * Keeps the worn gauntlet's idle loop alive, sent from the server every tick (the clip is idempotent, so it does
     * not restart). A client-side dispatch is lost because BLib hands out a new animator each frame for a held item.
     */
    @Override
    public void inventoryTick(
        @NotNull ItemStack stack,
        @NotNull Level level,
        @NotNull net.minecraft.world.entity.Entity entity,
        int slotId,
        boolean isSelected
    ) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);

        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }

        // A counting gauntlet keeps counting and ticking in a pocket, but cannot be worn: it is moved off the offhand
        // into the inventory, or dropped if that is full.
        if (GauntletSelfDestruct.isCounting(stack) && level instanceof ServerLevel serverLevel) {
            if (isEquipped(player, stack)) {
                player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }

                player.displayClientMessage(Component.translatable("gauntlet.avp_predator.destruct.cannot_wear"), true);
                return;
            }

            GauntletSelfDestruct.observe(serverLevel, stack, player.position(), () -> stack.setCount(0));

            // Whoever carries a counting gauntlet glows, so it can be found through walls. Topped up before it runs
            // out rather than every tick.
            if (!stack.isEmpty() && GauntletSelfDestruct.isCounting(stack)) {
                var glowing = player.getEffect(net.minecraft.world.effect.MobEffects.GLOWING);

                if (glowing == null || glowing.getDuration() < 10) {
                    player.addEffect(
                        new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.GLOWING,
                            40,
                            0,
                            false,
                            false,
                            true
                        )
                    );
                }
            }

            return;
        }

        if (!isEquipped(player, stack)) {
            return;
        }

        // The shoulder caster's charge, sparks and target are kept up to date from the worn gauntlet's tick.
        com.predator.common.gameplay.item.gauntlet.ShoulderCaster.tick(player, stack);

        // The idle loop is re-sent twice a second, not every tick: each send is a packet to the wearer and every
        // tracking player, and the client drops repeats. Often enough that it resumes soon after a one-shot clip and
        // reaches a player who has just come into range.
        if (player.tickCount % READY_RESYNC_TICKS == 0) {
            syncClip(player, "ready", AzPlayBehaviors.LOOP);
        }
    }

    private static final int READY_RESYNC_TICKS = 10;

    /**
     * Sends one of the worn gauntlet's clips (ready, fire, open, close) to every tracking client and the wearer, for
     * the side the offhand is on. Server only; the clip name is built only here.
     */
    public static void syncClip(Player player, String clip, AzPlayBehavior behavior) {
        var side = arm(player) == HumanoidArm.LEFT ? "left" : "right";

        com.blib.mod.common.animation_sync.BLibItemAnimationSync.play(
            player,
            InteractionHand.OFF_HAND,
            "gauntlet",
            "gauntlet." + side + "." + clip,
            behavior
        );
    }

    /** {@return the offhand gauntlet, or empty} */
    public static ItemStack equipped(Player player) {
        var offhand = player.getOffhandItem();

        return offhand.is(PredatorItems.GAUNTLET.get()) ? offhand : ItemStack.EMPTY;
    }

    /**
     * {@return which arm wears the gauntlet} The opposite of the main arm, so left-handed players use the other clips.
     */
    public static HumanoidArm arm(Player player) {
        return player.getMainArm().getOpposite();
    }

    public static GauntletAmmo selected(ItemStack stack) {
        return GauntletAmmo.byName(stack.getOrDefault(PredatorDataComponents.GAUNTLET_AMMO.get(), GauntletAmmo.DART.serializedName()));
    }

    public static void select(ItemStack stack, GauntletAmmo ammo) {
        stack.set(PredatorDataComponents.GAUNTLET_AMMO.get(), ammo.serializedName());
    }

    /**
     * Right-clicking the ground while holding (not wearing) it places it as a block, moving the exact stack in. Placing
     * an armed one starts the countdown. Top faces only.
     */
    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        var player = context.getPlayer();
        var level = context.getLevel();
        var stack = context.getItemInHand();

        if (player == null || context.getHand() != InteractionHand.MAIN_HAND || context.getClickedFace() != Direction.UP) {
            return InteractionResult.PASS;
        }

        var pos = context.getClickedPos().above();

        // Adventure mode and build rules, as for any placed block.
        if (!player.mayUseItemAt(pos, Direction.UP, stack)) {
            return InteractionResult.PASS;
        }

        if (
            !level.getBlockState(pos).canBeReplaced() || !level.getBlockState(context.getClickedPos())
                .isFaceSturdy(level, context.getClickedPos(), Direction.UP)
        ) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        level.setBlock(pos, PredatorBlocks.GAUNTLET_BLOCK.get().defaultBlockState(), 3);

        if (level.getBlockEntity(pos) instanceof GauntletBlockEntity entity) {
            entity.placeGauntlet(stack);
        }

        level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);

        if (GauntletSelfDestruct.isArmed(stack)) {
            player.displayClientMessage(Component.translatable("gauntlet.avp_predator.destruct.started"), true);
        }

        stack.setCount(0);

        return InteractionResult.CONSUME;
    }

    /**
     * Fires or cycles when worn. Vanilla only reaches the offhand when the main hand passed, so a bow, shield or aiming
     * gun keeps its right-click and a sword lets the gauntlet fire.
     */
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        var stack = player.getItemInHand(hand);

        // Main hand means carried, not worn: no firing, no cycling.
        if (hand != InteractionHand.OFF_HAND) {
            return InteractionResultHolder.pass(stack);
        }

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                cycle(player, stack);
            }

            // CONSUME, not SUCCESS: SUCCESS makes vanilla swing the arm.
            return InteractionResultHolder.consume(stack);
        }

        // The main hand owns this click (see PredatorItemTags.BLOCKS_GAUNTLET_FIRE).
        if (player.getMainHandItem().is(PredatorItemTags.BLOCKS_GAUNTLET_FIRE)) {
            return InteractionResultHolder.pass(stack);
        }

        // The shoulder caster does not fire on the click: hold to charge, release to fire (ShoulderCaster). Reaching
        // here means the main hand passed, which lets the client arm its trigger. CONSUME, so no arm swing.
        if (selected(stack) == GauntletAmmo.PLASMA_CASTER) {
            // Stood down it does nothing; PASS (not CONSUME) so a held button does not keep dipping the arm.
            if (com.predator.common.gameplay.item.gauntlet.ShoulderCaster.isStoodDown(stack)) {
                return InteractionResultHolder.pass(stack);
            }

            if (level.isClientSide) {
                com.predator.common.gameplay.item.gauntlet.ShoulderCaster.clientUse.accept(player);
            }

            return InteractionResultHolder.consume(stack);
        }

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        var fired = GauntletLauncher.fire(level, player, stack);

        // The recoil is sent from the server, like the idle loop.
        if (fired) {
            syncClip(player, "fire", AzPlayBehaviors.PLAY_ONCE);
        }

        // CONSUME, not SUCCESS, so vanilla does not swing the arm over the gauntlet's own fire clip.
        return level.isClientSide || fired
            ? InteractionResultHolder.consume(stack)
            : InteractionResultHolder.fail(stack);
    }

    /**
     * Steps to the next ammunition type that is actually loaded (same check as firing,
     * {@link GauntletContents#countOf}) and reports it above the hotbar. With nothing loaded it stays put and plays the
     * empty sound.
     */
    private void cycle(Player player, ItemStack stack) {
        var contents = new GauntletContents(stack);
        var current = selected(stack);
        GauntletAmmo next = null;
        var candidate = current;
        for (var step = 0; step < GauntletAmmo.values().length; step++) {
            candidate = candidate.next();
            if (candidate.itemPath() != null && contents.countOf(candidate) > 0) {
                next = candidate;
                break;
            }
        }

        if (next != null) {
            select(stack, next);
            // Swinging the shoulder caster up or stowing it: its sound, and any charge dropped.
            com.predator.common.gameplay.item.gauntlet.ShoulderCaster.onSelectionChanged(player, stack, current, next);
        }

        player.displayClientMessage(
            next != null
                ? Component.translatable(next.nameKey())
                : Component.translatable("gauntlet.avp_predator.nothing_loaded"),
            true
        );

        player.level()
            .playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                next != null ? SoundEvents.UI_BUTTON_CLICK.value() : PredatorSoundEvents.GAUNTLET_EMPTY.get(),
                SoundSource.PLAYERS,
                next != null ? 0.5F : 1.0F,
                next != null ? 1.6F : 1.0F
            );
    }

    public static MenuProvider provider(ItemStack stack) {
        return new SimpleMenuProvider(
            (id, inventory, player) -> new GauntletMenu(id, inventory, stack, InteractionHand.OFF_HAND),
            Component.translatable("container.avp_predator.gauntlet")
        );
    }
}
