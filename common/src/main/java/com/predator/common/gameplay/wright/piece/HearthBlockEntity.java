package com.predator.common.gameplay.wright.piece;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * What is roasting on a hearth: four on the clay hearth's spit, two on the mantel's grate. Cooks like a campfire, with
 * campfire recipes, popping each item out in front when done. Ticks always; an empty hearth's tick is a short slot
 * loop.
 */
public class HearthBlockEntity extends BlockEntity {

    public static final int MAX_SLOTS = 4;

    private final NonNullList<ItemStack> items = NonNullList.withSize(MAX_SLOTS, ItemStack.EMPTY);

    private final int[] progress = new int[MAX_SLOTS];

    private final int[] time = new int[MAX_SLOTS];

    private final RecipeManager.CachedCheck<SingleRecipeInput, CampfireCookingRecipe> recipes = RecipeManager.createCheck(
        RecipeType.CAMPFIRE_COOKING
    );

    public HearthBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.HEARTH.get(), pos, state);
    }

    /** How many spots this hearth has (its block decides). */
    public int slots() {
        return getBlockState().getBlock() instanceof HearthPieceBlock hearth ? hearth.slots() : 0;
    }

    public NonNullList<ItemStack> items() {
        return items;
    }

    /** Cooking progress of a spot, 0 to 1 (the renderer turns the spit with it). */
    public float progress(int slot) {
        return time[slot] <= 0 ? 0.0F : Math.min(1.0F, progress[slot] / (float) time[slot]);
    }

    public boolean isCooking() {
        for (int slot = 0; slot < slots(); slot++) {
            if (!items.get(slot).isEmpty()) {
                return true;
            }
        }

        return false;
    }

    public Optional<RecipeHolder<CampfireCookingRecipe>> recipeFor(ItemStack stack) {
        return level == null || stack.isEmpty() ? Optional.empty() : recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    /** Puts one of {@code stack} on a free spot. {@return whether it was placed} */
    public boolean place(net.minecraft.world.entity.LivingEntity placer, ItemStack stack, int cookTime) {
        for (int slot = 0; slot < slots(); slot++) {
            if (items.get(slot).isEmpty()) {
                time[slot] = cookTime;
                progress[slot] = 0;
                items.set(slot, stack.consumeAndReturn(1, placer));

                if (level != null) {
                    level.gameEvent(GameEvent.BLOCK_CHANGE, worldPosition, GameEvent.Context.of(placer, getBlockState()));
                }

                updated();
                return true;
            }
        }

        return false;
    }

    /**
     * Client: the spit turns on its own. The server only sends the hearth when something goes on or comes off, so the
     * progress it sent would otherwise stay at 0 and the spit never turned. The server's count is the one that cooks.
     */
    public static void clientTick(Level level, BlockPos pos, BlockState state, HearthBlockEntity hearth) {
        for (int slot = 0; slot < hearth.slots(); slot++) {
            if (!hearth.items.get(slot).isEmpty() && hearth.progress[slot] < hearth.time[slot]) {
                hearth.progress[slot]++;
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HearthBlockEntity hearth) {
        var changed = false;

        for (int slot = 0; slot < hearth.slots(); slot++) {
            var stack = hearth.items.get(slot);

            if (stack.isEmpty()) {
                continue;
            }

            if (++hearth.progress[slot] < hearth.time[slot]) {
                continue;
            }

            var input = new SingleRecipeInput(stack);
            var result = hearth.recipes.getRecipeFor(input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess()))
                .orElse(stack);

            if (result.isItemEnabled(level.enabledFeatures())) {
                // Out in front of the hearth, where the cook stands.
                var front = state.hasProperty(WrightPieceBlock.FACING)
                    ? state.getValue(WrightPieceBlock.FACING)
                    : net.minecraft.core.Direction.NORTH;
                Containers.dropItemStack(
                    level,
                    pos.getX() + 0.5D + front.getStepX() * 0.6D,
                    pos.getY() + 0.8D,
                    pos.getZ() + 0.5D + front.getStepZ() * 0.6D,
                    result
                );
            }

            hearth.items.set(slot, ItemStack.EMPTY);
            hearth.progress[slot] = 0;
            hearth.time[slot] = 0;
            changed = true;
        }

        if (changed) {
            hearth.updated();
        }
    }

    /** Everything still roasting comes off with the hearth. */
    public void dropAll(Level level, BlockPos pos) {
        Containers.dropContents(level, pos, items);
        items.clear();
    }

    private void updated() {
        setChanged();

        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        net.minecraft.world.ContainerHelper.saveAllItems(tag, items, true, registries);
        tag.putIntArray("progress", progress);
        tag.putIntArray("time", time);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        net.minecraft.world.ContainerHelper.loadAllItems(tag, items, registries);
        copy(tag.getIntArray("progress"), progress);
        copy(tag.getIntArray("time"), time);
    }

    private static void copy(int[] from, int[] to) {
        System.arraycopy(from, 0, to, 0, Math.min(from.length, to.length));
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        // The client needs what is on the spit (to draw it) and how far along (to turn it); not the recipe.
        var tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, items, true, registries);
        tag.putIntArray("progress", progress);
        tag.putIntArray("time", time);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
