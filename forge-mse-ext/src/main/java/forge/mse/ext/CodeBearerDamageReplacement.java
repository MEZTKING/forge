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
import forge.game.replacement.ReplacementEffect;
import forge.game.replacement.ReplacementType;

/**
 * Damage replacement for Code bearers on {@code ReplacementLayer.Other} (where Forge dispatches
 * {@link ReplacementType#DamageDone}). Runs alongside {@link CodeTakeByForceEffect}: prevents damage
 * to the bearer and offers immediate Code transfer when a Fully Awakened creature deals lethal damage.
 */
public final class CodeBearerDamageReplacement implements MseReplacementPiece {
    @Override
    public String name() {
        return "code-bearer-damage";
    }

    @Override
    public Set<ReplacementType> modes() {
        return Set.of(ReplacementType.DamageDone);
    }

    @Override
    public boolean canReplace(final ReplacementEffect effect, final Map<AbilityKey, Object> runParams) {
        final Card host = effect.getHostCard();
        if (host == null) {
            return false;
        }
        return runParams.get(AbilityKey.Affected) == host;
    }
}
