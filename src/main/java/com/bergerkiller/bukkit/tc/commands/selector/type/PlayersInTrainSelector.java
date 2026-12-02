package com.bergerkiller.bukkit.tc.commands.selector.type;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.bergerkiller.bukkit.tc.attachments.api.AttachmentNameLookup;
import com.bergerkiller.bukkit.tc.commands.selector.player.PlayerTrainCondition;
import com.bergerkiller.bukkit.tc.commands.selector.player.SeatedPlayerTrainCondition;
import com.bergerkiller.bukkit.tc.controller.MinecartMember;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.bergerkiller.bukkit.tc.commands.selector.SelectorException;
import com.bergerkiller.bukkit.tc.commands.selector.SelectorHandler;
import com.bergerkiller.bukkit.tc.commands.selector.SelectorHandlerConditionOption;
import com.bergerkiller.bukkit.tc.commands.selector.SelectorCondition;
import com.bergerkiller.bukkit.tc.commands.selector.TCSelectorHandlerRegistry;
import com.bergerkiller.bukkit.tc.properties.TrainProperties;

/**
 * Selector that returns the player names in a given train
 */
public class PlayersInTrainSelector implements SelectorHandler {
    private final TCSelectorHandlerRegistry registry;
    private final Map<String, PlayerTrainCondition> conditions = new HashMap<>();

    public PlayersInTrainSelector(TCSelectorHandlerRegistry registry) {
        this.registry = registry;
        this.registerCondition(new SeatedPlayerTrainCondition());
    }

    /**
     * Registers an @ptrain-specific condition handler.
     *
     * @param condition Condition to register
     */
    public void registerCondition(PlayerTrainCondition condition) {
        this.conditions.put(condition.name().toLowerCase(Locale.ENGLISH), condition);
    }

    @Override
    public Collection<String> handle(CommandSender sender, String selector, List<SelectorCondition> conditions) throws SelectorException {
        final List<SelectorCondition> trainConditions = new ArrayList<>(conditions);
        final PlayerFilterList playerFilters = new PlayerFilterList();
        for (int i = trainConditions.size() - 1; i >= 0; i--) {
            SelectorCondition condition = trainConditions.get(i);
            PlayerTrainCondition conditionHandler = this.conditions.get(condition.getKey().toLowerCase(Locale.ENGLISH));
            if (conditionHandler == null) {
                continue;
            }
            playerFilters.add(conditionHandler.createFilter(condition));
            trainConditions.remove(i);
        }

        // If one or more seat selectors were specified, only return Player passengers
        // that are in these seats. Otherwise, just return all passengers of the cart(s) unfiltered.
        final List<SelectorCondition> seatConditions = new ArrayList<>(2);
        for (SelectorCondition condition : trainConditions) {
            if (!condition.getKey().equalsIgnoreCase("seat")) {
                continue;
            }

            // If a boolean condition but matching false (0), ignore it
            // There is no functional reason to support it as it always results in 0 matches
            // This keeps it functional as a train-level filter
            if (condition.isBoolean() && !condition.getBoolean()) {
                continue;
            }

            seatConditions.add(condition);
        }

        // Match the carts on the server
        Stream<MinecartMember<?>> matchedCarts = this.registry.matchTrains(sender, trainConditions).stream()
                .map(TrainProperties::getHolder)
                .filter(Objects::nonNull)
                .flatMap(Collection::stream);

        List<String> playerNames;
        if (seatConditions.isEmpty()) {
            // No seat conditions, return all matching players (seated / platform / both), filtered
            playerNames = matchedCarts.flatMap(member -> {
                Stream<Player> seated = member.getEntity().getPlayerPassengers().stream();
                Stream<Player> platform = member.getSurfaces().getPlayers().stream();
                return Stream.concat(seated, platform);
            })
                    .filter(playerFilters::all)
                    .distinct()
                    .map(Player::getName)
                    .collect(Collectors.toList());

            if (playerNames.isEmpty()) {
                throw new SelectorException("No players are inside or on any of the matched trains");
            }
        } else {
            // For all seat conditions, retrieve all the entity lists
            // This is an OR of all the conditions, because realistically we cannot support
            // multiple seat conditions in @ptrain for matching players. Players are unlikely
            // to occupy multiple seats at once...
            // This makes it at least work.
            playerNames = matchedCarts.flatMap(member -> {
                final AttachmentNameLookup nameLookup = member.getAttachments().getNameLookup();
                return seatConditions.stream().flatMap(condition ->
                        nameLookup.matchSeatSelector(sender, condition)
                                .filter(e -> e instanceof Player));
            })
                    .map(player -> (Player) player)
                    .filter(playerFilters::all)
                    .distinct()
                    .map(Player::getName)
                    .collect(Collectors.toList());

            if (playerNames.isEmpty()) {
                throw new SelectorException("No players are inside or on any of the matched trains");
            }
        }

        return playerNames;
    }

    @Override
    public List<SelectorHandlerConditionOption> options(CommandSender sender, String selector, List<SelectorCondition> conditions) {
        List<SelectorHandlerConditionOption> options = new ArrayList<>(this.registry.matchOptions(sender, conditions));
        for (PlayerTrainCondition condition : this.conditions.values()) {
            if (options.stream().noneMatch(o -> o.name().equals(condition.name()))) {
                options.add(SelectorHandlerConditionOption.optionString(condition.name()));
            }
        }
        return options;
    }

    private static final class PlayerFilterList {
        private final List<Predicate<Player>> filters = new ArrayList<>();

        public void add(Predicate<Player> filter) {
            this.filters.add(filter);
        }

        public boolean all(Player player) {
            for (Predicate<Player> filter : this.filters) {
                if (!filter.test(player)) {
                    return false;
                }
            }
            return true;
        }
    }

}
