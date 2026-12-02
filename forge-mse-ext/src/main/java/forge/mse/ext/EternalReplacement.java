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
import forge.game.keyword.Keyword;
import forge.game.mse.MseReplacementPiece;
import forge.game.replacement.ReplacementEffect;
import forge.game.replacement.ReplacementType;

/**
 * Eternal ({@code R:Event$ Mse | MseReplacement$ eternal | ActiveZones$ Battlefield | Prevent$ True}):
 * ignores any single instance of damage that would not be lethal on its own (can only be killed
 * in one lethal instance of damage).
 */
public final class EternalReplacement implements MseReplacementPiece {
    @Override
    public String name() {
        return "eternal";
    }

    @Override
    public Set<ReplacementType> modes() {
        return Set.of(ReplacementType.DamageDone);
    }

    @Override
    public boolean canReplace(final ReplacementEffect effect, final Map<AbilityKey, Object> runParams) {
        final Card host = effect.getHostCard();
        if (host == null || !host.isCreature() || runParams.get(AbilityKey.Affected) != host) {
            return false;
        }
        final Object rawAmount = runParams.get(AbilityKey.DamageAmount);
        if (!(rawAmount instanceof Integer amount) || amount <= 0) {
            return false;
        }
        final Object rawSource = runParams.get(AbilityKey.DamageSource);
        if (rawSource instanceof Card source
                && source.hasKeyword(Keyword.DEATHTOUCH)
                && !host.hasKeyword("MseDeathtouchImmune")) {
            return false;
        }
        return amount < host.getNetToughness();
    }
}
