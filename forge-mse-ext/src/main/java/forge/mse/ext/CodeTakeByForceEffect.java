/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.mse.ext;

import java.util.Map;

import forge.game.ability.AbilityKey;
import forge.game.card.Card;
import forge.game.mse.MseEffectPiece;
import forge.game.player.Player;
import forge.game.player.PlayerActionConfirmMode;
import forge.game.spellability.SpellAbility;

/**
 * Taking a Code by force ({@code DB$ Mse | Mse$ code-take-by-force}): run immediately by
 * {@link CodeBearerDamageReplacement}. If the damage source is a Fully Awakened creature dealing
 * lethal damage, its controller may immediately inherit the Code (exiling the old bearer).
 */
public final class CodeTakeByForceEffect implements MseEffectPiece {
    @Override
    public String name() {
        return "code-take-by-force";
    }

    @Override
    public boolean aiConfirm(final Player aiPlayer, final SpellAbility sa) {
        return true;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void resolve(final SpellAbility sa) {
        final Card bearer = sa.getHostCard();
        if (bearer == null || !bearer.isInPlay()) {
            return;
        }
        final Object rawParams = sa.getReplacingObject(AbilityKey.OriginalParams);
        if (!(rawParams instanceof Map<?, ?>)) {
            return;
        }
        final Map<AbilityKey, Object> orig = (Map<AbilityKey, Object>) rawParams;
        final Object rawSource = orig.get(AbilityKey.DamageSource);
        final Object rawAmount = orig.get(AbilityKey.DamageAmount);
        if (!(rawSource instanceof Card source) || !(rawAmount instanceof Integer amount)) {
            return;
        }
        if (!source.isInPlay() || !CodeSystem.isFullyAwakened(source)) {
            return;
        }
        if (!CodeSystem.isLethalTo(source, amount, bearer)) {
            return;
        }
        final Player takerController = source.getController();
        if (takerController == null) {
            return;
        }
        final String question = "Take the Code from " + bearer.getName() + " with " + source.getName() + "?";
        if (takerController.getController().confirmAction(sa, PlayerActionConfirmMode.OptionalChoose, question, null)) {
            CodeSystem.inheritCode(bearer, source, true, sa);
        }
    }
}
