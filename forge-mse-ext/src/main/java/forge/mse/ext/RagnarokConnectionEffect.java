/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.mse.ext;

import forge.game.Game;
import forge.game.card.Card;
import forge.game.card.CardCollection;
import forge.game.mse.MseEffectPiece;
import forge.game.player.GameLossReason;
import forge.game.player.Player;
import forge.game.spellability.SpellAbility;
import forge.game.zone.ZoneType;

/**
 * Story Mode 5 — Ragnarok Connection effect ({@code DB$ Mse | Mse$ ragnarok-connection}):
 * exiles all creatures on the battlefield, then each opponent with no cards in hand loses the game.
 */
public final class RagnarokConnectionEffect implements MseEffectPiece {
    @Override
    public String name() {
        return "ragnarok-connection";
    }

    @Override
    public void resolve(final SpellAbility sa) {
        final Card host = sa.getHostCard();
        if (host == null) {
            return;
        }
        final Game game = host.getGame();
        final Player you = host.getController();
        if (game == null || you == null) {
            return;
        }
        final CardCollection creatures = new CardCollection();
        for (final Card c : game.getCardsIn(ZoneType.Battlefield)) {
            if (c.isCreature()) {
                creatures.add(c);
            }
        }
        for (final Card c : creatures) {
            if (c.isInPlay()) {
                game.getAction().exile(c, sa, null);
            }
        }
        for (final Player opp : you.getOpponents()) {
            if (opp.getCardsIn(ZoneType.Hand).isEmpty()) {
                opp.loseConditionMet(GameLossReason.SpellEffect, host.getName());
            }
        }
        game.getAction().checkGameOverCondition();
    }
}
