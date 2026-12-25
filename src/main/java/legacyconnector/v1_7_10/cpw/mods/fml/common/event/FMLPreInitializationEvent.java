package legacyconnector.v1_7_10.cpw.mods.fml.common.event;

import java.io.File;
import java.util.Properties;
import legacyconnector.v1_7_10.cpw.mods.fml.common.Loader;
import legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer;
import legacyconnector.v1_7_10.cpw.mods.fml.common.ModMetadata;
import org.apache.logging.log4j.Logger;
import org.kylebeep.legacyconnector.core.LegacyModRecord;
import org.kylebeep.legacyconnector.v1_7_10.LegacyModContainer1710;

public class FMLPreInitializationEvent extends FMLStateEvent {
    private final LegacyModRecord mcc$mod;
    /** The coremod's container that hears the event, which is no mod of the layer's list; null for the event of a mod. */
    private final ModContainer mcc$container;

    public FMLPreInitializationEvent(LegacyModRecord mod) {
        this.mcc$mod = mod;
        this.mcc$container = null;
    }

    /** FML told a coremod's container which mod it is too: its config file, metadata, log and jar. */
    public FMLPreInitializationEvent(ModContainer container) {
        this.mcc$mod = null;
        this.mcc$container = container;
    }

    private String mcc$id() {
        if (mcc$mod != null) return mcc$mod.legacyId;
        String id = mcc$container == null ? null : mcc$container.getModId();
        return id == null || id.isEmpty() ? "FML" : id;
    }

    @Override
    public legacyconnector.v1_7_10.cpw.mods.fml.common.LoaderState.ModState getModState() {
        return legacyconnector.v1_7_10.cpw.mods.fml.common.LoaderState.ModState.PREINITIALIZED;
    }

    public legacyconnector.v1_7_10.cpw.mods.fml.common.discovery.ASMDataTable getAsmData() {
        return legacyconnector.v1_7_10.cpw.mods.fml.common.discovery.ASMDataTable.mcc$get();
    }

    public File getModConfigurationDirectory() {
        return mcc$mod == null ? Loader.instance().getConfigDir() : mcc$mod.configDir(Loader.instance().getConfigDir());
    }

    /** Legacy convention: config/&lt;modid&gt;.cfg (the legacy id, case preserved). */
    public File getSuggestedConfigurationFile() {
        return new File(getModConfigurationDirectory(), mcc$id() + ".cfg");
    }

    public ModMetadata getModMetadata() {
        if (mcc$mod != null) return ((LegacyModContainer1710) mcc$mod.platformData).getMetadata();
        ModMetadata own = mcc$container == null ? null : mcc$container.getMetadata();
        return own == null ? new ModMetadata() : own;
    }

    public Logger getModLog() {
        return mcc$mod == null ? org.apache.logging.log4j.LogManager.getLogger(mcc$id()) : mcc$mod.logger;
    }

    public File getSourceFile() {
        if (mcc$mod == null) return mcc$container == null ? null : mcc$container.getSource();
        // 1.4.7 to 1.6.4 mods find themselves again by file name when they scan the mods folder for add-on jars (Forestry loads its plugins from
        // this file and from every other jar in <game>/mods: with the translated copy's name it met its own jar twice and registered every item twice).
        if (!"1.7.10".equals(mcc$mod.version)) return mcc$mod.originalFile().toFile();
        return mcc$mod.sourceFile().toFile();
    }

    public Properties getVersionProperties() {
        return new Properties();
    }
}
