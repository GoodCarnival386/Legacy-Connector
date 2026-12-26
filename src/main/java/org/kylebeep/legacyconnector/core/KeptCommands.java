package org.kylebeep.legacyconnector.core;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import java.util.HashSet;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * Commands of mods for 1.15.2 and older survive a data reload. Those versions had no command event: a mod added its commands to the server's
 * dispatcher when the server started, and the server kept that dispatcher for its whole life. 1.16 and later build a new one on every
 * {@code /reload}, so what was added after the start would be gone. The command names present before any mod added one are remembered; when the
 * next dispatcher is built, everything else of the current one moves to it.
 */
public final class KeptCommands<S> {
    private Set<String> before;

    /** The server is starting and no old mod has added its commands yet. */
    public void starting(CommandDispatcher<S> current) {
        before = new HashSet<>();
        for (CommandNode<S> node : current.getRoot().getChildren()) before.add(node.getName());
    }

    /**
     * A new dispatcher was filled: what was added to {@code current} since the start is added to it, except names it has itself.
     * Returns how many commands moved.
     */
    public int rebuilt(@Nullable CommandDispatcher<S> current, CommandDispatcher<S> next) {
        if (before == null || current == null || current == next) return 0;
        int moved = 0;
        for (CommandNode<S> node : current.getRoot().getChildren()) {
            if (before.contains(node.getName()) || next.getRoot().getChild(node.getName()) != null) continue;
            next.getRoot().addChild(node);
            moved++;
        }
        return moved;
    }

    public void stopped() {
        before = null;
    }
}
