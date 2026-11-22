package com.predator.client.shouldercaster;

import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.gameplay.item.gauntlet.ShoulderCaster;
import com.predator.common.registry.init.PredatorDataComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Map;

/**
 * Nov 18 - the shoulder caster on a player's back.
 * <p>
 * [stated] the armor and the caster show whenever a hand caster is loaded in the worn gauntlet; it swings up onto the
 * shoulder when selected and stows when not - the yautja's own caster clips (idle, aim, ready, shoot, disarm). Once up
 * it turns toward the target, or where the player is looking when there is none. Targets only exist with the predator
 * helmet on ([stated] Nov 18); Nov 20, [stated] "yeah have it move then with the mask we can do the eventual auto
 * targeting" - without the helmet it still turns to follow the look, so the barrel points where the bolt will go.
 * <h2>Spaces</h2> The model is drawn in Blockbench pixels on the body part: after the body's own transform,
 * {@code scale(-1/16, -1/16, 1/16)} and {@code translate(0, -24, 0)} put Blockbench's origin at the player's feet,
 * facing the way the body faces. The entity pose is camera-relative and world-aligned, so the target is brought into
 * model space by inverting it.
 * <h2>The aim</h2> A yaw about the parent's up and a pitch about the barrel's horizontal side, applied at the mount's
 * pivot - worked out once, then corrected once more from where the muzzle actually ends up (it sits off the pivot), and
 * eased so a new target is swung to rather than snapped to. Clamped to 100 degrees either way and 60 up or down, so it
 * never points back through the player's head.
 */
public class ShoulderCasterLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final String MOUNT = "gCasterMount";

    private static final String PARENT = "gBackArmor";

    private static final String BARREL = "gBarrel";

    private static final float MAX_YAW = 100.0F;

    private static final float MAX_PITCH = 60.0F;

    /** How fast the aim eases toward the target, per second. */
    private static final double AIM_RATE = 14.0D;

    /**
     * With no target: the block the player is looking at, out to this far, or the point this far along the look - the
     * same reach as the bolt's own aim (HandCasterItem.aimPoint), so the barrel points where the shot will land.
     */
    private static final double LOOK_RANGE = 64.0D;

    public ShoulderCasterLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffers,
        int packedLight,
        @NotNull AbstractClientPlayer player,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        // ⚠ First line is one item check. This runs for every player every frame.
        var gauntlet = GauntletItem.equipped(player);

        if (gauntlet.isEmpty() || !ShoulderCaster.isLoaded(gauntlet)) {
            // Nov 21 - seen with no caster, so a gauntlet put on next swings it up rather than popping in raised.
            ShoulderCasterAnimator.absent(player.getId(), (player.level().getGameTime() + (double) partialTick) / 20.0D);
            return;
        }

        var geo = ShoulderCasterAssets.geo();
        var clips = ShoulderCasterAssets.clips();

        if (geo == null || clips == null) {
            return;
        }

        var caster = ShoulderCaster.loadedCaster(gauntlet);
        // Nov 21 - up only while selected and not stood down: standing down folds it like deselecting does.
        var deployed = ShoulderCaster.activeSlot(gauntlet) >= 0;
        var firedAt = caster.getOrDefault(PredatorDataComponents.HAND_CASTER_FIRED_AT.get(), -1L);
        var now = (player.level().getGameTime() + (double) partialTick) / 20.0D;
        var playback = ShoulderCasterAnimator.update(player.getId(), deployed, firedAt, now, clips);

        var pose = new ShoulderCasterPose();
        clips.apply(playback.clip(), playback.time(now), pose);

        poseStack.pushPose();
        getParentModel().body.translateAndRotate(poseStack);
        poseStack.scale(-1.0F / 16.0F, -1.0F / 16.0F, 1.0F / 16.0F);
        poseStack.translate(0.0F, -24.0F, 0.0F);

        var last = poseStack.last();
        var weight = playback.aimWeight(now, clips);

        // ⚠ Only in the world: the same layer draws the player in the inventory screen, where the pose is not the
        // camera's and "toward the target" means nothing - there it just shows the clip.
        if (ShoulderCasterState.inLevel() && weight > 0.0F) {
            aim(geo, pose, playback, last.pose(), player, partialTick, now, weight);
        } else {
            playback.aimTime = Double.NaN;
        }

        var matrices = geo.boneMatrices(pose);
        var consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(ShoulderCasterAssets.TEXTURE));

        geo.emit(matrices, (positions, normal, uvs) -> {
            for (var corner = 0; corner < 4; corner++) {
                consumer.addVertex(
                    last,
                    (float) positions[corner * 3],
                    (float) positions[corner * 3 + 1],
                    (float) positions[corner * 3 + 2]
                )
                    .setColor(-1)
                    .setUv(uvs[corner * 2], uvs[corner * 2 + 1])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(packedLight)
                    .setNormal(last, (float) normal[0], (float) normal[1], (float) normal[2]);
            }
        });

        if (ShoulderCasterState.inLevel()) {
            // Where the lasers start: the muzzle as drawn, back in the world.
            var tip = matrices.get(BARREL)
                .point(ShoulderCasterAssets.BARREL_TIP[0], ShoulderCasterAssets.BARREL_TIP[1], ShoulderCasterAssets.BARREL_TIP[2]);
            var world = last.pose().transformPosition(new Vector3f((float) tip[0], (float) tip[1], (float) tip[2]));
            var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            ShoulderCasterState.recordMuzzle(player.getId(), camera.add(world.x, world.y, world.z));
        }

        poseStack.popPose();
    }

    private static void aim(
        ShoulderCasterGeo geo,
        ShoulderCasterPose pose,
        ShoulderCasterAnimator.Playback playback,
        Matrix4f model,
        AbstractClientPlayer player,
        float partialTick,
        double now,
        float weight
    ) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        var targetWorld = targetPoint(player, partialTick);
        var inverse = new Matrix4f(model).invert();
        var local = inverse.transformPosition(
            new Vector3f((float) (targetWorld.x - camera.x), (float) (targetWorld.y - camera.y), (float) (targetWorld.z - camera.z))
        );
        double[] target = { local.x, local.y, local.z };

        var yaw = 0.0F;
        var pitch = 0.0F;

        // Twice: the first guess aims from where the muzzle is now, the second from where that guess put it.
        for (var pass = 0; pass < 2; pass++) {
            pose.setExtra(MOUNT, extra(geo, pose, yaw, pitch));
            var matrices = geo.boneMatrices(pose);
            var residual = residual(matrices, target);
            yaw = Mth.clamp(yaw + residual[0], -MAX_YAW, MAX_YAW);
            pitch = Mth.clamp(pitch + residual[1], -MAX_PITCH, MAX_PITCH);
        }

        // Eased: a new target is swung to.
        if (Double.isNaN(playback.aimTime)) {
            playback.aimYaw = yaw;
            playback.aimPitch = pitch;
        } else {
            var step = (float) (1.0D - Math.exp(-AIM_RATE * Math.max(0.0D, now - playback.aimTime)));
            playback.aimYaw += Mth.wrapDegrees(yaw - playback.aimYaw) * step;
            playback.aimPitch += (pitch - playback.aimPitch) * step;
        }

        playback.aimTime = now;
        pose.setExtra(MOUNT, extra(geo, pose, playback.aimYaw * weight, playback.aimPitch * weight));
    }

    /** {@return the target's middle, else the block the player is looking at, else a point far along the look} */
    private static Vec3 targetPoint(AbstractClientPlayer player, float partialTick) {
        var id = ShoulderCasterState.targetOf(player);
        var entity = id >= 0 ? player.level().getEntity(id) : null;

        if (entity != null) {
            return entity.getPosition(partialTick).add(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
        }

        // ⚠ Blocks only: one ray per caster-wearing player per frame, and only while the caster is up. Entities are
        // left out of this visual aim - the bolt itself still stops on the first entity along the look.
        var hit = player.pick(LOOK_RANGE, partialTick, false);

        if (hit.getType() != HitResult.Type.MISS) {
            return hit.getLocation();
        }

        return player.getEyePosition(partialTick).add(player.getViewVector(partialTick).scale(LOOK_RANGE));
    }

    /**
     * {@return the yaw and pitch the barrel still has to turn, in the mount's parent frame}
     *
     * @param matrices the bones as posed
     * @param target   the target, model space
     */
    private static float[] residual(Map<String, Mat> matrices, double[] target) {
        var barrel = matrices.get(BARREL);
        var tip = barrel.point(ShoulderCasterAssets.BARREL_TIP[0], ShoulderCasterAssets.BARREL_TIP[1], ShoulderCasterAssets.BARREL_TIP[2]);
        var base = barrel.point(
            ShoulderCasterAssets.BARREL_BASE[0],
            ShoulderCasterAssets.BARREL_BASE[1],
            ShoulderCasterAssets.BARREL_BASE[2]
        );
        var parent = matrices.get(PARENT);
        var direction = parent.inverseDirection(tip[0] - base[0], tip[1] - base[1], tip[2] - base[2]);
        var toTarget = parent.inverseDirection(target[0] - tip[0], target[1] - tip[1], target[2] - tip[2]);

        var yaw = Mth.wrapDegrees(Math.toDegrees(Math.atan2(toTarget[0], toTarget[2]) - Math.atan2(direction[0], direction[2])));
        var pitch = Math.toDegrees(elevation(toTarget) - elevation(direction));
        return new float[] { (float) yaw, (float) pitch };
    }

    private static double elevation(double[] vector) {
        return Math.atan2(vector[1], Math.sqrt(vector[0] * vector[0] + vector[2] * vector[2]));
    }

    /**
     * {@return the turn applied at the mount's pivot: a pitch about the barrel's horizontal side, then a yaw about up}
     */
    private static Mat extra(ShoulderCasterGeo geo, ShoulderCasterPose pose, float yaw, float pitch) {
        if (yaw == 0.0F && pitch == 0.0F) {
            return Mat.identity();
        }

        // The barrel's direction with no aim, for the side to pitch about.
        pose.setExtra(MOUNT, Mat.identity());
        var matrices = geo.boneMatrices(pose);
        var barrel = matrices.get(BARREL);
        var tip = barrel.point(ShoulderCasterAssets.BARREL_TIP[0], ShoulderCasterAssets.BARREL_TIP[1], ShoulderCasterAssets.BARREL_TIP[2]);
        var base = barrel.point(
            ShoulderCasterAssets.BARREL_BASE[0],
            ShoulderCasterAssets.BARREL_BASE[1],
            ShoulderCasterAssets.BARREL_BASE[2]
        );
        var d = matrices.get(PARENT).inverseDirection(tip[0] - base[0], tip[1] - base[1], tip[2] - base[2]);

        // side = horizontal(d) x up
        return Mat.rotationY(yaw).mul(Mat.rotationAxis(-d[2], 0.0D, d[0], pitch));
    }
}
