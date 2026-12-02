/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.mse.ext;

import java.util.Map;
import java.util.Set;

import forge.game.ability.AbilityKey;
import forge.game.card.Card;
import forge.game.mse.MseReplacementPiece;
import forge.game.player.Player;
import forge.game.replacement.ReplacementEffect;
import forge.game.replacement.ReplacementType;

/**
 * Story Mode 3 — Code Immortality Lock (opponents-can't-win half, {@code MseReplacement$ code-lock-no-win}):
 * while you control 3 or more differently-named Code bearers, your opponents can't win the game.
 */
public final class CodeImmortalityNoWinReplacement implements MseReplacementPiece {
    @Override
    public String name() {
        return "code-lock-no-win";
    }

    @Override
    public Set<ReplacementType> modes() {
        return Set.of(ReplacementType.GameWin);
    }

    @Override
    public boolean canReplace(final ReplacementEffect effect, final Map<AbilityKey, Object> runParams) {
        final Card host = effect.getHostCard();
        final Player you = host == null ? null : host.getController();
        final Object affected = runParams.get(AbilityKey.Affected);
        if (you == null || !(affected instanceof Player p) || p == you) {
            return false;
        }
        return CodeSystem.countDistinctCodeBearers(you) >= CodeImmortalityNoLoseReplacement.REQUIRED_BEARERS;
    }
}
