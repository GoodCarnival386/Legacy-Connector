package org.kylepitcock.legacyconnector.v1_16_5.migrate;

/**
 * 1.16's {@code GlStateManager.TexGen} (1.17 removed fixed-function texture coordinate generation with its shaders): the coordinate a
 * {@code _texGenMode}/{@code _texGenParam} call names. The calls themselves do nothing ({@link GlFixed1165}).
 */
public enum TexGen1165 {
    S,
    T,
    R,
    Q
}
