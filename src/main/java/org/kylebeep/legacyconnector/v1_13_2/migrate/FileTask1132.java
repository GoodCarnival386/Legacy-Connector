package org.kylebeep.legacyconnector.v1_13_2.migrate;

/** 1.13's {@code IThreadedFileIO}: a piece of work for {@link FileQueue1132}. */
@FunctionalInterface
public interface FileTask1132 {
    /** {@code writeNextIO()}: true while there is more to write. */
    boolean func_75814_c();
}
