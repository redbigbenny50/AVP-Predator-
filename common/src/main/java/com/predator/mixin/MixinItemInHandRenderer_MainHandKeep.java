package com.predator.mixin;

import com.blib.mod.common.registry.init.BLibDataComponents;
import com.predator.common.gameplay.item.HandCasterItem;
import com.predator.common.gameplay.item.battleaxe.BattleaxeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The main-hand twin of MixinItemInHandRenderer_GauntletHeld: the hand caster and battleaxe don't re-equip when their
 * own state changes. Same item and same AZ_ID means the remembered stack is swapped in before vanilla compares. Needs
 * both items registered with AzIdentityRegistry (PredatorClient).
 */
@Mixin(ItemInHandRenderer.class)
public abstract class MixinItemInHandRenderer_MainHandKeep {

    @Shadow
    private ItemStack mainHandItem;

    @Inject(method = "tick", at = @At("HEAD"))
    private void avp_predator$keepHeldWeaponEquipped(CallbackInfo callback) {
        var player = Minecraft.getInstance().player;

        if (player == null || mainHandItem == null) {
            return;
        }

        var current = player.getMainHandItem();

        if (
            current != mainHandItem
                && current.getItem() == mainHandItem.getItem()
                && (current.getItem() instanceof HandCasterItem || current.getItem() instanceof BattleaxeItem)
                && avp_predator$mainHandSameIdentity(current, mainHandItem)
        ) {
            mainHandItem = current;
        }
    }

    /** Unique name: both hand mixins target the same class, and a shared private name would conflict. */
    @org.spongepowered.asm.mixin.Unique
    private static boolean avp_predator$mainHandSameIdentity(ItemStack a, ItemStack b) {
        var idA = a.get(BLibDataComponents.AZ_ID.get());

        return idA != null && idA.equals(b.get(BLibDataComponents.AZ_ID.get()));
    }
}
