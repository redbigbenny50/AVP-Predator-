package com.predator.client.input.keybind;

import com.blib.api.client.input.v1.model.KeyInteractType;
import com.just.core.functional.tuple.Tuple2;
import com.predator.Predator;
import com.predator.client.PredatorClient;
import com.predator.client.compatibility.PredatorClientCompatibility;
import com.predator.client.screen.GauntletScreen;
import com.predator.client.vision.PredatorVisionAccessor;
import com.predator.client.vision.PredatorVisionTransition;
import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.gameplay.item.gauntlet.GauntletAmmo;
import com.predator.common.gameplay.item.gauntlet.ShoulderCaster;
import com.predator.common.network.packet.C2SCyclePredatorVisionPayload;
import com.predator.common.network.packet.C2SOpenGauntletPayload;
import com.predator.common.network.packet.C2SShoulderCasterPayload;
import com.predator.common.network.packet.C2SToggleGauntletCloakPayload;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorArmorItems;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class PredatorKeybindingRegistry {

    public static final Supplier<Tuple2<KeyMapping, Consumer<KeyInteractType>>> TOGGLE_VISION = register(
        "toggle_vision",
        "predator",
        GLFW.GLFW_KEY_V,
        keyType -> {
            if (keyType != KeyInteractType.PRESS) {
                return;
            }

            var player = Minecraft.getInstance().player;

            // A spectator sees nothing through the mask, so the key does nothing.
            if (player == null || player.isSpectator()) {
                return;
            }

            var helmet = player.getItemBySlot(EquipmentSlot.HEAD);

            if (!helmet.is(PredatorArmorItems.JUNGLE_PREDATOR_HELMET.get())) {
                return;
            }

            // Always false now (visions run with Sodium); kept so the block can come back in one place.
            if (PredatorClientCompatibility.areVisionsDisabledBySodium()) {
                PredatorClientCompatibility.sendSodiumVisionIncompatibleMessage(player);
                return;
            }

            // Ignore the press while a transition is still running (the wipe's length doubles as the cooldown) or
            // while the last pick is still on its way to the server: a press then would be worked out from the old
            // mode and step the server twice.
            if (PredatorVisionTransition.isActive() || PredatorVisionAccessor.isAwaitingServer()) {
                return;
            }

            // Predict the new mode and start the wipe locally so it feels responsive; the server packet saves the new
            // mode on the helmet, and the prediction holds until that comes back.
            var current = PredatorVisionAccessor.currentVisionMode();
            var next = current.cycleNext();

            PredatorVisionAccessor.predict(current, next);
            PredatorVisionTransition.begin(current, next);

            // Client-side only: the sound is helmet feedback for the wearer, not something bystanders should hear.
            player.playSound(PredatorSoundEvents.VISION_SWAP.get(), 1.0F, 1.0F);

            Predator.MOD.networking().sendToServer(C2SCyclePredatorVisionPayload.INSTANCE);

            // For when a shader pack hides the vision: the mode still cycles, so tell the wearer which one was picked.
            // Always false now (the vision draws under packs); kept so the notice can come back in one place.
            if (PredatorClientCompatibility.isVisionDisplaySuppressedByShaderPack()) {
                PredatorClientCompatibility.sendShaderPackVisionSuppressedMessage(player, next);
            }
        }
    );

    /**
     * G - open the gauntlet inventory, only while a gauntlet is in the offhand. G is a busy key across modpacks, so it
     * does nothing otherwise.
     */
    public static final Supplier<Tuple2<KeyMapping, Consumer<KeyInteractType>>> OPEN_GAUNTLET = register(
        "open_gauntlet",
        "predator",
        GLFW.GLFW_KEY_G,
        keyType -> {
            if (keyType == KeyInteractType.RELEASE) {
                GauntletScreen.clearSuppressedOpen();

                return;
            }

            // The press that just closed the screen also lands here a tick later (see GauntletScreen.keyPressed).
            // Swallow exactly that one.
            if (GauntletScreen.consumeSuppressedOpen()) {
                return;
            }

            var player = Minecraft.getInstance().player;

            if (player == null || player.isSpectator() || GauntletItem.equipped(player).isEmpty()) {
                return;
            }

            // The server opens it: a client-side container has no synced menu, so its slots cannot be clicked.
            Predator.MOD.networking().sendToServer(C2SOpenGauntletPayload.INSTANCE);
        }
    );

    /** C - toggle the cloak. Only while a gauntlet is equipped, like G; the server checks for a cloaking device. */
    public static final Supplier<Tuple2<KeyMapping, Consumer<KeyInteractType>>> TOGGLE_GAUNTLET_CLOAK = register(
        "toggle_gauntlet_cloak",
        "predator",
        GLFW.GLFW_KEY_C,
        keyType -> {
            if (keyType != KeyInteractType.PRESS) {
                return;
            }

            var player = Minecraft.getInstance().player;

            if (player == null || player.isSpectator() || GauntletItem.equipped(player).isEmpty()) {
                return;
            }

            Predator.MOD.networking().sendToServer(C2SToggleGauntletCloakPayload.INSTANCE);
        }
    );

    /**
     * X - steps the shoulder caster's targeting mode: auto fire (locks on, charges and shoots), auto target (the player
     * right-clicks to shoot), off. Only with a caster loaded in the worn gauntlet and the mask on.
     */
    public static final Supplier<Tuple2<KeyMapping, Consumer<KeyInteractType>>> CASTER_TARGETING = register(
        "caster_targeting",
        "predator",
        GLFW.GLFW_KEY_X,
        keyType -> sendCaster(keyType, false, true, C2SShoulderCasterPayload.TOGGLE_TARGETING)
    );

    /** Z - stand down: folds the selected shoulder caster down so it stops targeting, or raises it again. */
    public static final Supplier<Tuple2<KeyMapping, Consumer<KeyInteractType>>> CASTER_STAND_DOWN = register(
        "caster_stand_down",
        "predator",
        GLFW.GLFW_KEY_Z,
        keyType -> sendCaster(keyType, true, false, C2SShoulderCasterPayload.STAND_DOWN)
    );

    /**
     * Sends a shoulder caster hotkey on press, only when a caster is loaded in the worn gauntlet (and, for stand down,
     * selected; for targeting, the mask worn). Otherwise the key does nothing and stays free for other bindings.
     */
    private static void sendCaster(KeyInteractType keyType, boolean needsSelected, boolean needsMask, int action) {
        if (keyType != KeyInteractType.PRESS) {
            return;
        }

        var player = Minecraft.getInstance().player;
        var gauntlet = player == null ? net.minecraft.world.item.ItemStack.EMPTY : GauntletItem.equipped(player);

        if (!ShoulderCaster.isLoaded(gauntlet) || needsSelected && GauntletItem.selected(gauntlet) != GauntletAmmo.PLASMA_CASTER) {
            return;
        }

        if (needsMask && !ShoulderCaster.wearsMask(player)) {
            return;
        }

        Predator.MOD.networking().sendToServer(C2SShoulderCasterPayload.of(action));
    }

    private static Supplier<Tuple2<KeyMapping, Consumer<KeyInteractType>>> register(
        String path,
        String category,
        int key,
        Consumer<KeyInteractType> onKeyMappingActivated
    ) {
        return PredatorClient.MOD.registries()
            .registerKeyMapping(
                Predator.MOD.resources().createLocation(path),
                category,
                key,
                onKeyMappingActivated
            );
    }

    public static void initialize() {}
}
