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
 * Story Mode 6 — Emperor of the New World ({@code T:Mode$ Mse | MseTrigger$ emperor-new-world}):
 * at the beginning of your upkeep, if you control a Fully Awakened or Code-holding Lelouch and
 * you have 100 or more life, you win the game.
 */
public final class EmperorNewWorldTrigger implements MseTriggerPiece {
    public static final int REQUIRED_LIFE = 100;

    @Override
    public String name() {
        return "emperor-new-world";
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
                || runParams.get(AbilityKey.Player) != you
                || you.getLife() < REQUIRED_LIFE) {
            return false;
        }
        for (final Card c : you.getCardsIn(ZoneType.Battlefield)) {
            final String low = c.getName() == null ? "" : c.getName().toLowerCase(Locale.ROOT);
            if (low.contains("lelouch")
                    && (c.getCounters(CounterEnumType.CODE) > 0
                        || c.getCounters(CounterEnumType.GEASSLEVEL) >= CodeSystem.MAX_GEASS_LEVEL)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void setTriggeringObjects(final Trigger trigger, final SpellAbility sa,
                                     final Map<AbilityKey, Object> runParams) {
        sa.setTriggeringObjectsFrom(runParams, AbilityKey.Player);
    }
}
