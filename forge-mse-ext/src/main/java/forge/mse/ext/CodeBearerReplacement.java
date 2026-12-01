package forge.mse.ext;

import java.util.Map;
import java.util.Set;

import forge.game.ability.AbilityKey;
import forge.game.card.Card;
import forge.game.mse.MseReplacementPiece;
import forge.game.replacement.ReplacementEffect;
import forge.game.replacement.ReplacementType;

/**
 * Code bearer on the extension layer (Lelouch deck): damage, destroy effects, and Geass counters do not
 * affect a Code bearer (while exile still removes it). Used at the CantHappen layer alongside
 * {@link CodeBearerStatic} and CantBeSacrificed.
 */
public final class CodeBearerReplacement implements MseReplacementPiece {
    @Override
    public String name() {
        return "code-bearer";
    }

    @Override
    public Set<ReplacementType> modes() {
        return Set.of(ReplacementType.DamageDone, ReplacementType.Destroy, ReplacementType.AddCounter);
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
        if (runParams.containsKey(AbilityKey.CounterType)) {
            final Object ct = runParams.get(AbilityKey.CounterType);
            return ct != null && "GEASS".equalsIgnoreCase(String.valueOf(ct));
        }
        return true;
    }
}
