/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.mse.ext;

import forge.game.card.Card;
import forge.game.mse.MseEffectPiece;
import forge.game.player.Player;
import forge.game.spellability.SpellAbility;

/**
 * Records a Geass ability activation on the host creature ({@code DB$ Mse | Mse$ geass-use}):
 * removes Dormant to enter Geass Level 1, else increments Geass Level up to 3 (Fully Awakened).
 */
public final class GeassUseEffect implements MseEffectPiece {
    @Override
    public String name() {
        return "geass-use";
    }

    @Override
    public boolean aiShouldPlay(final Player aiPlayer, final SpellAbility sa) {
        return true;
    }

    @Override
    public void resolve(final SpellAbility sa) {
        final Card host = sa.getHostCard();
        if (host != null && host.isInPlay()) {
            CodeSystem.recordGeassUse(host, sa.getActivatingPlayer(), sa);
        }
    }
}
