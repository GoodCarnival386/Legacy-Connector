package org.kylebeep.legacyconnector.compat.jade;

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * The client half of the Waila -> Jade bridge. Jade loads and makes every plugin class on a dedicated server as well, and a class whose code names
 * client classes cannot be loaded there (an error in the log at every start, #724), so this one names none: they are in {@link LegacyConnectorJadeClient}.
 */
@WailaPlugin
public final class LegacyConnectorJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        LegacyConnectorJadeClient.registerClient(registration);
    }
}
