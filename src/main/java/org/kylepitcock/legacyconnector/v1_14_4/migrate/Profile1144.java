package org.kylepitcock.legacyconnector.v1_14_4.migrate;

/** 1.14's {@code GlStateManager.Profile} (1.15 removed it; forward/1.14.4/mc-classes.tsv maps the class here, {@link Gl1144#setProfile}). */
public enum Profile1144 {
    DEFAULT, PLAYER_SKIN, PLAYER_SKIN_FIRST_PERSON, TRANSPARENT_MODEL
}
