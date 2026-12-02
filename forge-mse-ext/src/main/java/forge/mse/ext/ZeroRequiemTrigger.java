/*
 * MSE Engine, based on Forge (https://github.com/Card-Forge/forge).
 * Copyright (C) 2026 the MSE Studio engine's authors; Forge (C) the Forge Team.
 * Licensed under the GNU General Public License v3.0 or later; see LICENSE.
 */
package forge.mse.ext;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

import forge.game.ability.AbilityKey;
import forge.game.card.Card;
import forge.game.card.CounterEnumType;
import forge.game.mse.MseTriggerPiece;
import forge.game.player.Player;
import forge.game.spellability.SpellAbility;
import forge.game.trigger.Trigger;
import forge.game.trigger.TriggerType;
import forge.game.zone.ZoneType;

/**
 * Zero Requiem Victory ({@code T:Mode$ Mse | MseTrigger$ zero-requiem}): fires when a Lelouch permanent
 * you control dies while Fully Awakened ({@code GEASSLEVEL >= 3}) or holding a Code ({@code CODE >= 1}),
 * and you control permanents representing all three factions ({@code Britannia}, {@code Black Knights},
 * and {@code Neutral}).
 */
public final class ZeroRequiemTrigger implements MseTriggerPiece {
    public static final String FACTION_BRITANNIA = "MseFaction:Britannia";
    public static final String FACTION_BLACK_KNIGHTS = "MseFaction:Black Knights";
    public static final String FACTION_NEUTRAL = "MseFaction:Neutral";

    @Override
    public String name() {
        return "zero-requiem";
    }

    @Override
    public Set<TriggerType> modes() {
        return Set.of(TriggerType.ChangesZone);
    }

    @Override
    public boolean performTest(final Trigger trigger, final Map<AbilityKey, Object> runParams) {
        if (!"Battlefield".equals(runParams.get(AbilityKey.Origin))
                || !"Graveyard".equals(runParams.get(AbilityKey.Destination))) {
            return false;
        }
        final Card host = trigger.getHostCard();
        if (host == null) {
            return false;
        }
        final Player you = host.getController();
        if (you == null) {
            return false;
        }
        Card died = (Card) runParams.get(AbilityKey.CardLKI);
        if (died == null) {
            died = (Card) runParams.get(AbilityKey.Card);
        }
        if (died == null || died.getController() != you) {
            return false;
        }
        final String cardName = died.getName();
        if (cardName == null || !cardName.toLowerCase(Locale.ROOT).contains("lelouch")) {
            return false;
        }
        final boolean qualified = died.getCounters(CounterEnumType.CODE) > 0
                || died.getCounters(CounterEnumType.GEASSLEVEL) >= CodeSystem.MAX_GEASS_LEVEL;
        if (!qualified) {
            return false;
        }
        boolean hasBritannia = false;
        boolean hasBlackKnights = false;
        boolean hasNeutral = false;
        for (final Card c : you.getCardsIn(ZoneType.Battlefield)) {
            if (c.hasKeyword(FACTION_BRITANNIA)) {
                hasBritannia = true;
            }
            if (c.hasKeyword(FACTION_BLACK_KNIGHTS)) {
                hasBlackKnights = true;
            }
            if (c.hasKeyword(FACTION_NEUTRAL)) {
                hasNeutral = true;
            }
        }
        return hasBritannia && hasBlackKnights && hasNeutral;
    }

    @Override
    public void setTriggeringObjects(final Trigger trigger, final SpellAbility sa,
                                     final Map<AbilityKey, Object> runParams) {
        sa.setTriggeringObjectsFrom(runParams, AbilityKey.Card);
    }
}
