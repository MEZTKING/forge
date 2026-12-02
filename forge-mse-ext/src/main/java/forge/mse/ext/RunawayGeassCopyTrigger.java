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
import forge.game.mse.MseTriggerPiece;
import forge.game.spellability.SpellAbility;
import forge.game.trigger.Trigger;
import forge.game.trigger.TriggerType;

/**
 * Elevated Evolution (Runaway Geass) copy trigger ({@code T:Mode$ Mse | MseTrigger$ runaway-geass-copy}):
 * fires whenever the host activates one of its own non-copied Geass abilities so {@code CopySpellAbility}
 * copies it with optional new targets.
 */
public final class RunawayGeassCopyTrigger implements MseTriggerPiece {
    @Override
    public String name() {
        return "runaway-geass-copy";
    }

    @Override
    public Set<TriggerType> modes() {
        return Set.of(TriggerType.AbilityCast);
    }

    @Override
    public boolean performTest(final Trigger trigger, final Map<AbilityKey, Object> runParams) {
        final Card host = trigger.getHostCard();
        if (host == null) {
            return false;
        }
        final Object rawSa = runParams.get(AbilityKey.SpellAbility);
        if (!(rawSa instanceof SpellAbility sa)) {
            return false;
        }
        if (sa.isCopied() || sa.isSpell()) {
            return false;
        }
        return sa.getHostCard() == host && CodeSystem.isGeassTrait(sa);
    }

    @Override
    public void setTriggeringObjects(final Trigger trigger, final SpellAbility sa,
                                     final Map<AbilityKey, Object> runParams) {
        final SpellAbility cause = (SpellAbility) runParams.get(AbilityKey.SpellAbility);
        if (cause != null) {
            sa.setTriggeringObject(AbilityKey.SpellAbility, cause);
            sa.setTriggeringObject(AbilityKey.Card, cause.getHostCard());
        }
    }
}
