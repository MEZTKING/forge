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
 * Story Mode 3 — Code Immortality Lock (can't-lose half, {@code MseReplacement$ code-lock-no-lose}):
 * while you control 3 or more differently-named Code bearers, you can't lose the game.
 */
public final class CodeImmortalityNoLoseReplacement implements MseReplacementPiece {
    public static final int REQUIRED_BEARERS = 3;

    @Override
    public String name() {
        return "code-lock-no-lose";
    }

    @Override
    public Set<ReplacementType> modes() {
        return Set.of(ReplacementType.GameLoss);
    }

    @Override
    public boolean canReplace(final ReplacementEffect effect, final Map<AbilityKey, Object> runParams) {
        final Card host = effect.getHostCard();
        final Player you = host == null ? null : host.getController();
        if (you == null || runParams.get(AbilityKey.Affected) != you) {
            return false;
        }
        return CodeSystem.countDistinctCodeBearers(you) >= REQUIRED_BEARERS;
    }
}
