package io.github.dirtyredz.evileyetweaks.integration.client;
public final class EquipmentOpenPolicy {
    private EquipmentOpenPolicy() {}
    public static boolean allowed(Object factory, boolean player, boolean channel){return factory!=null && player && channel;}
}
