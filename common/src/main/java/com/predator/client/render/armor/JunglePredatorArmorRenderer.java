package com.predator.client.render.armor;

import com.blib.api.client.model.v1.AzBakedModel;
import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.blib.api.client.render.v1.armor.AzArmorRenderer;
import com.blib.api.client.render.v1.armor.AzArmorRendererConfig;
import com.predator.PredatorResources;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * Renders the jungle predator armour.
 * <p>
 * Only the wrist-blade group on the main-hand arm draws; the offhand arm wears the gauntlet item, which draws itself
 * ({@code GauntletArmLayer}). Both groups are set on every pass: with no animator, the baked model is shared by every
 * wearer, so visibility left by one pass would leak to the next.
 */
public class JunglePredatorArmorRenderer extends AzArmorRenderer {

    private static final String NAME = "jungle_predator";

    private static final ResourceLocation MODEL = PredatorResources.armorGeoModelLocation(NAME);

    private static final ResourceLocation TEXTURE = PredatorResources.armorTextureLocation(NAME);

    private static final String BLADE_LEFT = "gGauntletBladeLeft";

    private static final String BLADE_RIGHT = "gGauntletBladeRight";

    public JunglePredatorArmorRenderer() {
        super(
            AzArmorRendererConfig.builder(MODEL, TEXTURE)
                .setPrerenderEntry(JunglePredatorArmorRenderer::showBladeOnMainArm)
                .build()
        );
    }

    private static AzRendererPipelineContext<UUID, ItemStack> showBladeOnMainArm(
        AzRendererPipelineContext<UUID, ItemStack> context
    ) {
        AzBakedModel model = context.bakedModel();

        if (model == null) {
            return context;
        }

        // Non-player wearers (mobs, armour stands) have no handedness: treat as right-handed.
        var mainArm = context.currentEntity() instanceof Player player ? player.getMainArm() : HumanoidArm.RIGHT;

        setHidden(model, BLADE_LEFT, mainArm != HumanoidArm.LEFT);
        setHidden(model, BLADE_RIGHT, mainArm != HumanoidArm.RIGHT);

        return context;
    }

    private static void setHidden(AzBakedModel model, String boneName, boolean hidden) {
        var bone = model.getBoneOrNull(boneName);

        if (bone != null) {
            bone.setHidden(hidden);
        }
    }
}
