package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /gamerule}: run as the modern command; {@link #notifyGameRuleChange} tells clients about rules they display. */
public class CommandGameRule extends ServerCommandDelegate {
    public CommandGameRule() {
        super("gamerule", 2);
    }

    /** After a rule changed: {@code reducedDebugInfo} is sent to every player (their debug screen shows less or more). */
    public static void notifyGameRuleChange(legacyconnector.v1_12_2.net.minecraft.world.GameRules rules, String rule, legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server) {
        if (!"reducedDebugInfo".equals(rule) || rules == null) return;
        var m = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (m == null) return;
        byte status = (byte) (rules.getBoolean(rule) ? 22 : 23);
        for (var player : m.getPlayerList().getPlayers()) {
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundEntityEventPacket(player, status));
        }
    }

    @Override
    public java.util.List<String> getTabCompletions(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, ICommandSender sender, String[] args,
            legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos targetPos) {
        var m = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (args.length == 1) return m == null ? java.util.Collections.emptyList()
                : getListOfStringsMatchingLastWord(args, legacyconnector.v1_12_2.net.minecraft.world.GameRules.mcc$of(m.getGameRules(), m).getRules());
        if (args.length == 2) return getListOfStringsMatchingLastWord(args, "true", "false");
        return super.getTabCompletions(server, sender, args, targetPos);
    }
}
