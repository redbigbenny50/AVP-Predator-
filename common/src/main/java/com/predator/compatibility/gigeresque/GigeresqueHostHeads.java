package com.predator.compatibility.gigeresque;

import com.predator.common.gameplay.entity.living.worshipper.WorshipperEntity;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Where a Gigeresque facehugger sits on this mod's hosts, which Gigeresque's own head table does not know.
 * <p>
 * Kept out of the mixin package: Mixin won't let game code load classes from it, so a nested helper would crash.
 *
 * @param pivotX   the head bone's pivot, in blocks
 * @param vertical down from the top of the hitbox onto the face, in blocks
 * @param face     out onto the face, in blocks
 */
public record GigeresqueHostHeads(
    double pivotX,
    double pivotY,
    double pivotZ,
    double vertical,
    double face
) {

    /** The yautja head: yautja_jungle.geo.json's gHead (4 x 3 px), with the yautja's own facehugger offsets. */
    public static final GigeresqueHostHeads YAUTJA = new GigeresqueHostHeads(
        -0.3347 / 16.0,
        32.0 / 16.0,
        1.8756 / 16.0,
        -(4.0 / 16.0) * 3.0,
        3.0 / 16.0 - (3.0 / 16.0) / 24.0
    );

    /** The worshipper head, the same as a villager's, so these are avp_alien's villager head-profile numbers. */
    public static final GigeresqueHostHeads WORSHIPPER = new GigeresqueHostHeads(0.0, 24.0 / 16.0, 0.0, -12.5 / 16.0, 4.0 / 16.0);

    /** avp_alien's standard facehugger height; the offsets were authored against it. */
    public static final double REFERENCE_HUGGER_HEIGHT = 0.25;

    public static @Nullable GigeresqueHostHeads of(Entity host) {
        if (host instanceof Yautja) {
            return YAUTJA;
        }

        return host instanceof WorshipperEntity ? WORSHIPPER : null;
    }
}
