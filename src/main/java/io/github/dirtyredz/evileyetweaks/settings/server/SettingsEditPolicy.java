package io.github.dirtyredz.evileyetweaks.settings.server;
public final class SettingsEditPolicy {
    private SettingsEditPolicy() {}
    public static boolean mayEdit(boolean integrated,boolean owner,int permissionLevel) {
        return integrated&&owner || permissionLevel>=2;
    }
}

