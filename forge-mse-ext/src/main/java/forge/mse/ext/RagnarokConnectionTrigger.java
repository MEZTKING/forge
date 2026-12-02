/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.mse.ext;

import java.util.Locale;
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
 * Story Mode 5 — Ragnarok Connection ({@code T:Mode$ Mse | MseTrigger$ ragnarok-connection}):
 * at the beginning of your upkeep, if you control a Code-holding Lelouch and C.C. and there are
 * 5 or more creatures on the battlefield, triggers {@link RagnarokConnectionEffect}.
 */
public final class RagnarokConnectionTrigger implements MseTriggerPiece {
    public static final int MIN_CREATURES = 5;

    @Override
    public String name() {
        return "ragnarok-connection";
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
        boolean hasCodeLelouch = false;
        boolean hasCC = false;
        for (final Card c : you.getCardsIn(ZoneType.Battlefield)) {
            final String low = c.getName() == null ? "" : c.getName().toLowerCase(Locale.ROOT);
            if (low.contains("lelouch") && c.getCounters(CounterEnumType.CODE) > 0) {
                hasCodeLelouch = true;
            }
            if (low.contains("c.c.")) {
                hasCC = true;
            }
        }
        if (!hasCodeLelouch || !hasCC) {
            return false;
        }
        int creatures = 0;
        for (final Card c : game.getCardsIn(ZoneType.Battlefield)) {
            if (c.isCreature()) {
                creatures++;
            }
        }
        return creatures >= MIN_CREATURES;
    }

    @Override
    public void setTriggeringObjects(final Trigger trigger, final SpellAbility sa,
                                     final Map<AbilityKey, Object> runParams) {
        sa.setTriggeringObjectsFrom(runParams, AbilityKey.Player);
    }
}
