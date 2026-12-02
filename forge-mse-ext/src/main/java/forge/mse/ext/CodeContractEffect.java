/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.mse.ext;

import forge.game.card.Card;
import forge.game.mse.MseEffectPiece;
import forge.game.player.Player;
import forge.game.spellability.SpellAbility;
import forge.util.collect.FCollection;

/**
 * Code Contract ({@code DB$ Mse | Mse$ code-contract}): at the beginning of your upkeep (once per bearer
 * each turn), a Code bearer may pass its Code to a Fully Awakened creature you control; the bearer stays.
 */
public final class CodeContractEffect implements MseEffectPiece {
    @Override
    public String name() {
        return "code-contract";
    }

    @Override
    public boolean aiShouldPlay(final Player aiPlayer, final SpellAbility sa) {
        return true;
    }

    @Override
    public Card aiChooseCard(final Player aiPlayer, final SpellAbility sa,
                             final Iterable<Card> options, final boolean isOptional) {
        Card best = null;
        int bestScore = Integer.MIN_VALUE;
        for (final Card c : options) {
            final int score = c.getNetPower() + c.getNetToughness();
            if (score > bestScore) {
                bestScore = score;
                best = c;
            }
        }
        return best;
    }

    @Override
    public void resolve(final SpellAbility sa) {
        final Card bearer = sa.getHostCard();
        final Player you = sa.getActivatingPlayer();
        if (bearer == null || you == null || !bearer.isInPlay()) {
            return;
        }
        final FCollection<Card> eligible = new FCollection<>();
        for (final Card c : you.getCreaturesInPlay()) {
            if (c != bearer && CodeSystem.isFullyAwakened(c)) {
                eligible.add(c);
            }
        }
        if (eligible.isEmpty()) {
            return;
        }
        final String prompt = "Choose a Fully Awakened creature to inherit " + bearer.getName() + "'s Code (optional)";
        final Card taker = you.getController().chooseSingleEntityForEffect(eligible, sa, prompt, true, null);
        if (taker != null && taker.isInPlay() && CodeSystem.isFullyAwakened(taker)) {
            CodeSystem.inheritCode(bearer, taker, false, sa);
        }
    }
}
