package legacyconnector.v1_7_10.net.minecraft.command;

import legacyconnector.v1_7_10.net.minecraft.command.server.*;

public class ServerCommandManager extends CommandHandler {
    public ServerCommandManager() {
        super();
        mcc$views();
    }

    public ServerCommandManager(net.minecraft.server.MinecraftServer server) {
        super(server);
        mcc$views();
    }

    /** The game's own commands, which mods look up by name or list. */
    private void mcc$views() {
        for (ICommand command : new ICommand[] {
                new CommandTime(), new CommandGameMode(), new CommandDifficulty(), new CommandDefaultGameMode(), new CommandKill(),
                new CommandToggleDownfall(), new CommandWeather(), new CommandXP(), new CommandTeleport(), new CommandGive(), new CommandEffect(),
                new CommandEnchant(), new CommandEmote(), new CommandShowSeed(), new CommandHelp(), new CommandDebug(), new CommandMessage(),
                new CommandBroadcast(), new CommandSetSpawnpoint(), new CommandSetDefaultSpawnpoint(), new CommandGameRule(),
                new CommandClearInventory(), new CommandTestFor(), new CommandSpreadPlayers(), new CommandPlaySound(), new CommandScoreboard(),
                new CommandAchievement(), new CommandSummon(), new CommandSetBlock(), new CommandTestForBlock(), new CommandMessageRaw(),
                new CommandPublishLocalServer(), new CommandOp(), new CommandDeOp(), new CommandStop(), new CommandSaveAll(), new CommandSaveOff(),
                new CommandSaveOn(), new CommandBanIp(), new CommandPardonIp(), new CommandBanPlayer(), new CommandListBans(),
                new CommandPardonPlayer(), new CommandServerKick(), new CommandListPlayers(), new CommandWhitelist(), new CommandSetPlayerTimeout(),
                new CommandNetstat()}) mcc$addView(command);
    }
}
