package com.bergerkiller.bukkit.tc.commands.selector.player;

import com.bergerkiller.bukkit.tc.commands.selector.SelectorCondition;
import com.bergerkiller.bukkit.tc.commands.selector.SelectorException;
import org.bukkit.entity.Player;

import java.util.function.Predicate;

/**
 * Condition implementation that can be registered specifically for @ptrain.
 */
public interface PlayerTrainCondition {
    /**
     * Name/key of this condition.
     *
     * @return condition name
     */
    String name();

    Predicate<Player> createFilter(SelectorCondition condition) throws SelectorException;
}
