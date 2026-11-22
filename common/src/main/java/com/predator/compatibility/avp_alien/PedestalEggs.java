package com.predator.compatibility.avp_alien;

import com.alien.common.gameplay.entity.living.alien.ovomorph.Ovomorph;
import com.predator.common.gameplay.pedestal.OvomorphPedestalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Nov 10 - putting an ovomorph into the ovomorph pedestal and letting it out. The only pedestal code that touches
 * avp_alien's classes: callers check {@link AVPAlien#MOD} is loaded first, so without avp_alien this class is never
 * loaded. [stated] "loading the pedestal can only happen with avp alien installed".
 * <p>
 * <b>In.</b> [stated] "you carry a egg bound with a lead or capture cord and right click on an empty pedestal": the egg
 * avp_alien's egg carrying holds (it rides the player) and that is tied shut. It is taken from the player's arms, saved
 * whole (strain, genes, tie and all) and removed as UNLOADED, the way avp_alien's peaceful stasis stores aliens - so a
 * hive that counts it does not count it lost.
 * <p>
 * <b>Out.</b> [stated] "when the top opens it unbinds the egg and raises it up": restored with the same id on top of
 * the pedestal, the tie taken off and the lead or cord dropped beside it. Breaking the pedestal lets it out still tied.
 * <p>
 * Only the egg's tie ({@link Ovomorph#tiedWith}, avp_alien since Oct 19) is used from avp_alien; finding the carried
 * egg and telling the carrier's client are done here with vanilla calls, so this works with any avp_alien that ties
 * eggs.
 */
public final class PedestalEggs {

    private static final ResourceLocation CAPTURE_CORD = ResourceLocation.fromNamespaceAndPath("avp_human", "titanium_capture_cord");

    private PedestalEggs() {}

    /**
     * Puts the egg the player is carrying into the pedestal, or tells them why not.
     *
     * @param player   the player who right-clicked the pedestal
     * @param pedestal the pedestal's centre
     */
    public static void tryLoad(Player player, OvomorphPedestalBlockEntity pedestal) {
        var egg = carried(player);

        if (egg == null) {
            player.displayClientMessage(Component.literal("Carry a tied ovomorph to the pedestal to place it inside."), true);
            return;
        }

        if (pedestal.hasEgg()) {
            player.displayClientMessage(Component.literal("The pedestal already holds an egg."), true);
            return;
        }

        if (!pedestal.isClosed()) {
            player.displayClientMessage(Component.literal("The pedestal is open - cut its redstone power to close it first."), true);
            return;
        }

        if (!egg.isTied()) {
            player.displayClientMessage(Component.literal("Tie the egg shut with a lead or capture cord first."), true);
            return;
        }

        // Out of the player's arms (removeVehicle lifts the carrying slowdown), then saved whole and removed as
        // unloaded - never as killed.
        egg.stopRiding();
        syncCarrier(player);
        var data = new CompoundTag();

        if (!egg.saveAsPassenger(data)) {
            player.displayClientMessage(Component.literal("This egg can't be placed in the pedestal."), true);
            return;
        }

        egg.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        pedestal.storeEgg(data);
        player.level().playSound(null, pedestal.getBlockPos(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 0.8F, 0.8F);
    }

    /**
     * Lets an egg out of the pedestal.
     *
     * @param level  the level
     * @param centre the pedestal's centre block
     * @param data   the egg's saved data
     * @param untie  true when released by the opening pedestal (on top, untied); false when the pedestal is broken
     *               (where it stood, still tied)
     */
    public static void release(ServerLevel level, BlockPos centre, CompoundTag data, boolean untie) {
        var entity = EntityType.loadEntityRecursive(data, level, loaded -> loaded);

        if (entity == null) {
            com.predator.Predator.LOGGER.warn(
                "Ovomorph pedestal at {}: its egg ({}) could not be restored and was lost",
                centre,
                data.getString("id")
            );
            return;
        }

        // Raised: on the lift, flush with the top. Broken out: on the ground where the pedestal stood.
        var at = Vec3.atBottomCenterOf(untie ? centre.above() : centre);
        entity.moveTo(at.x, at.y, at.z, entity.getYRot(), 0.0F);
        entity.setDeltaMovement(Vec3.ZERO);

        if (untie && entity instanceof Ovomorph egg && egg.isTied()) {
            var tie = egg.tiedWith.get() == Ovomorph.TIED_CORD ? tieItem() : new ItemStack(Items.LEAD);
            egg.tiedWith.set(Ovomorph.TIED_NONE);
            var drop = new ItemEntity(level, at.x, at.y + 0.2D, at.z, tie);
            drop.setDeltaMovement(0.0D, 0.15D, 0.0D);
            level.addFreshEntity(drop);
        }

        // False only if an entity with its id is already in the world - never put the same egg back twice.
        if (!level.tryAddFreshEntityWithPassengers(entity)) {
            com.predator.Predator.LOGGER.warn(
                "Ovomorph pedestal at {}: its egg {} is already in the world - not added a second time",
                centre,
                entity.getUUID()
            );
            return;
        }

        if (untie) {
            level.playSound(null, centre, SoundEvents.LEASH_KNOT_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
    }

    /** The capture cord, or a lead if avp_human is no longer installed. */
    private static ItemStack tieItem() {
        return BuiltInRegistries.ITEM.getOptional(CAPTURE_CORD).map(ItemStack::new).orElseGet(() -> new ItemStack(Items.LEAD));
    }

    /** The egg riding this player - how avp_alien's egg carrying holds an egg. */
    private static @Nullable Ovomorph carried(Player player) {
        for (var passenger : player.getPassengers()) {
            if (passenger instanceof Ovomorph egg) {
                return egg;
            }
        }

        return null;
    }

    /**
     * Tells the carrier's own client the egg left their arms. Vanilla sends passenger changes only to OTHER players,
     * because nothing in vanilla rides a player (avp_alien's carrying does the same for the same reason).
     */
    private static void syncCarrier(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSetPassengersPacket(serverPlayer));
        }
    }
}
