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
 * The shoulder caster on a player's back, shown while a hand caster is loaded in the worn gauntlet. It swings up when
 * selected (the yautja's caster clips) and turns toward the target, or the look when there is none. Drawn in Blockbench
 * pixels on the body part; the target is brought into model space by inverting the pose. The aim is solved twice (the
 * muzzle sits off the pivot), eased, and clamped to 100 degrees of yaw and 60 of pitch.
 */
public class ShoulderCasterLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final String MOUNT = "gCasterMount";

    private static final String PARENT = "gBackArmor";

    private static final String BARREL = "gBarrel";

    private static final float MAX_YAW = 100.0F;

    private static final float MAX_PITCH = 60.0F;

    /** How fast the aim eases toward the target, per second. */
    private static final double AIM_RATE = 14.0D;

    /** With no target, aim at the looked-at block within this range, or this far along the look. */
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
        // Runs for every player every frame, so bail out on one cheap item check first.
        var gauntlet = GauntletItem.equipped(player);

        if (gauntlet.isEmpty() || !ShoulderCaster.isLoaded(gauntlet)) {
            // Seen with no caster, so a gauntlet put on next swings it up rather than popping in raised.
            ShoulderCasterAnimator.absent(player.getId(), (player.level().getGameTime() + (double) partialTick) / 20.0D);
            return;
        }

        var geo = ShoulderCasterAssets.geo();
        var clips = ShoulderCasterAssets.clips();

        if (geo == null || clips == null) {
            return;
        }

        var caster = ShoulderCaster.loadedCaster(gauntlet);
        // Up only while selected and not stood down.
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

        // Only in the world: in the inventory screen the pose is not the camera's, so there it just shows the clip.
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

        // Blocks only, to keep it to one cheap ray per player per frame; the bolt itself still stops on entities.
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
