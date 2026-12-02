package com.bergerkiller.bukkit.tc.statements;

import com.bergerkiller.bukkit.tc.Util;
import com.bergerkiller.bukkit.tc.controller.MinecartGroup;
import com.bergerkiller.bukkit.tc.controller.MinecartMember;
import com.bergerkiller.bukkit.tc.events.SignActionEvent;

public class StatementSeatedPassenger extends Statement {

    @Override
    public boolean match(String text) {
        return text.startsWith("seated");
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
        return false;
    }

    private static boolean isPlayerMode(String text) {
        return text.startsWith("seatedplayer") || text.startsWith("seatedplayers");
    }

    private static int getCount(MinecartMember<?> member, boolean playerMode) {
        return playerMode ? member.getEntity().getPlayerPassengers().size() : member.getEntity().getPassengers().size();
    }
}
