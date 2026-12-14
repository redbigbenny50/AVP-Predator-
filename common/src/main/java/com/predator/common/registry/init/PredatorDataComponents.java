package com.predator.common.registry.init;

import com.blib.api.common.codec.v1.stream.adapter.J2MStreamCodecAdapter;
import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.predator.Predator;
import com.predator.common.gameplay.component.PredatorVisionMode;
import com.predator.common.gameplay.item.combistick.CombiStickState;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.function.UnaryOperator;

public class PredatorDataComponents {

    private static final BLibRegistry<DataComponentType<?>> REGISTRY =
        Predator.MOD.registries().create(BuiltInRegistries.DATA_COMPONENT_TYPE);

    public static final BLibHolder<DataComponentType<PredatorVisionMode>> VISION_MODE = create(
        "vision_mode",
        builder -> builder.persistent(PredatorVisionMode.CODEC)
            .networkSynchronized(new J2MStreamCodecAdapter<>(PredatorVisionMode.STREAM_CODEC))
            .cacheEncoding()
    );

    // ---------------------------------------------------------------- gauntlet self-destruct
    // All five DESTRUCT_ components ride the gauntlet stack, synced, so the countdown follows it and every client
    // renders it armed. See GauntletSelfDestruct.

    /** Set by the worn GUI's four 9s. */
    public static final BLibHolder<DataComponentType<Boolean>> DESTRUCT_ARMED = create(
        "destruct_armed",
        builder -> builder.persistent(com.mojang.serialization.Codec.BOOL)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL)
    );

    /** Hand caster shots left. Absent = full (64), so a fresh or dropped one is fully loaded. */
    public static final BLibHolder<DataComponentType<Integer>> HAND_CASTER_SHOTS = create(
        "hand_caster_shots",
        builder -> builder.persistent(com.mojang.serialization.Codec.INT)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT)
    );

    /** Game time the hand caster last fired; the renderer plays the fire clip while it is recent. */
    public static final BLibHolder<DataComponentType<Long>> HAND_CASTER_FIRED_AT = create(
        "hand_caster_fired_at",
        builder -> builder.persistent(com.mojang.serialization.Codec.LONG)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_LONG)
    );

    /** Game time the battleaxe slam's leap began; the pose raises the axe while airborne. Synced, not saved. */
    public static final BLibHolder<DataComponentType<Long>> BATTLEAXE_LEAP_AT = create(
        "battleaxe_leap_at",
        builder -> builder.networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_LONG)
    );

    /** Game time the battleaxe slam landed; the pose brings the axe down. Synced, not saved. */
    public static final BLibHolder<DataComponentType<Long>> BATTLEAXE_SLAM_AT = create(
        "battleaxe_slam_at",
        builder -> builder.networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_LONG)
    );

    /**
     * Whether this whip was the selected item last tick, so the equip sound fires on the change. On the stack, since it
     * moves between slots and players. Only the server's sound reads it, though a component with no stream codec is
     * still sent to clients through its codec.
     */
    public static final BLibHolder<DataComponentType<Boolean>> WHIP_WAS_SELECTED = create(
        "whip_was_selected",
        builder -> builder.persistent(com.mojang.serialization.Codec.BOOL)
    );

    /** Whether this plasma bow was the selected item last tick; the equip sound fires on the change. */
    public static final BLibHolder<DataComponentType<Boolean>> PLASMA_BOW_WAS_SELECTED = create(
        "plasma_bow_was_selected",
        builder -> builder.persistent(com.mojang.serialization.Codec.BOOL)
    );

    /** Whether this hand caster was the selected item last tick; take-out / put-away sounds fire on the change. */
    public static final BLibHolder<DataComponentType<Boolean>> HAND_CASTER_WAS_SELECTED = create(
        "hand_caster_was_selected",
        builder -> builder.persistent(com.mojang.serialization.Codec.BOOL)
    );

    /**
     * No longer set: it kept shurikens from stacking, so ShurikenItem tracks the hand per player now and clears this
     * from old stacks. Still registered so saves that carry it load.
     */
    public static final BLibHolder<DataComponentType<Boolean>> SHURIKEN_WAS_SELECTED = create(
        "shuriken_was_selected",
        builder -> builder.persistent(com.mojang.serialization.Codec.BOOL)
    );

    /** Whether this battleaxe was the selected item last tick; equip / put-away sounds fire on the change. */
    public static final BLibHolder<DataComponentType<Boolean>> BATTLEAXE_WAS_SELECTED = create(
        "battleaxe_was_selected",
        builder -> builder.persistent(com.mojang.serialization.Codec.BOOL)
    );

    /** Whether this disc was the selected item last tick; the equip sound fires on the change, not while held. */
    public static final BLibHolder<DataComponentType<Boolean>> SMART_DISC_WAS_SELECTED = create(
        "smart_disc_was_selected",
        builder -> builder.persistent(com.mojang.serialization.Codec.BOOL)
    );

    /** Absolute game time of the blast; present only once placed. */
    public static final BLibHolder<DataComponentType<Long>> DESTRUCT_DEADLINE = create(
        "destruct_deadline",
        builder -> builder.persistent(com.mojang.serialization.Codec.LONG)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_LONG)
    );

    /** Registry id of this countdown. */
    public static final BLibHolder<DataComponentType<java.util.UUID>> DESTRUCT_ID = create(
        "destruct_id",
        builder -> builder.persistent(net.minecraft.core.UUIDUtil.CODEC)
            .networkSynchronized(net.minecraft.core.UUIDUtil.STREAM_CODEC)
    );

    /** The four-distinct-digit disarm code, packed. */
    public static final BLibHolder<DataComponentType<Integer>> DESTRUCT_CODE = create(
        "destruct_code",
        builder -> builder.persistent(com.mojang.serialization.Codec.INT)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT)
    );

    /** Who armed it; credited with the kills. */
    public static final BLibHolder<DataComponentType<java.util.UUID>> DESTRUCT_ARMER = create(
        "destruct_armer",
        builder -> builder.persistent(net.minecraft.core.UUIDUtil.CODEC)
            .networkSynchronized(net.minecraft.core.UUIDUtil.STREAM_CODEC)
    );

    /** Whether the cloaking device is switched on. On the stack, so it survives a relog. */
    public static final BLibHolder<DataComponentType<Boolean>> CLOAK_ACTIVE = create(
        "cloak_active",
        builder -> builder.persistent(com.mojang.serialization.Codec.BOOL)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL)
    );

    /**
     * Whether a combi stick is collapsed, extending, extended or collapsing. On the stack, so the state follows the
     * stick when dropped, stored or handed over.
     */
    public static final BLibHolder<DataComponentType<CombiStickState>> COMBI_STICK_STATE = create(
        "combi_stick_state",
        builder -> builder.persistent(CombiStickState.CODEC)
            .networkSynchronized(new J2MStreamCodecAdapter<>(CombiStickState.STREAM_CODEC))
    );

    /**
     * The gauntlet's six slots (five ammo, one cloak). On the stack, so a gauntlet dropped, stored or handed over keeps
     * its contents.
     */
    public static final BLibHolder<DataComponentType<ItemContainerContents>> GAUNTLET_CONTENTS = create(
        "gauntlet_contents",
        builder -> builder.persistent(ItemContainerContents.CODEC)
            .networkSynchronized(ItemContainerContents.STREAM_CODEC)
    );

    /**
     * Which ammunition type this gauntlet fires, per gauntlet. A string rather than an ordinal, so adding a type never
     * reinterprets saved gauntlets.
     */
    public static final BLibHolder<DataComponentType<String>> GAUNTLET_AMMO = create(
        "gauntlet_ammo",
        builder -> builder.persistent(com.mojang.serialization.Codec.STRING)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
    );

    /**
     * The shoulder caster's targeting mode on this gauntlet (CasterTargetingMode). Absent = auto target. A string like
     * the ammo selection, and synced so other clients draw the lasers from it.
     */
    public static final BLibHolder<DataComponentType<String>> CASTER_TARGETING_MODE = create(
        "caster_targeting_mode",
        builder -> builder.persistent(com.mojang.serialization.Codec.STRING)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
    );

    /**
     * The shoulder caster is stood down on this gauntlet: folded while still selected. Absent = up. Selecting the
     * caster again clears it. Synced, so everyone sees it fold.
     */
    public static final BLibHolder<DataComponentType<Boolean>> CASTER_STOOD_DOWN = create(
        "caster_stood_down",
        builder -> builder.persistent(com.mojang.serialization.Codec.BOOL)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL)
    );

    /**
     * Game time at which the cloak's overload cooldown expires. Game time, not the server tick count, which restarts
     * each launch and would let a relog skip the cooldown.
     */
    public static final BLibHolder<DataComponentType<Long>> CLOAK_COOLDOWN_UNTIL = create(
        "cloak_cooldown_until",
        builder -> builder.persistent(com.mojang.serialization.Codec.LONG)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_LONG)
    );

    // ---------------------------------------------------------------- worshipper workstations

    /** The Metalsmith's edge: extra damage for a number of hits. Synced, for the tooltip. */
    public static final BLibHolder<DataComponentType<com.predator.common.gameplay.workstation.sharpen.SharpEdge>> SHARP_EDGE = create(
        "sharp_edge",
        builder -> builder.persistent(com.predator.common.gameplay.workstation.sharpen.SharpEdge.CODEC)
            .networkSynchronized(com.predator.common.gameplay.workstation.sharpen.SharpEdge.STREAM_CODEC)
    );

    /**
     * A pet's spirit: the dead pet as saved data (its type, name, owner, collar, armour, saddle and chest), which the
     * Shaman's Spirit Totem brings back. Synced, so the tooltip and the totem screen can name it.
     */
    public static final BLibHolder<DataComponentType<net.minecraft.nbt.CompoundTag>> PET_SPIRIT = create(
        "pet_spirit",
        builder -> builder.persistent(net.minecraft.nbt.CompoundTag.CODEC)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.COMPOUND_TAG)
    );

    /** The cooked meats a Hunter's Feast was made from; each gives its own buff. */
    public static final BLibHolder<DataComponentType<java.util.List<net.minecraft.world.item.Item>>> FEAST_MEATS = create(
        "feast_meats",
        // A meat whose mod was removed is skipped; read strictly, one bad name would delete the whole feast item.
        builder -> builder.persistent(
            net.minecraft.resources.ResourceLocation.CODEC.listOf()
                .xmap(
                    names -> names.stream()
                        .map(name -> BuiltInRegistries.ITEM.getOptional(name).orElse(null))
                        .filter(java.util.Objects::nonNull)
                        .toList(),
                    items -> items.stream().map(BuiltInRegistries.ITEM::getKey).toList()
                )
        )
            .networkSynchronized(
                net.minecraft.network.codec.ByteBufCodecs.registry(net.minecraft.core.registries.Registries.ITEM)
                    .apply(net.minecraft.network.codec.ByteBufCodecs.list())
            )
    );

    /** What a Mason statue's weapon is carved as: stone, iron or gold. */
    public static final BLibHolder<DataComponentType<String>> STATUE_REPLICA = create(
        "statue_replica",
        builder -> builder.persistent(com.mojang.serialization.Codec.STRING)
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
    );

    /**
     * An arena-only item: a loadout copy or a round reward. It exists only for the fight and vanishes when it leaves
     * its fighter or the fight ends.
     */
    public static final BLibHolder<DataComponentType<net.minecraft.util.Unit>> ARENA_ITEM = create(
        "arena_item",
        builder -> builder.persistent(net.minecraft.util.Unit.CODEC)
            .networkSynchronized(net.minecraft.network.codec.StreamCodec.unit(net.minecraft.util.Unit.INSTANCE))
    );

    /** A Tracker bounty on its Bounty Map. */
    public static final BLibHolder<DataComponentType<com.predator.common.gameplay.workstation.bounty.Bounty>> BOUNTY = create(
        "bounty",
        builder -> builder.persistent(com.predator.common.gameplay.workstation.bounty.Bounty.CODEC)
            .networkSynchronized(com.predator.common.gameplay.workstation.bounty.Bounty.STREAM_CODEC)
    );

    private static <T> BLibHolder<DataComponentType<T>> create(
        String id,
        UnaryOperator<DataComponentType.Builder<T>> unaryOperator
    ) {
        return REGISTRY.createHolder(id, () -> unaryOperator.apply(DataComponentType.builder()).build());
    }

    public static void initialize() {
        REGISTRY.registerAll();
    }
}
