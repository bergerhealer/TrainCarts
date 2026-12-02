package com.bergerkiller.bukkit.tc.commands.selector.player;

import com.bergerkiller.bukkit.tc.commands.selector.SelectorCondition;
import com.bergerkiller.bukkit.tc.commands.selector.SelectorException;
import org.bukkit.entity.Player;

import java.util.function.Predicate;

/**
 * @ptrain condition implementation for filtering seated vs platform players.
 */
public final class SeatedPlayerTrainCondition implements PlayerTrainCondition {
    @Override
    public String name() {
        return "seated";
    }

    @Override
    public Predicate<Player> createFilter(SelectorCondition condition) throws SelectorException {
        if (!condition.isBoolean()) {
            throw new SelectorException("Condition 'seated' must be a boolean (true/false)");
        }

        final boolean seated = condition.getBoolean();
        return player -> (player.getVehicle() != null) == seated;
    }

}
