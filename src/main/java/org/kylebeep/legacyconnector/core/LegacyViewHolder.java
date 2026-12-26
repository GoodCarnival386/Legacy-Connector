package org.kylebeep.legacyconnector.core;

/**
 * A modern item stack that carries its legacy views and the capability providers made for it ({@code ItemStackLegacyViewMixin}). View and stack know
 * each other, so a map from one to the other kept both for the rest of the session, however weak its keys were. In a field they live as long as
 * anybody holds one of them, and are collected together.
 */
public interface LegacyViewHolder {
    Object legacyconnector$legacyView();

    void legacyconnector$legacyView(Object view);

    /** The view of the 1.7.10 and older shim: the same stack is one object to those mods too, for as long as the stack lives. */
    Object legacyconnector$view1710();

    void legacyconnector$view1710(Object view);

    Object[] legacyconnector$legacyCaps();

    void legacyconnector$legacyCaps(Object[] caps);
}
