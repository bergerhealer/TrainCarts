package com.bergerkiller.bukkit.tc.statements;

import com.bergerkiller.bukkit.tc.Util;
import com.bergerkiller.bukkit.tc.controller.MinecartGroup;
import com.bergerkiller.bukkit.tc.controller.MinecartMember;
import com.bergerkiller.bukkit.tc.events.SignActionEvent;

/**
 * Statement that checks how many players are currently tracked on cart/train surfaces.
 */
public class StatementOnPlatform extends Statement {

    @Override
    public boolean match(String text) {
        return text.startsWith("onplatform");
    }

    @Override
    public boolean handle(MinecartMember<?> member, String text, SignActionEvent event) {
        return Util.evaluate(member.getSurfaces().getPlayers().size(), text);
    }

    @Override
    public boolean handle(MinecartGroup group, String text, SignActionEvent event) {
        return Util.evaluate(group.getSurfaces().getPlayers().size(), text);
    }

    @Override
    public boolean matchArray(String text) {
        return false;
    }
}
