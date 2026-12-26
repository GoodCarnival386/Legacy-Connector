package legacyconnector.v1_12_2.net.minecraft.util.text;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.command.CommandException;
import legacyconnector.v1_12_2.net.minecraft.command.EntityNotFoundException;
import legacyconnector.v1_12_2.net.minecraft.command.EntitySelector;
import legacyconnector.v1_12_2.net.minecraft.command.ICommandSender;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;

/** Text helpers of commands. */
public class TextComponentUtils {
    private TextComponentUtils() {
    }

    /**
     * The component with its scores and target selectors resolved for the sender, and {@code *} as a score's name for {@code entityIn}; its arguments and
     * the texts added to it as well.
     */
    public static ITextComponent processComponent(ICommandSender commandSender, ITextComponent component, Entity entityIn) throws CommandException {
        ITextComponent out;
        if (component instanceof TextComponentScore score) {
            String name = score.getName();
            if (EntitySelector.isSelector(name)) {
                List<Entity> found = EntitySelector.matchEntities(commandSender, name, Entity.class);
                if (found.size() != 1) throw new EntityNotFoundException("commands.generic.selector.notFound", name);
                Entity one = found.get(0);
                name = one instanceof EntityPlayer ? one.getName() : one.getCachedUniqueIdString();
            }
            var resolved = new TextComponentScore(entityIn != null && name.equals("*") ? entityIn.getName() : name, score.getObjective());
            resolved.setValue(score.getUnformattedComponentText());
            resolved.resolve(commandSender);
            out = resolved;
        } else if (component instanceof TextComponentSelector selector) {
            out = EntitySelector.matchEntitiesToTextComponent(commandSender, selector.getSelector());
            if (out == null) out = new TextComponentString("");
        } else if (component instanceof TextComponentString text) {
            out = new TextComponentString(text.getText());
        } else if (component instanceof TextComponentKeybind key) {
            out = new TextComponentKeybind(key.getKeybind());
        } else if (component instanceof TextComponentTranslation translation) {
            Object[] args = translation.getFormatArgs().clone();
            for (int i = 0; i < args.length; ++i) if (args[i] instanceof ITextComponent part) args[i] = processComponent(commandSender, part, entityIn);
            var copy = new TextComponentTranslation(translation.getKey(), args);
            copy.mcc$fallback = translation.mcc$fallback;
            out = copy;
        } else {
            return component;
        }
        if (component.getStyle() != null) out.setStyle(component.getStyle().createShallowCopy());
        for (ITextComponent sibling : component.getSiblings()) out.appendSibling(processComponent(commandSender, sibling, entityIn));
        return out;
    }
}
