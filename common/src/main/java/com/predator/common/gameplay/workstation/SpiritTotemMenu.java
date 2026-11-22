package com.predator.common.gameplay.workstation;

import com.predator.common.gameplay.workstation.spirit.PetSpirits;
import com.predator.common.gameplay.wright.piece.StonePieces;
import com.predator.common.gameplay.wright.piece.WrightPieceBlock;
import com.predator.common.registry.init.PredatorMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - the Shaman's Spirit Totem: spirit binding. Every position is the approved mock's (176x182).
 * <ul>
 * <li>SOUL (14,32): a Pet Totem, or (with avp_human) a dog tag.</li>
 * <li>GIFT (14,64): gold ingots - {@value PetSpirits#PET_COST} for a pet, {@value PetSpirits#MARINE_COST} for a
 * marine.</li>
 * <li>CALL BACK brings the pet back (still its owner's) or a new marine hired to you, in front of the totem, and uses
 * the soul and the gift.</li>
 * </ul>
 */
public class SpiritTotemMenu extends StationMenu {

    public static final int SOUL = 0;

    public static final int GIFT = 1;

    public static final int BUTTON_CALL = 0;

    public SpiritTotemMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, ContainerLevelAccess.NULL);
    }

    public SpiritTotemMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
        super(PredatorMenuTypes.spiritTotem(), containerId, inventory, access, 2, StonePieces.byId("spirit_totem"));
        addSlot(new Slot(station, SOUL, 14, 32) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return PetSpirits.spirit(stack) != null || PetSpirits.isDogTag(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addSlot(new Slot(station, GIFT, 14, 64) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.is(Items.GOLD_INGOT);
            }
        });
        addInventory(inventory);
    }

    public ItemStack soul() {
        return getSlot(SOUL).getItem();
    }

    public boolean marine() {
        return PetSpirits.isDogTag(soul());
    }

    /** {@return the gold ingots the soul in the slot needs} */
    public int cost() {
        return marine() ? PetSpirits.MARINE_COST : PetSpirits.PET_COST;
    }

    public boolean canCall() {
        var soul = soul();
        return (PetSpirits.spirit(soul) != null && PetSpirits.type(PetSpirits.spirit(soul)).isPresent() || PetSpirits.isDogTag(soul))
            && getSlot(GIFT).getItem().is(Items.GOLD_INGOT) && getSlot(GIFT).getItem().getCount() >= cost();
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        if (id != BUTTON_CALL || !canCall()) {
            return false;
        }

        var called = access.evaluate((level, pos) -> call(level, pos, player), false);

        if (called) {
            station.removeItem(GIFT, cost());
            station.removeItem(SOUL, 1);
            broadcastChanges();
        }

        return called;
    }

    private boolean call(Level level, BlockPos pos, Player player) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }

        var at = spawnPoint(serverLevel, pos);
        var soul = soul();
        var spirit = PetSpirits.spirit(soul);
        var called = spirit != null ? PetSpirits.callBack(serverLevel, spirit, at) : PetSpirits.callMarine(serverLevel, player, at);

        if (called) {
            serverLevel.playSound(null, at, SoundEvents.TOTEM_USE, SoundSource.BLOCKS, 0.7F, 1.0F);
            serverLevel.sendParticles(
                ParticleTypes.TOTEM_OF_UNDYING,
                at.getX() + 0.5D,
                at.getY() + 1.0D,
                at.getZ() + 0.5D,
                40,
                0.4D,
                0.6D,
                0.4D,
                0.3D
            );
        }

        return called;
    }

    /** In front of the totem when there is room for a standing creature, else on top of it. */
    private static BlockPos spawnPoint(ServerLevel level, BlockPos origin) {
        var state = level.getBlockState(origin);
        var facing = state.hasProperty(WrightPieceBlock.FACING)
            ? state.getValue(WrightPieceBlock.FACING)
            : net.minecraft.core.Direction.NORTH;
        var front = origin.relative(facing);

        if (
            level.getBlockState(front).getCollisionShape(level, front).isEmpty()
                && level.getBlockState(front.above()).getCollisionShape(level, front.above()).isEmpty()
        ) {
            return front;
        }

        return origin.above(2);
    }
}
