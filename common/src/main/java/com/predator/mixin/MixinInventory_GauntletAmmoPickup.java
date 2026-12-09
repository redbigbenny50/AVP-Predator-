package com.predator.mixin;

import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.gameplay.menu.GauntletContents;
import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Picked-up gauntlet ammunition goes into the worn gauntlet before the main inventory. {@code Inventory.add} covers
 * both pickup paths (item entities and stuck arrows) and {@code /give}. Partial stacks are topped up first, then empty
 * ammo slots; the rest carries on as vanilla. Only the {@code gauntlet_ammunition} tag, never the cloak slot. The stack
 * is shrunk in place, as vanilla's callers expect. Server only.
 */
@Mixin(Inventory.class)
public abstract class MixinInventory_GauntletAmmoPickup {

    @Shadow
    @Final
    public Player player;

    @Inject(method = "add(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void avp_predator$refillWornGauntlet(ItemStack stack, CallbackInfoReturnable<Boolean> callback) {
        if (stack.isEmpty() || player.level().isClientSide || !stack.is(PredatorItemTags.GAUNTLET_AMMUNITION)) {
            return;
        }

        // A hand caster loads into the gauntlet, but one picked up goes to the inventory: it is a weapon in its own
        // right.
        if (stack.getItem() instanceof com.predator.common.gameplay.item.HandCasterItem) {
            return;
        }

        var gauntlet = GauntletItem.equipped(player);

        if (gauntlet.isEmpty()) {
            return;
        }

        var contents = new GauntletContents(gauntlet);

        // Pass 1: top up slots already holding this round.
        for (var slot = 0; slot < GauntletContents.AMMO_SLOTS && !stack.isEmpty(); slot++) {
            var existing = contents.getItem(slot);

            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, stack)) {
                continue;
            }

            var room = existing.getMaxStackSize() - existing.getCount();

            if (room <= 0) {
                continue;
            }

            var moved = Math.min(room, stack.getCount());

            contents.setItem(slot, existing.copyWithCount(existing.getCount() + moved));
            stack.shrink(moved);
        }

        // Pass 2: empty ammo slots.
        for (var slot = 0; slot < GauntletContents.AMMO_SLOTS && !stack.isEmpty(); slot++) {
            if (!contents.getItem(slot).isEmpty()) {
                continue;
            }

            var moved = Math.min(stack.getMaxStackSize(), stack.getCount());

            contents.setItem(slot, stack.copyWithCount(moved));
            stack.shrink(moved);
        }

        if (stack.isEmpty()) {
            callback.setReturnValue(true);
        }
    }
}
