/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.mse.ext;

import java.util.Map;
import java.util.Set;

import forge.game.Game;
import forge.game.ability.AbilityKey;
import forge.game.card.Card;
import forge.game.card.CounterEnumType;
import forge.game.mse.MseTriggerPiece;
import forge.game.phase.PhaseType;
import forge.game.player.Player;
import forge.game.spellability.SpellAbility;
import forge.game.trigger.Trigger;
import forge.game.trigger.TriggerType;
import forge.game.zone.ZoneType;

/**
 * Story Mode 2 — World Under Geass ({@code T:Mode$ Mse | MseTrigger$ world-under-geass}):
 * at the beginning of your upkeep, if there are at least 3 creatures with Geass counters on the
 * battlefield and you control all of them, you win the game.
 */
public final class WorldUnderGeassTrigger implements MseTriggerPiece {
    public static final int MIN_GEASS_CREATURES = 3;

    @Override
    public String name() {
        return "world-under-geass";
    }

    @Override
    public Set<TriggerType> modes() {
        return Set.of(TriggerType.Phase);
    }

    @Override
    public boolean performTest(final Trigger trigger, final Map<AbilityKey, Object> runParams) {
        final Card host = trigger.getHostCard();
        if (host == null) {
            return false;
        }
        final Game game = host.getGame();
        final Player you = host.getController();
        if (game == null || you == null) {
            return false;
        }
        if (game.getPhaseHandler().getPhase() != PhaseType.UPKEEP
                || runParams.get(AbilityKey.Player) != you) {
            return false;
        }
        int totalGeass = 0;
        for (final Card c : game.getCardsIn(ZoneType.Battlefield)) {
            if (c.isCreature() && c.getCounters(CounterEnumType.GEASS) > 0) {
                if (c.getController() != you) {
                    return false;
                }
                totalGeass++;
            }
        }
        return totalGeass >= MIN_GEASS_CREATURES;
    }

    @Override
    public void setTriggeringObjects(final Trigger trigger, final SpellAbility sa,
                                     final Map<AbilityKey, Object> runParams) {
        sa.setTriggeringObjectsFrom(runParams, AbilityKey.Player);
    }
}
