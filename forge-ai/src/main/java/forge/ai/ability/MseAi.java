/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.ai.ability;

import java.util.Map;

import forge.ai.AiAbilityDecision;
import forge.ai.AiPlayDecision;
import forge.ai.SpellAbilityAi;
import forge.game.card.Card;
import forge.game.mse.MseEffectPiece;
import forge.game.mse.MseRegistry;
import forge.game.player.Player;
import forge.game.player.PlayerActionConfirmMode;
import forge.game.spellability.SpellAbility;

/**
 * AI adapter for extension-layer effects ({@code ApiType.Mse}).
 * Follows the annotated-only default: unannotated pieces are never played or confirmed by the AI on its own.
 */
public class MseAi extends SpellAbilityAi {
    private static MseEffectPiece piece(final SpellAbility sa) {
        return sa == null ? null : MseRegistry.effect(sa.getParam("Mse"));
    }

    @Override
    protected AiAbilityDecision canPlay(final Player aiPlayer, final SpellAbility sa) {
        final MseEffectPiece p = piece(sa);
        return p != null && p.aiShouldPlay(aiPlayer, sa)
                ? new AiAbilityDecision(100, AiPlayDecision.WillPlay)
                : new AiAbilityDecision(0, AiPlayDecision.CantPlayAi);
    }

    @Override
    public AiAbilityDecision chkDrawback(final Player aiPlayer, final SpellAbility sa) {
        final MseEffectPiece p = piece(sa);
        return p != null && p.aiShouldPlay(aiPlayer, sa)
                ? new AiAbilityDecision(100, AiPlayDecision.WillPlay)
                : new AiAbilityDecision(0, AiPlayDecision.CantPlayAi);
    }

    @Override
    protected AiAbilityDecision doTriggerNoCost(final Player aiPlayer, final SpellAbility sa, final boolean mandatory) {
        final MseEffectPiece p = piece(sa);
        if (mandatory || (p != null && p.aiShouldPlay(aiPlayer, sa))) {
            return new AiAbilityDecision(100, AiPlayDecision.WillPlay);
        }
        return new AiAbilityDecision(0, AiPlayDecision.CantPlayAi);
    }

    @Override
    public boolean confirmAction(final Player player, final SpellAbility sa, final PlayerActionConfirmMode mode,
                                 final String message, final Map<String, Object> params) {
        final MseEffectPiece p = piece(sa);
        return p != null && p.aiConfirm(player, sa);
    }

    @Override
    protected Card chooseSingleCard(final Player ai, final SpellAbility sa, final Iterable<Card> options,
                                    final boolean isOptional, final Player targetedPlayer,
                                    final Map<String, Object> params) {
        final MseEffectPiece p = piece(sa);
        if (p != null) {
            return p.aiChooseCard(ai, sa, options, isOptional);
        }
        if (isOptional) {
            return null;
        }
        for (final Card c : options) {
            return c;
        }
        return null;
    }
}
