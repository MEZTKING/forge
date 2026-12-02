/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.mse.ext;

import forge.game.Game;
import forge.game.GameEntityCounterTable;
import forge.game.ability.AbilityKey;
import forge.game.card.Card;
import forge.game.card.CounterEnumType;
import forge.game.mse.MseEffectPiece;
import forge.game.player.Player;
import forge.game.spellability.SpellAbility;

/**
 * Story Mode 3 — Code Immortality Lock upkeep tick ({@code DB$ Mse | Mse$ code-lock-tick}):
 * if you control 3+ differently-named Code bearers at your upkeep, adds a charge counter to the
 * Story Mode card (winning the game at 3 consecutive upkeeps); otherwise resets the count to 0.
 */
public final class CodeImmortalityTickEffect implements MseEffectPiece {
    public static final int REQUIRED_TURNS = 3;

    @Override
    public String name() {
        return "code-lock-tick";
    }

    @Override
    public void resolve(final SpellAbility sa) {
        final Card host = sa.getHostCard();
        if (host == null) {
            return;
        }
        final Player you = host.getController();
        final Game game = host.getGame();
        if (you == null || game == null) {
            return;
        }
        if (CodeSystem.countDistinctCodeBearers(you) >= CodeImmortalityNoLoseReplacement.REQUIRED_BEARERS) {
            host.addCounterInternal(CounterEnumType.CHARGE, 1, you, true, new GameEntityCounterTable(), AbilityKey.newMap());
            host.updateStateForView();
            if (host.getCounters(CounterEnumType.CHARGE) >= REQUIRED_TURNS) {
                you.altWinBySpellEffect(host.getName());
                game.getAction().checkGameOverCondition();
            }
        } else {
            final int cur = host.getCounters(CounterEnumType.CHARGE);
            if (cur > 0) {
                host.subtractCounter(CounterEnumType.CHARGE, cur, you);
                host.updateStateForView();
            }
        }
    }
}
