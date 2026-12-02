/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.mse.ext;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import forge.game.ability.AbilityKey;
import forge.game.card.Card;
import forge.game.card.CardCollection;
import forge.game.mse.MseTriggerPiece;
import forge.game.player.Player;
import forge.game.spellability.SpellAbility;
import forge.game.trigger.Trigger;
import forge.game.trigger.TriggerType;
import forge.game.zone.ZoneType;

/**
 * Story Mode 4 — The Black Rebellion ({@code T:Mode$ Mse | MseTrigger$ black-rebellion}):
 * when you declare 7 or more attacking creatures with different names in a single combat while
 * you control The Black Knights, you win the game.
 */
public final class BlackRebellionTrigger implements MseTriggerPiece {
    public static final int REQUIRED_ATTACKERS = 7;

    @Override
    public String name() {
        return "black-rebellion";
    }

    @Override
    public Set<TriggerType> modes() {
        return Set.of(TriggerType.AttackersDeclared);
    }

    @Override
    public boolean performTest(final Trigger trigger, final Map<AbilityKey, Object> runParams) {
        final Card host = trigger.getHostCard();
        final Player you = host == null ? null : host.getController();
        if (you == null || runParams.get(AbilityKey.AttackingPlayer) != you) {
            return false;
        }
        boolean controlsBlackKnights = false;
        for (final Card c : you.getCardsIn(ZoneType.Battlefield)) {
            final String name = c.getName();
            if (name != null && name.toLowerCase(Locale.ROOT).contains("the black knights")) {
                controlsBlackKnights = true;
                break;
            }
        }
        if (!controlsBlackKnights) {
            return false;
        }
        final Object rawAttackers = runParams.get(AbilityKey.Attackers);
        if (!(rawAttackers instanceof CardCollection attackers)) {
            return false;
        }
        final Set<String> names = new HashSet<>();
        for (final Card c : attackers) {
            if (c != null && c.getController() == you && c.getName() != null) {
                names.add(c.getName().toLowerCase(Locale.ROOT));
            }
        }
        return names.size() >= REQUIRED_ATTACKERS;
    }

    @Override
    public void setTriggeringObjects(final Trigger trigger, final SpellAbility sa,
                                     final Map<AbilityKey, Object> runParams) {
        sa.setTriggeringObjectsFrom(runParams, AbilityKey.AttackingPlayer);
    }
}
