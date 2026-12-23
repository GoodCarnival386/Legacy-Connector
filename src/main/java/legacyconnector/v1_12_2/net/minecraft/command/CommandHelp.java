package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /help}: the modern command lists the commands (mods mostly subclass it to change the page they show). */
public class CommandHelp extends ServerCommandDelegate {
    public CommandHelp() {
        super("help", 0);
    }

    @Override
    public java.util.List<String> getAliases() {
        return java.util.List.of("?");
    }

    /** The commands the sender may use, sorted by name (what {@code /help} lists page by page). */
    protected java.util.List<ICommand> getSortedPossibleCommands(ICommandSender sender, legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server) {
        java.util.List<ICommand> list = new java.util.ArrayList<>(server.getCommandManager().getPossibleCommands(sender));
        list.sort(java.util.Comparator.comparing(ICommand::getName));
        return list;
    }

    protected java.util.Map<String, ICommand> getCommandMap(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server) {
        return server.getCommandManager().getCommands();
    }
}
