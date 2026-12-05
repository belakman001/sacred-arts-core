package com.sacredarts.core.rules;

import com.sacredarts.core.model.MadraType;
import com.sacredarts.core.model.Stage;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Madra scale drops from defeated Remnants, and the Jade pill scale rule
 * (DESIGN.md, Soul Smithing — approved Dec 4, 2026).
 *
 * Drop roll: 25% nothing, 50% "some", 25% max. The max rises by 1 per
 * Remnant stage (Copper 1 ... Monarch 12). "Some" is about 2/3 of the max.
 */
public final class ScaleDrops {
    public enum Roll { NONE, SOME, MAX }

    private static final Map<Stage, Integer> MAX_SCALES = new EnumMap<>(Stage.class);

    static {
        MAX_SCALES.put(Stage.COPPER, 1);
        MAX_SCALES.put(Stage.IRON, 2);
        MAX_SCALES.put(Stage.JADE, 3);
        MAX_SCALES.put(Stage.LOWGOLD, 4);
        MAX_SCALES.put(Stage.HIGHGOLD, 5);
        MAX_SCALES.put(Stage.TRUEGOLD, 6);
        MAX_SCALES.put(Stage.UNDERLORD, 7);
        MAX_SCALES.put(Stage.OVERLORD, 8);
        MAX_SCALES.put(Stage.ARCHLORD, 9);
        MAX_SCALES.put(Stage.SAGE, 10);
        MAX_SCALES.put(Stage.HERALD, 11);
        MAX_SCALES.put(Stage.MONARCH, 12);
    }

    private ScaleDrops() {}

    /** Max scales a Remnant of this stage can drop. Foundation has no entry. */
    public static int maxScalesFor(Stage remnantStage) {
        Integer max = MAX_SCALES.get(remnantStage);
        if (max == null) {
            throw new IllegalArgumentException("No scale drop table for stage " + remnantStage.getId());
        }
        return max;
    }

    /**
     * "Some" scales: about 2/3 of the max (Jade 3 -&gt; 2, Truegold 6 -&gt; 4
     * are the confirmed examples).
     *
     * DECISION NEEDED (DESIGN.md: rounding TBD): for maxima not divisible
     * by 3 (e.g. Iron, max 2) the rounding is undecided. Provisional
     * implementation: floor(2 * max / 3), so Iron gives 1. Copper (max 1)
     * is the approved edge case: "some" = max = 1, so Copper is simply
     * 25% nothing, 75% one scale.
     */
    public static int someScalesFor(Stage remnantStage) {
        int max = maxScalesFor(remnantStage);
        if (max <= 1) {
            return max; // Copper edge case (approved Dec 4, 2026)
        }
        return (2 * max) / 3; // integer division floors — provisional, see DECISION above
    }

    /** The 25 / 50 / 25 roll. */
    public static Roll roll(Random rng) {
        double r = rng.nextDouble();
        if (r < 0.25) return Roll.NONE;
        if (r < 0.75) return Roll.SOME;
        return Roll.MAX;
    }

    /** Full drop: roll, then convert to a scale count for this Remnant stage. */
    public static int rollCount(Random rng, Stage remnantStage) {
        switch (roll(rng)) {
            case NONE: return 0;
            case SOME: return someScalesFor(remnantStage);
            case MAX: return maxScalesFor(remnantStage);
            default: throw new IllegalStateException("unknown roll");
        }
    }

    /**
     * The Jade pill scale rule (approved Dec 4, 2026): the pill needs
     * {@link IronToJade#PILL_SCALES_REQUIRED} scales matching the artist's
     * madra type — except pure madra scales, which anyone with any madra
     * type can use.
     */
    public static boolean scalesSatisfyPill(List<MadraType> scaleTypes, MadraType artistMadra) {
        if (scaleTypes == null || scaleTypes.size() != IronToJade.PILL_SCALES_REQUIRED) {
            return false;
        }
        for (MadraType scale : scaleTypes) {
            if (scale != artistMadra && scale != MadraType.PURE) {
                return false;
            }
        }
        return true;
    }
}
