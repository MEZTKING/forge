package forge.game.mse;

import forge.game.card.Card;
import forge.game.player.Player;
import forge.game.spellability.SpellAbility;

/**
 * One effect a card script can name as {@code A:AB$ Mse | Mse$ <name>} (P4-B).
 *
 * <p>Pieces live in <code>forge-mse-ext</code>, not in forge-game; the game only knows this interface.</p>
 */
public interface MseEffectPiece {
    /** The name a script writes (lower-case with hyphens, stable). */
    String name();

    /** Do what the effect does; the host card, params and targets are on {@code sa} as for any effect. */
    void resolve(SpellAbility sa);

    /** AI advice: unannotated pieces default to off (annotated-only policy). */
    default boolean aiShouldPlay(final Player aiPlayer, final SpellAbility sa) {
        return false;
    }

    /** AI advice for an optional confirmation asked during {@link #resolve(SpellAbility)}. */
    default boolean aiConfirm(final Player aiPlayer, final SpellAbility sa) {
        return false;
    }

    /** AI advice for choosing one card during {@link #resolve(SpellAbility)}. */
    default Card aiChooseCard(final Player aiPlayer, final SpellAbility sa,
                              final Iterable<Card> options, final boolean isOptional) {
        if (isOptional) {
            return null;
        }
        for (final Card c : options) {
            return c;
        }
        return null;
    }
}
