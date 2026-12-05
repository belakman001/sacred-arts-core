package com.sacredarts.core;

import com.sacredarts.core.model.Artist;
import com.sacredarts.core.model.Aura;
import com.sacredarts.core.model.IronBody;
import com.sacredarts.core.model.MadraType;
import com.sacredarts.core.model.Path;
import com.sacredarts.core.model.PathRegistry;
import com.sacredarts.core.model.SacredBeast;
import com.sacredarts.core.model.Stage;
import com.sacredarts.core.model.TechniqueType;
import com.sacredarts.core.rules.BeastStages;
import com.sacredarts.core.rules.IronToJade;
import com.sacredarts.core.rules.ScaleDrops;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Headless verification for the core. No dependencies, no Minecraft.
 * Run after ./compile.sh:
 *
 *   java -cp out com.sacredarts.core.Verify
 *
 * Prints PASS/FAIL per check and exits 0 only if every check passes.
 */
public final class Verify {
    private static int failures = 0;

    private static void check(String name, boolean ok, String detail) {
        if (ok) {
            System.out.println("PASS - " + name + (detail == null ? "" : " (" + detail + ")"));
        } else {
            failures++;
            System.out.println("FAIL - " + name + (detail == null ? "" : " (" + detail + ")"));
        }
    }

    private static void check(String name, boolean ok) {
        check(name, ok, null);
    }

    public static void main(String[] args) {
        // -- Stage numbers (from Stage, the single source of truth) ------
        check("Stage IRON is 60 madra / level cap 20",
                Stage.IRON.getMaxMadra() == 60 && Stage.IRON.getMaxLevel() == 20);
        check("Stage JADE is 80 madra / level cap 25",
                Stage.JADE.getMaxMadra() == 80 && Stage.JADE.getMaxLevel() == 25);

        // -- Beast stage weights -----------------------------------------
        check("Beast weights sum to exactly 100",
                Math.abs(BeastStages.totalWeightPercent() - 100.0) < 1e-9,
                "total=" + BeastStages.totalWeightPercent());
        check("Beast weights: Golds 25/25/24, Jade 10",
                BeastStages.weightPercent(Stage.LOWGOLD) == 25.0
                        && BeastStages.weightPercent(Stage.HIGHGOLD) == 25.0
                        && BeastStages.weightPercent(Stage.TRUEGOLD) == 24.0
                        && BeastStages.weightPercent(Stage.JADE) == 10.0);
        check("Beast weights: Copper 2, Iron 2, Monarch 0.5",
                BeastStages.weightPercent(Stage.COPPER) == 2.0
                        && BeastStages.weightPercent(Stage.IRON) == 2.0
                        && BeastStages.weightPercent(Stage.MONARCH) == 0.5);
        check("Beast roll stays within Copper-Monarch",
                rollStaysInRange());
        check("Beast contract minimum is Jade",
                BeastStages.canAdvancePlayer(Stage.JADE)
                        && !BeastStages.canAdvancePlayer(Stage.IRON));

        // -- Scale drop table --------------------------------------------
        Stage[] stages = {Stage.COPPER, Stage.IRON, Stage.JADE, Stage.LOWGOLD,
                Stage.HIGHGOLD, Stage.TRUEGOLD, Stage.UNDERLORD, Stage.OVERLORD,
                Stage.ARCHLORD, Stage.SAGE, Stage.HERALD, Stage.MONARCH};
        boolean tableOk = true;
        for (int i = 0; i < stages.length; i++) {
            if (ScaleDrops.maxScalesFor(stages[i]) != i + 1) tableOk = false;
        }
        check("Scale max table matches the stage ladder (Copper 1 ... Monarch 12)", tableOk);
        check("Scale 'some' = 2/3 of max: Jade 3 -> 2, Truegold 6 -> 4",
                ScaleDrops.someScalesFor(Stage.JADE) == 2
                        && ScaleDrops.someScalesFor(Stage.TRUEGOLD) == 4);
        check("Scale 'some' Copper edge case: max 1 -> 1 (25% nothing, 75% one scale)",
                ScaleDrops.someScalesFor(Stage.COPPER) == 1);
        check("Scale 'some' Iron provisional: floor(2*2/3) = 1 (DECISION NEEDED on rounding)",
                ScaleDrops.someScalesFor(Stage.IRON) == 1);
        check("Scale roll counts are always 0, some, or max",
                rollCountsValid());

        // -- Pill scale rule ----------------------------------------------
        MadraType bf = MadraType.BLACK_FLAME;
        check("Pill scales: 4 matching pass",
                ScaleDrops.scalesSatisfyPill(Arrays.asList(bf, bf, bf, bf), bf));
        check("Pill scales: 3 matching + 1 pure pass",
                ScaleDrops.scalesSatisfyPill(Arrays.asList(bf, bf, bf, MadraType.PURE), bf));
        check("Pill scales: 4 pure pass for any madra type",
                ScaleDrops.scalesSatisfyPill(
                        Arrays.asList(MadraType.PURE, MadraType.PURE, MadraType.PURE, MadraType.PURE), bf));
        check("Pill scales: a wrong-type scale fails",
                !ScaleDrops.scalesSatisfyPill(
                        Arrays.asList(bf, bf, bf, MadraType.WHITE_FOX), bf));
        check("Pill scales: only 3 scales fails",
                !ScaleDrops.scalesSatisfyPill(Arrays.asList(bf, bf, bf), bf));
        check("Pill recipe: Jade+ core + 4 matching + 2 dye passes",
                IronToJade.pillRecipeBlockReason(Stage.JADE,
                        Arrays.asList(bf, bf, bf, bf), bf, 2).isEmpty());
        check("Pill recipe: Iron core fails (needs Jade+)",
                IronToJade.pillRecipeBlockReason(Stage.IRON,
                        Arrays.asList(bf, bf, bf, bf), bf, 2).isPresent());

        // -- Path registry -------------------------------------------------
        List<Path> paths = PathRegistry.all();
        check("Path registry has all 11 launch Paths", paths.size() == 11,
                "found " + paths.size());
        boolean affinitiesOk = true;
        Set<Aura> allAuras = EnumSet.allOf(Aura.class);
        for (Path p : paths) {
            // Pure Paths (Twin Stars, Hollow King) have NO affinities;
            // every other Path must have at least one, all within the 12 auras.
            boolean pure = p.getMadraType().isPure();
            if (!allAuras.containsAll(p.getAffinities())) affinitiesOk = false;
            if (pure != p.getAffinities().isEmpty()) affinitiesOk = false;
            if (p.techniquesOf(TechniqueType.ULTIMATE).size() != 1) affinitiesOk = false;
        }
        check("Every Path's affinities are within the 12 auras; pure Paths have none, others have at least one; each Path has exactly 1 Ultimate",
                affinitiesOk);
        Path twinStars = PathRegistry.byId("twin-stars");
        check("Twin Stars: pure, no aura affinities (not Light or Force)",
                twinStars.getMadraType().isPure() && twinStars.getAffinities().isEmpty());
        Path hollowKing = PathRegistry.byId("hollow-king");
        check("Hollow King: pure, no aura affinities (not Shadow or Force)",
                hollowKing.getMadraType().isPure() && hollowKing.getAffinities().isEmpty());
        Path raging = PathRegistry.byId("raging-sky");
        check("Raging Sky affinities are Water + Wind only (lightning is the expression)",
                raging.getAffinities().equals(EnumSet.of(Aura.WATER, Aura.WIND)));
        check("Raging Sky has 12 aspect variants + 1 Ultimate (13 techniques)",
                raging.aspectVariantCount() == 12 && raging.getTechniques().size() == 13);
        check("Raging Sky Goldsign is flagged proposal",
                raging.isGoldsignProposal());
        Path grasping = PathRegistry.byId("grasping-sky");
        check("Grasping Sky Goldsign is Emerald Wings",
                grasping.getGoldsign().equals("Emerald Wings"));
        Path frozen = PathRegistry.byId("frozen-blade");
        check("Frozen Blade affinities are Sword + Water",
                frozen.getAffinities().equals(EnumSet.of(Aura.SWORD, Aura.WATER)));
        Path mountain = PathRegistry.byId("mountains-heart");
        check("Mountain's Heart affinities are Earth only; Goldsign flagged proposal",
                mountain.getAffinities().equals(EnumSet.of(Aura.EARTH))
                        && mountain.isGoldsignProposal());
        Path steel = PathRegistry.byId("steel-guardian");
        check("Steel Guardian affinities are Earth + Force",
                steel.getAffinities().equals(EnumSet.of(Aura.EARTH, Aura.FORCE)));

        // -- Condense -------------------------------------------------------
        Artist iron20 = new Artist(Stage.IRON, 20, IronBody.PERFECT);
        iron20.setMadra(iron20.getMaxMadra());
        check("Condense: Iron 20, full madra, Perfect body eligible",
                IronToJade.condenseBlockReason(iron20).isEmpty());
        Artist iron19 = new Artist(Stage.IRON, 19, IronBody.PERFECT);
        iron19.setMadra(iron19.getMaxMadra());
        check("Condense: Iron 19 blocked (needs level 20)",
                IronToJade.condenseBlockReason(iron19).isPresent());
        Artist iron20Basic = new Artist(Stage.IRON, 20, IronBody.BASIC);
        iron20Basic.setMadra(iron20Basic.getMaxMadra());
        check("Condense: Basic body blocked by the Purge gate",
                IronToJade.condenseBlockReason(iron20Basic).isPresent());
        Artist iron20NotFull = new Artist(Stage.IRON, 20, IronBody.PERFECT);
        iron20NotFull.setMadra(10);
        check("Condense: not-full madra blocked",
                IronToJade.condenseBlockReason(iron20NotFull).isPresent());

        // -- Pill session ---------------------------------------------------
        Artist pillArtist = new Artist(Stage.IRON, 5, IronBody.PERFECT);
        IronToJade.Session pill = IronToJade.beginPill(pillArtist);
        pill.cycle(20.0);
        check("Pill: 20s cycle completes the advancement",
                pill.getState() == IronToJade.State.COMPLETE);
        check("Pill: stage becomes Jade, level unchanged (5)",
                pillArtist.getStage() == Stage.JADE && pillArtist.getLevel() == 5);
        check("Pill: Jade grants Jade Sight + spiraling core, pool 80",
                pillArtist.isJadeSight() && pillArtist.isSpiralingCore()
                        && pillArtist.getMaxMadra() == 80);

        Artist expiring = new Artist(Stage.IRON, 10, IronBody.PERFECT);
        IronToJade.Session exp = IronToJade.beginPill(expiring);
        exp.cycle(10.0);
        exp.tick(61.0);
        check("Pill: window expiry after 61s with only 10s cycled",
                exp.getState() == IronToJade.State.PILL_WINDOW_EXPIRED);
        check("Pill: expired session applies no advancement",
                expiring.getStage() == Stage.IRON);

        // -- Contract -------------------------------------------------------
        Artist bfArtist = new Artist(Stage.IRON, 20, IronBody.PERFECT);
        bfArtist.setPath(PathRegistry.byId("black-flame"));
        SacredBeast fireJade = new SacredBeast("Sacred Dragon", Aura.FIRE, Stage.JADE);
        check("Contract: Jade Fire beast matches Black Flame",
                IronToJade.contractBlockReason(bfArtist, fireJade, null).isEmpty());
        SacredBeast fireIron = new SacredBeast("Sacred Dragon", Aura.FIRE, Stage.IRON);
        check("Contract: Iron beast blocked (must be Jade+)",
                IronToJade.contractBlockReason(bfArtist, fireIron, null).isPresent());
        SacredBeast waterJade = new SacredBeast("Sacred Koi", Aura.WATER, Stage.JADE);
        check("Contract: Water beast blocked for a Black Flame artist",
                IronToJade.contractBlockReason(bfArtist, waterJade, null).isPresent());

        Artist pathless = new Artist(Stage.IRON, 20, IronBody.PERFECT);
        check("Contract: pathless + Fire beast resolves to the single matching Path",
                IronToJade.contractBlockReason(pathless, fireJade, null).isEmpty());
        check("Contract: pathless + Water beast is ambiguous (Raging Sky, Frozen Blade)",
                IronToJade.contractBlockReason(pathless, waterJade, null).isPresent());
        SacredBeast seed = new SacredBeast("Sylvan River Seed", null, Stage.JADE);
        check("Contract: pathless + Sylvan River Seed eligible, stays pure",
                IronToJade.contractBlockReason(pathless, seed, null).isEmpty());

        Artist contractArtist = new Artist(Stage.IRON, 20, IronBody.PERFECT);
        IronToJade.Session contract = IronToJade.beginContract(contractArtist, fireJade, null);
        contract.cycle(20.0);
        check("Contract: completes, assigns Black Flame, beast stays bonded",
                contract.getState() == IronToJade.State.COMPLETE
                        && contractArtist.getStage() == Stage.JADE
                        && contractArtist.getPath() == PathRegistry.byId("black-flame")
                        && contractArtist.hasActiveContract());
        IronToJade.BeastDeathOutcome death = IronToJade.onContractBeastDeath(contractArtist);
        check("Beast death: player keeps Jade, beast drops a Remnant Core, contract ends",
                death.keepsJade() && death.dropsRemnantCore() && death.contractEnded()
                        && !contractArtist.hasActiveContract()
                        && contractArtist.getStage() == Stage.JADE);

        // -- summary --------------------------------------------------------
        System.out.println();
        if (failures == 0) {
            System.out.println("ALL CHECKS PASSED");
        } else {
            System.out.println(failures + " CHECK(S) FAILED");
        }
        System.exit(failures == 0 ? 0 : 1);
    }

    private static boolean rollStaysInRange() {
        Random rng = new Random(42);
        for (int i = 0; i < 10000; i++) {
            Stage s = BeastStages.roll(rng);
            if (s.ordinal() < Stage.COPPER.ordinal() || s.ordinal() > Stage.MONARCH.ordinal()) {
                return false;
            }
        }
        return true;
    }

    private static boolean rollCountsValid() {
        Random rng = new Random(7);
        for (Stage s : Stage.values()) {
            if (s == Stage.FOUNDATION) continue;
            for (int i = 0; i < 200; i++) {
                int n = ScaleDrops.rollCount(rng, s);
                if (n != 0 && n != ScaleDrops.someScalesFor(s) && n != ScaleDrops.maxScalesFor(s)) {
                    return false;
                }
            }
        }
        return true;
    }
}
