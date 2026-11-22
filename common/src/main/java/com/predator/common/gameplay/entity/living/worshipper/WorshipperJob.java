package com.predator.common.gameplay.entity.living.worshipper;

import com.predator.Predator;
import com.predator.common.gameplay.wright.piece.WrightPieceBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Nov 8 - what a worshipper does, and so what it wears.
 * <p>
 * [stated] Like the colonists: one base worshipper model, and every job is an outfit worn over it that nobody can take
 * off or obtain. The jobless worshipper wears only the shared tunic and no mask; the Chosen never take a job (like
 * nitwits) and wear a headdress, not a mask; warriors are their own job with their own spawn egg; the eight professions
 * each take a workstation.
 * </p>
 */
public enum WorshipperJob {

    NONE("none", false, null, null),
    CHOSEN("chosen", false, "chosen", null),
    WARRIOR("warrior", true, "warrior", null),
    WRIGHT("wright", true, "wright", "wright_table"),
    MASON("mason", true, "trade", "mason_table"),
    METALSMITH("metalsmith", true, "trade", "metalsmith_table"),
    ARMORER("armorer", true, "armorer", "armorer_table"),
    SHAMAN("shaman", true, "shaman", "spirit_totem"),
    BUTCHER("butcher", true, "trade", "butcher_block"),
    GATHERER("gatherer", true, "gatherer", "gatherer_station"),
    TRACKER("tracker", true, "tracker", "tracker_table");

    private final String id;

    private final boolean masked;

    private final @Nullable String outfitModel;

    private final @Nullable ResourceLocation workstation;

    WorshipperJob(String id, boolean masked, @Nullable String outfitModel, @Nullable String workstation) {
        this.id = id;
        this.masked = masked;
        this.outfitModel = outfitModel;
        this.workstation = workstation == null ? null : ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, workstation);
    }

    public String id() {
        return id;
    }

    /** Wears a biomask (which a facehugger breaks once - see {@link WorshipperEntity#blockHug}). */
    public boolean masked() {
        return masked;
    }

    /** The outfit model drawn over the body ({@code geo/entity/worshipper/outfit_<model>}), or null for none. */
    public @Nullable String outfitModel() {
        return outfitModel;
    }

    /** The outfit texture: one per job, even where jobs share a model (mason, metalsmith and butcher). */
    public @Nullable String outfitTexture() {
        return outfitModel == null ? null : id;
    }

    /** A trading profession, taken from a workstation. */
    public boolean isProfession() {
        return workstation != null;
    }

    public @Nullable ResourceLocation workstation() {
        return workstation;
    }

    public static WorshipperJob byId(String id) {
        for (var job : values()) {
            if (job.id.equals(id)) {
                return job;
            }
        }

        return NONE;
    }

    /** The profession whose workstation this block is, or null. */
    public static @Nullable WorshipperJob forWorkstation(BlockState state) {
        var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());

        for (var job : values()) {
            if (job.workstation != null && job.workstation.equals(key)) {
                return job;
            }
        }

        return null;
    }

    /**
     * The block a claim is made on: a multi-block Wright piece (the spirit totem is two tall) is one workstation, so it
     * is always claimed at its origin - two worshippers can never take the two halves of one totem.
     */
    public static BlockPos claimPos(BlockPos pos, BlockState state) {
        return state.getBlock() instanceof WrightPieceBlock ? WrightPieceBlock.originOf(pos, state) : pos.immutable();
    }
}
