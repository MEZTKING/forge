/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.mse.ext;

import java.util.Map;
import java.util.Set;

import com.google.common.collect.Multiset;

import forge.game.ability.AbilityKey;
import forge.game.card.Card;
import forge.game.card.CounterEnumType;
import forge.game.card.CounterType;
import forge.game.mse.MseReplacementPiece;
import forge.game.replacement.ReplacementEffect;
import forge.game.replacement.ReplacementType;

/**
 * Code bearer on the extension layer (Lelouch deck): destroy effects and Geass counters do not
 * affect a Code bearer (while exile still removes it, and non-Geass counters such as CODE still apply).
 * Damage is handled separately by {@link CodeBearerDamageReplacement} on {@code ReplacementLayer.Other}.
 */
public final class CodeBearerReplacement implements MseReplacementPiece {
    @Override
    public String name() {
        return "code-bearer";
    }

    @Override
    public Set<ReplacementType> modes() {
        return Set.of(ReplacementType.Destroy, ReplacementType.AddCounter);
    }

    private static boolean isGeassCounter(final Object ct) {
        if (ct instanceof CounterType type) {
            return type.is(CounterEnumType.GEASS) || "GEASS".equalsIgnoreCase(type.getName());
        }
        return ct != null && "GEASS".equalsIgnoreCase(String.valueOf(ct));
    }

    @Override
    public boolean canReplace(final ReplacementEffect effect, final Map<AbilityKey, Object> runParams) {
        final Card host = effect.getHostCard();
        if (host == null) {
            return false;
        }
        final Object affected = runParams.get(AbilityKey.Affected);
        final Object card = runParams.get(AbilityKey.Card);
        final boolean isHost = affected == host || card == host;
        if (!isHost) {
            return false;
        }
        if (runParams.containsKey(AbilityKey.CounterMap)) {
            final Object rawMap = runParams.get(AbilityKey.CounterMap);
            if (rawMap instanceof Map<?, ?> counterMap) {
                for (final Object val : counterMap.values()) {
                    if (val instanceof Multiset<?> set) {
                        for (final Object entry : set.elementSet()) {
                            if (isGeassCounter(entry)) {
                                return true;
                            }
                        }
                    }
                }
            }
            return false;
        }
        if (runParams.containsKey(AbilityKey.CounterType)) {
            return isGeassCounter(runParams.get(AbilityKey.CounterType));
        }
        return true;
    }
}
