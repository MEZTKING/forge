/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.mse.ext;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import forge.game.CardTraitBase;
import forge.game.Game;
import forge.game.GameEntityCounterTable;
import forge.game.card.Card;
import forge.game.card.CardState;
import forge.game.card.CounterEnumType;
import forge.game.card.ICardTraitChanges;
import forge.game.card.perpetual.PerpetualAbilities;
import forge.game.card.perpetual.PerpetualKeywords;
import forge.game.event.GameEventCardStatsChanged;
import forge.game.keyword.Keyword;
import forge.game.keyword.KeywordInterface;
import forge.game.player.Player;
import forge.game.replacement.ReplacementEffect;
import forge.game.replacement.ReplacementHandler;
import forge.game.spellability.SpellAbility;
import forge.game.staticability.StaticAbility;
import forge.game.staticability.StaticAbilityMode;
import forge.game.trigger.Trigger;
import forge.game.trigger.TriggerHandler;
import forge.game.zone.ZoneType;

/**
 * Shared state-machine helpers for the Lelouch Code &amp; Geass system (Stage B,
 * {@code plans/lelouch-code-spec.md}).
 */
public final class CodeSystem {
    public static final int MAX_GEASS_LEVEL = 3;
    public static final int RUNAWAY_GEASS_LEVEL = 4;

    private static final String RUNAWAY_STATIC =
            "Mode$ Continuous | Affected$ Card.Self | AddPower$ 3 | AddToughness$ 3 | AddKeyword$ Menace | "
            + "Description$ Elevated Evolution (Runaway Geass: +3/+3 and menace)";
    private static final String RUNAWAY_COPY_TRIG =
            "Mode$ Mse | MseTrigger$ runaway-geass-copy | TriggerZones$ Battlefield | Execute$ RunawayCopyGeass | "
            + "TriggerDescription$ Elevated Evolution (Whenever you activate a Geass ability of CARDNAME, copy it. "
            + "You may choose new targets for the copy.)";
    private static final String RUNAWAY_UPKEEP_TRIG =
            "Mode$ Phase | Phase$ Upkeep | ValidPlayer$ You | TriggerZones$ Battlefield | Execute$ RunawayLoseLife | "
            + "TriggerDescription$ Elevated Evolution (At the beginning of your upkeep, you lose 2 life.)";
    private static final String RUNAWAY_EXILE_REP =
            "Event$ Moved | ValidCard$ Card.Self | Origin$ Battlefield | ExcludeDestination$ Exile | "
            + "ReplaceWith$ RunawayExile | Description$ Elevated Evolution (If CARDNAME would leave the battlefield, exile it instead.)";

    private static final String CODE_STATIC =
            "Mode$ Continuous | Affected$ Card.Self | Mse$ code-bearer | "
            + "Description$ Code bearer (indestructible; damage and destroy effects don't affect it)";
    private static final String CODE_NO_SAC =
            "Mode$ CantSacrifice | ValidCard$ Card.Self | Description$ Code bearer (can't be sacrificed)";
    private static final String CODE_REP_CANT =
            "Event$ Mse | MseReplacement$ code-bearer | ActiveZones$ Battlefield | Layer$ CantHappen | "
            + "Description$ Code bearer (destroy and Geass counters don't affect it; can still be exiled)";
    private static final String CODE_REP_DMG =
            "Event$ Mse | MseReplacement$ code-bearer-damage | ActiveZones$ Battlefield | ReplaceWith$ CodeBearerDamage | "
            + "Description$ Code bearer (damage doesn't affect it; lethal damage from a Fully Awakened creature may take its Code)";
    private static final String CODE_CONTRACT_TRIG =
            "Mode$ Phase | Phase$ Upkeep | ValidPlayer$ You | TriggerZones$ Battlefield | ActivationLimit$ 1 | "
            + "IsPresent$ Creature.YouCtrl+Other+counters_GE3_GEASSLEVEL+!counters_GE1_CODE | "
            + "Execute$ CodeContract | TriggerDescription$ Code Contract (At the beginning of your upkeep, you may "
            + "pass this Code to a Fully Awakened creature you control; once per turn, this bearer stays.)";

    private CodeSystem() {
    }

    /** True while the card holds a Code (also makes it a Code user). */
    public static boolean isCodeBearer(final Card card) {
        return card != null && card.getCounters(CounterEnumType.CODE) > 0;
    }

    /** True when the creature has reached Geass Level 3 and does not already hold a Code. */
    public static boolean isFullyAwakened(final Card card) {
        return card != null
                && card.isCreature()
                && card.getCounters(CounterEnumType.GEASSLEVEL) >= MAX_GEASS_LEVEL
                && !isCodeBearer(card);
    }

    /** True when {@code amount} damage from {@code source} would be lethal to {@code target}. */
    public static boolean isLethalTo(final Card source, final int amount, final Card target) {
        if (amount <= 0 || target == null || !target.isCreature()) {
            return false;
        }
        if (source != null && source.hasKeyword(Keyword.DEATHTOUCH)) {
            return true;
        }
        return amount >= target.getLethalDamage();
    }

    /** True when a card trait (ability, trigger, static, replacement) is marked as a Geass Ability. */
    public static boolean isGeassTrait(final CardTraitBase trait) {
        if (trait == null) {
            return false;
        }
        if ("True".equalsIgnoreCase(trait.getParam("MseGeass"))) {
            return true;
        }
        final String desc = trait.getParam("Description");
        if (desc != null) {
            final String low = desc.toLowerCase(Locale.ROOT);
            if (low.contains("(geass ability)") || low.contains("[geass ability]")) {
                return true;
            }
        }
        final String trigDesc = trait.getParam("TriggerDescription");
        if (trigDesc != null) {
            final String low = trigDesc.toLowerCase(Locale.ROOT);
            if (low.contains("(geass ability)") || low.contains("[geass ability]")) {
                return true;
            }
        }
        final String spellDesc = trait.getParam("SpellDescription");
        if (spellDesc != null) {
            final String low = spellDesc.toLowerCase(Locale.ROOT);
            if (low.contains("(geass ability)") || low.contains("[geass ability]")) {
                return true;
            }
        }
        return false;
    }

    /** True while the creature is in Elevated Evolution (Runaway Geass, 4th+ Geass use). */
    public static boolean isRunawayGeass(final Card card) {
        return card != null
                && card.isCreature()
                && card.getCounters(CounterEnumType.GEASSLEVEL) >= RUNAWAY_GEASS_LEVEL
                && !isCodeBearer(card);
    }

    /** Counts how many differently-named Code bearers {@code player} controls on the battlefield. */
    public static int countDistinctCodeBearers(final Player player) {
        if (player == null) {
            return 0;
        }
        final Set<String> names = new HashSet<>();
        for (final Card c : player.getCardsIn(ZoneType.Battlefield)) {
            if (isCodeBearer(c) && c.getName() != null) {
                names.add(c.getName().toLowerCase(Locale.ROOT));
            }
        }
        return names.size();
    }

    /** True when a trait belongs to Elevated Evolution (Runaway Geass). */
    public static boolean isRunawayTrait(final CardTraitBase trait) {
        if (trait == null) {
            return false;
        }
        if (trait instanceof Trigger tr) {
            final String exec = tr.getParam("Execute");
            if ("RunawayCopyGeass".equals(exec) || "RunawayLoseLife".equals(exec)) {
                return true;
            }
        }
        if (trait instanceof ReplacementEffect re && "RunawayExile".equals(re.getParam("ReplaceWith"))) {
            return true;
        }
        final String desc = trait.getParam("Description");
        return desc != null && desc.contains("Elevated Evolution");
    }

    /** True when a trait should be stripped on Code inheritance (own Geass abilities and Runaway Geass). */
    public static boolean isGeassOrRunawayTrait(final CardTraitBase trait) {
        return isGeassTrait(trait) || isRunawayTrait(trait);
    }

    /** Adds counters through Forge's counter table so replacements and triggers run cleanly. */
    public static void putCounter(final Card card, final CounterEnumType type, final int n,
                                  final Player actor, final SpellAbility cause) {
        if (card == null || n <= 0) {
            return;
        }
        final GameEntityCounterTable table = new GameEntityCounterTable();
        card.addCounter(type, n, actor, table);
        table.replaceCounterEffect(card.getGame(), cause);
    }

    /**
     * Applies Elevated Evolution (Runaway Geass) once on the creature's 4th Geass activation:
     * +3/+3, Menace, copies its own Geass activations, loses 2 life on upkeep, and exiles it if it leaves play.
     */
    public static void applyRunawayGeass(final Card card, final Player actor, final SpellAbility cause) {
        if (card == null || !card.isInPlay() || isCodeBearer(card)) {
            return;
        }
        final Game game = card.getGame();
        final long ts = game.getNextTimestamp();
        final Map<String, String> svars = new LinkedHashMap<>();
        svars.put("RunawayCopyGeass", "DB$ CopySpellAbility | Defined$ TriggeredSpellAbility | MayChooseTarget$ True");
        svars.put("RunawayLoseLife", "DB$ LoseLife | Defined$ You | LifeAmount$ 2");
        svars.put("RunawayExile", "DB$ ChangeZone | Defined$ ReplacedCard | Origin$ Battlefield | Destination$ Exile");
        for (final Map.Entry<String, String> e : svars.entrySet()) {
            card.setSVar(e.getKey(), e.getValue());
        }
        card.addChangedSVars(svars, ts, 0);

        final List<StaticAbility> statics = new ArrayList<>();
        statics.add(StaticAbility.create(RUNAWAY_STATIC, card, card.getCurrentState(), false));
        final List<Trigger> triggers = new ArrayList<>();
        triggers.add(TriggerHandler.parseTrigger(RUNAWAY_COPY_TRIG, card, false, card.getCurrentState()));
        triggers.add(TriggerHandler.parseTrigger(RUNAWAY_UPKEEP_TRIG, card, false, card.getCurrentState()));
        final List<ReplacementEffect> reps = new ArrayList<>();
        reps.add(ReplacementHandler.parseReplacement(RUNAWAY_EXILE_REP, card, false, card.getCurrentState()));

        final ICardTraitChanges changes = card.addChangedCardTraits(
                new ArrayList<>(), triggers, reps, statics, null, ts, 0);
        card.addPerpetual(new PerpetualAbilities(ts, changes));
        card.updateStateForView();
        game.getAction().checkStaticAbilities(false);
        game.getTriggerHandler().registerActiveTrigger(card, false);
        game.fireEvent(new GameEventCardStatsChanged(card));
    }

    /**
     * Records a creature activating a Geass ability: removes Dormant to reach Geass Level 1,
     * advances Geass Level up to 3 (Fully Awakened), and triggers Elevated Evolution (Runaway Geass)
     * once on the 4th activation.
     */
    public static int recordGeassUse(final Card card, final Player actor, final SpellAbility cause) {
        if (card == null || isCodeBearer(card)) {
            return card == null ? 0 : card.getCounters(CounterEnumType.GEASSLEVEL);
        }
        final int dormant = card.getCounters(CounterEnumType.DORMANT);
        if (dormant > 0) {
            card.subtractCounter(CounterEnumType.DORMANT, dormant, actor);
            if (card.getCounters(CounterEnumType.GEASSLEVEL) < 1) {
                putCounter(card, CounterEnumType.GEASSLEVEL, 1, actor, cause);
            }
            return card.getCounters(CounterEnumType.GEASSLEVEL);
        }
        final int level = card.getCounters(CounterEnumType.GEASSLEVEL);
        if (level < MAX_GEASS_LEVEL) {
            putCounter(card, CounterEnumType.GEASSLEVEL, 1, actor, cause);
        } else if (level == MAX_GEASS_LEVEL) {
            putCounter(card, CounterEnumType.GEASSLEVEL, 1, actor, cause);
            applyRunawayGeass(card, actor, cause);
        }
        return card.getCounters(CounterEnumType.GEASSLEVEL);
    }

    private static boolean isCodeScaffolding(final CardTraitBase trait) {
        if (trait instanceof Trigger tr) {
            final String exec = tr.getParam("Execute");
            return "CodeMark".equals(exec) || "CodeContract".equals(exec);
        }
        if (trait instanceof ReplacementEffect re) {
            final String mse = re.getParam("MseReplacement");
            return "code-bearer".equalsIgnoreCase(mse) || "code-bearer-damage".equalsIgnoreCase(mse);
        }
        if (trait instanceof StaticAbility st) {
            return "code-bearer".equalsIgnoreCase(st.getParam("Mse"))
                    || st.getMode().contains(StaticAbilityMode.CantSacrifice);
        }
        return false;
    }

    /**
     * Transfers a Code from {@code oldBearer} to {@code taker}:
     * <ul>
     *   <li>{@code taker} inherits {@code oldBearer}'s non-Geass abilities and keywords until end of game.</li>
     *   <li>{@code taker} loses its own Geass abilities, Geass Level, Dormant, and Geass counters.</li>
     *   <li>{@code taker} gains {@code CODE} and full Code bearer protection.</li>
     *   <li>When {@code exileOldBearer} is true (Taking by force), {@code oldBearer} loses {@code CODE}
     *       and is exiled immediately. On Contract ({@code exileOldBearer == false}), {@code oldBearer} stays.</li>
     * </ul>
     */
    public static boolean inheritCode(final Card oldBearer, final Card taker,
                                      final boolean exileOldBearer, final SpellAbility cause) {
        if (oldBearer == null || taker == null || oldBearer == taker
                || !taker.isInPlay() || isCodeBearer(taker)) {
            return false;
        }
        final Game game = taker.getGame();
        final long ts = game.getNextTimestamp();
        final Player actor = cause != null && cause.getActivatingPlayer() != null
                ? cause.getActivatingPlayer()
                : taker.getController();

        final CardState srcState = oldBearer.getCurrentState();
        final List<SpellAbility> addedAbilities = new ArrayList<>();
        for (final SpellAbility sa : srcState.getSpellAbilities()) {
            if (sa.isIntrinsic() && sa.getKeyword() == null && !sa.isSpell() && !isGeassTrait(sa)) {
                addedAbilities.add(sa.copy(taker, false, true));
            }
        }
        final List<Trigger> addedTriggers = new ArrayList<>();
        for (final Trigger tr : srcState.getTriggers()) {
            if (tr.isIntrinsic() && tr.getKeyword() == null && !isGeassTrait(tr) && !isCodeScaffolding(tr)) {
                addedTriggers.add(tr.copy(taker, false, true));
            }
        }
        final List<ReplacementEffect> addedReplacements = new ArrayList<>();
        for (final ReplacementEffect re : srcState.getReplacementEffects()) {
            if (re.isIntrinsic() && re.getKeyword() == null && !isGeassTrait(re) && !isCodeScaffolding(re)) {
                addedReplacements.add(re.copy(taker, false, true));
            }
        }
        final List<StaticAbility> addedStatics = new ArrayList<>();
        for (final StaticAbility st : srcState.getStaticAbilities()) {
            if (st.isIntrinsic() && st.getKeyword() == null && !isGeassTrait(st) && !isCodeScaffolding(st)) {
                addedStatics.add(st.copy(taker, false, true));
            }
        }
        final List<String> addedKeywords = new ArrayList<>();
        for (final KeywordInterface kw : srcState.getIntrinsicKeywords()) {
            final String orig = kw.getOriginal();
            if (orig != null && !orig.isEmpty() && !orig.startsWith("MseFaction:")) {
                addedKeywords.add(orig);
            }
        }

        // Copy SVars referenced by inherited abilities/triggers/replacements, plus Code bearer SVars.
        final Map<String, String> copiedSVars = new LinkedHashMap<>();
        for (final Map.Entry<String, String> e : oldBearer.getSVars().entrySet()) {
            if (!"CodeMark".equals(e.getKey()) && !taker.hasSVar(e.getKey())) {
                copiedSVars.put(e.getKey(), e.getValue());
            }
        }
        copiedSVars.put("CodeBearerDamage", "DB$ Mse | Mse$ code-take-by-force");
        copiedSVars.put("CodeContract", "DB$ Mse | Mse$ code-contract");
        for (final Map.Entry<String, String> e : copiedSVars.entrySet()) {
            taker.setSVar(e.getKey(), e.getValue());
        }
        taker.addChangedSVars(copiedSVars, ts, 0);

        // Grant full Code bearer protection and upkeep Contract to the new bearer.
        addedStatics.add(StaticAbility.create(CODE_STATIC, taker, taker.getCurrentState(), false));
        addedStatics.add(StaticAbility.create(CODE_NO_SAC, taker, taker.getCurrentState(), false));
        addedReplacements.add(ReplacementHandler.parseReplacement(CODE_REP_CANT, taker, false, taker.getCurrentState()));
        addedReplacements.add(ReplacementHandler.parseReplacement(CODE_REP_DMG, taker, false, taker.getCurrentState()));
        addedTriggers.add(TriggerHandler.parseTrigger(CODE_CONTRACT_TRIG, taker, false, taker.getCurrentState()));

        if (!addedKeywords.isEmpty()) {
            taker.addChangedCardKeywords(addedKeywords, null, false, ts, null);
            taker.addPerpetual(new PerpetualKeywords(ts, addedKeywords, null, false));
        }

        // Apply inherited non-Geass traits and strip taker's own Geass / Runaway Geass traits in Layer 6 (perpetual).
        final ICardTraitChanges changes = taker.addChangedCardTraits(
                addedAbilities, addedTriggers, addedReplacements, addedStatics,
                CodeSystem::isGeassOrRunawayTrait, ts, 0);
        taker.addPerpetual(new PerpetualAbilities(ts, changes));

        // Clear taker's Geass Level, Dormant and Geass markers; mark as Code bearer.
        final int gl = taker.getCounters(CounterEnumType.GEASSLEVEL);
        if (gl > 0) {
            taker.subtractCounter(CounterEnumType.GEASSLEVEL, gl, actor);
        }
        final int dormant = taker.getCounters(CounterEnumType.DORMANT);
        if (dormant > 0) {
            taker.subtractCounter(CounterEnumType.DORMANT, dormant, actor);
        }
        final int geass = taker.getCounters(CounterEnumType.GEASS);
        if (geass > 0) {
            taker.subtractCounter(CounterEnumType.GEASS, geass, actor);
        }
        putCounter(taker, CounterEnumType.CODE, 1, actor, cause);

        if (exileOldBearer && oldBearer.isInPlay()) {
            final int oldCode = oldBearer.getCounters(CounterEnumType.CODE);
            if (oldCode > 0) {
                oldBearer.subtractCounter(CounterEnumType.CODE, oldCode, actor);
            }
            game.getAction().exile(oldBearer, cause, null);
        }

        taker.updateStateForView();
        game.getAction().checkStaticAbilities(false);
        game.fireEvent(new GameEventCardStatsChanged(taker));
        return true;
    }
}
