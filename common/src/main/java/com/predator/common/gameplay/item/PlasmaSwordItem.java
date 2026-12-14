package com.predator.common.gameplay.item;

import com.predator.common.registry.init.PredatorTiers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import org.jetbrains.annotations.NotNull;

/**
 * The plasma sword: 11 damage (veritanium sword is 9), and every landed hit sets the target alight. Hitting a flammable
 * block sets fire on the struck face ({@link #igniteBlock}). The server never calls an item hook when a player starts
 * hitting a block, so that half is caught in ServerPlayerGameMode.handleBlockBreakAction
 * (MixinServerPlayerGameMode_PlasmaSword), which carries the face.
 */
public class PlasmaSwordItem extends SwordItem {

    /** On top of the veritanium tier's 5 and the hand's 1: 11. */
    public static final int ATTACK_DAMAGE_BONUS = 5;

    public static final float ATTACK_SPEED = -2.4F;

    public static final float IGNITE_SECONDS = 4.0F;

    public PlasmaSwordItem(Properties properties) {
        super(
            PredatorTiers.VERITANIUM,
            properties.attributes(SwordItem.createAttributes(PredatorTiers.VERITANIUM, ATTACK_DAMAGE_BONUS, ATTACK_SPEED)).fireResistant()
        );
    }

    /** Stops a sword already in hand announcing itself the moment a player logs in. */
    private static final int SELECTION_SOUND_GRACE_TICKS = 10;

    /**
     * Player to the last game tick a plasma sword was in their main hand. Server side. Weak keys on the player object,
     * so logged-out and respawned players are collected. Not a data component: changing the held stack makes the client
     * re-raise the hand mid-draw.
     */
    private static final java.util.Map<Player, Long> HELD_AT = new java.util.WeakHashMap<>();

    /**
     * Ignite sound on drawing the sword, shut-off sound on putting it away. Switching straight to another plasma sword
     * plays neither; a sword dropped from the hand plays no shut-off.
     */
    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);

        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }

        // Inventory.tick passes selected = (index == hotbar slot) for every compartment, so the offhand and armour are
        // also
        // "selected". Identity against the main hand is the real test.
        var held = selected && player.getMainHandItem() == stack;
        var now = level.getGameTime();

        if (held) {
            var previous = HELD_AT.put(player, now);

            if ((previous == null || previous < now - 1) && player.tickCount > SELECTION_SOUND_GRACE_TICKS) {
                playEquip(player, true);
            }

            return;
        }

        var previous = HELD_AT.get(player);

        // Exactly last tick, and nothing plasma in hand now: every unselected sword runs this, and only the switch away
        // from
        // a held one counts.
        if (previous != null && previous == now - 1 && !(player.getMainHandItem().getItem() instanceof PlasmaSwordItem)) {
            HELD_AT.remove(player);
            playEquip(player, false);
        }
    }

    /** Ignite ({@code drawn}) or shut off. Shared with the yautja, which plays these when it swaps weapons. */
    public static void playEquip(LivingEntity user, boolean drawn) {
        if (user.level().isClientSide || user.isSilent()) {
            return;
        }

        user.level()
            .playSound(
                null,
                user.getX(),
                user.getY(),
                user.getZ(),
                drawn
                    ? com.predator.common.registry.init.PredatorSoundEvents.PLASMA_SWORD_EQUIP.get()
                    : com.predator.common.registry.init.PredatorSoundEvents.PLASMA_SWORD_PUTAWAY.get(),
                user.getSoundSource(),
                1.0F,
                0.975F + user.getRandom().nextFloat() * 0.05F
            );
    }

    /**
     * Ticks from the start of each swing sound to its loudest point: attack 1 builds to 0.35 s, attack 2 peaks around
     * 0.20 s.
     */
    public static int ATTACK_1_PEAK_TICKS = 7;

    public static int ATTACK_2_PEAK_TICKS = 4;

    /**
     * A yautja swinging the sword: either swing sound, started so its peak lands on the weapon clip's impact frame.
     * Called from YautjaCombat when an armed step starts.
     */
    public static void scheduleYautjaSwing(com.predator.common.gameplay.entity.living.yautja.Yautja yautja, int impactTicks) {
        var first = yautja.getRandom().nextBoolean();

        com.predator.common.gameplay.item.battleaxe.BattleaxeSounds.schedule(
            yautja,
            first
                ? com.predator.common.registry.init.PredatorSoundEvents.PLASMA_SWORD_ATTACK_1.get()
                : com.predator.common.registry.init.PredatorSoundEvents.PLASMA_SWORD_ATTACK_2.get(),
            impactTicks,
            first ? ATTACK_1_PEAK_TICKS : ATTACK_2_PEAK_TICKS
        );
    }

    /**
     * A swing sound on every connecting hit. Hits only, like the battleaxe and vanilla: the server sees nothing for a
     * miss but an arm-swing packet that also fires while mining.
     */
    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        target.igniteForSeconds(IGNITE_SECONDS);

        if (attacker instanceof Player && !attacker.level().isClientSide) {
            com.predator.common.gameplay.item.battleaxe.BattleaxeSounds.play(
                attacker,
                attacker.getRandom().nextBoolean()
                    ? com.predator.common.registry.init.PredatorSoundEvents.PLASMA_SWORD_ATTACK_1.get()
                    : com.predator.common.registry.init.PredatorSoundEvents.PLASMA_SWORD_ATTACK_2.get(),
                com.predator.common.gameplay.item.battleaxe.BattleaxeSounds.varied(attacker)
            );
        }

        return super.hurtEnemy(stack, target, attacker);
    }

    /**
     * Sets fire on the struck face of a flammable block. Called after vanilla's and the loader's own hit checks
     * (claims, reach, spawn protection, adventure mode); this adds the spectator guard and the arena lock, which keeps
     * fire out of a fighting arena the way flint and steel is kept out.
     */
    public static void igniteBlock(ServerLevel level, ServerPlayer player, BlockPos pos, Direction face) {
        if (player.isSpectator() || !player.canInteractWithBlock(pos, 1.0D) || !level.mayInteract(player, pos)) {
            return;
        }

        if (
            com.predator.common.gameplay.arena.ArenaManager.locked(level, pos)
                || com.predator.common.gameplay.arena.ArenaManager.locked(level, pos.relative(face))
        ) {
            return;
        }

        if (!level.getBlockState(pos).ignitedByLava()) {
            return;
        }

        var firePos = pos.relative(face);

        if (!BaseFireBlock.canBePlacedAt(level, firePos, face)) {
            return;
        }

        level.setBlock(firePos, BaseFireBlock.getState(level, firePos), 11);
        level.playSound(null, firePos, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.6F, 1.3F);
    }
}
