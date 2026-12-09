package com.predator.mixin;

import com.predator.client.screen.GauntletTabButton;
import com.predator.common.gameplay.item.GauntletItem;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a gauntlet tab to the player inventory screen, on the left edge outside the panel and only while a gauntlet is
 * worn. It extends AbstractContainerScreen so inherited members are visible: {@code @Shadow} resolves against the
 * target class only, and {@code addRenderableWidget} is declared on {@code Screen}. The constructor only satisfies
 * javac; mixin does not merge constructors.
 */
@Mixin(InventoryScreen.class)
public abstract class MixinInventoryScreen_GauntletTab extends AbstractContainerScreen<InventoryMenu> {

    private MixinInventoryScreen_GauntletTab(InventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void avp_predator$addGauntletTab(CallbackInfo callback) {
        var player = minecraft == null ? null : minecraft.player;

        if (player == null || GauntletItem.equipped(player).isEmpty()) {
            return;
        }

        addRenderableWidget(new GauntletTabButton(leftPos - GauntletTabButton.WIDTH + 4, topPos + 8));
    }
}
