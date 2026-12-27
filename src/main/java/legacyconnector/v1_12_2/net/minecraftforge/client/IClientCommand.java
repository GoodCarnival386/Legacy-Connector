package legacyconnector.v1_12_2.net.minecraftforge.client;

import legacyconnector.v1_12_2.net.minecraft.command.ICommand;
import legacyconnector.v1_12_2.net.minecraft.command.ICommandSender;

/** A client command that may also be typed without the slash. */
public interface IClientCommand extends ICommand {
    /** Whether this message, which has no slash in front, runs the command instead of being said. */
    boolean allowUsageWithoutPrefix(ICommandSender sender, String message);
}
