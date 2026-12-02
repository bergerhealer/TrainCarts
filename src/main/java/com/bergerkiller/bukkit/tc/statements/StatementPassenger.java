package com.bergerkiller.bukkit.tc.statements;

import java.util.List;

import org.bukkit.entity.Player;

import com.bergerkiller.bukkit.tc.Util;
import com.bergerkiller.bukkit.tc.controller.MinecartGroup;
import com.bergerkiller.bukkit.tc.controller.MinecartMember;
import com.bergerkiller.bukkit.tc.events.SignActionEvent;

public class StatementPassenger extends Statement {

    @Override
    public boolean match(String text) {
        return text.startsWith("passenger") || text.startsWith("playerpassenger");
    }

    @Override
    public boolean handle(MinecartMember<?> member, String text, SignActionEvent event) {
        return Util.evaluate(getCount(member, isPlayerMode(text)), text);
    }

    @Override
    public boolean handle(MinecartGroup group, String text, SignActionEvent event) {
        int count = 0;
        boolean playerMode = isPlayerMode(text);
        for (MinecartMember<?> member : group) {
            count += getCount(member, playerMode);
        }
        return Util.evaluate(count, text);
    }

    @Override
    public boolean matchArray(String text) {
        return text.equals("p");
    }

    @Override
    public boolean handleArray(MinecartMember<?> member, String[] names, SignActionEvent event) {
        List<Player> playerPassengers = member.getEntity().getPlayerPassengers();
        if (!playerPassengers.isEmpty()) {
            for (Player player : playerPassengers) {
                String pname = player.getName();
                for (String name : names) {
                    if (Util.matchText(pname, name)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public int priority() {
        // Make sure it is matched after other statements, because otherwise
        // it starts matching all statements that start with 'passenger'.
        return -1;
    }

    private static boolean isPlayerMode(String text) {
        return text.startsWith("playerpassenger");
    }

    private static int getCount(MinecartMember<?> member, boolean playerMode) {
        int count = playerMode ? member.getEntity().getPlayerPassengers().size() : member.getEntity().getPassengers().size();
        if (playerMode) {
            count += member.getSurfaces().getPlayers().size();
        } else {
            count += member.getSurfaces().getEntities().size();
        }
        return count;
    }
}
