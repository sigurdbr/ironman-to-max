package no.maxstien;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public final class StartMaxstien {
    public static void main(String[] args) throws Exception {
        ExternalPluginManager.loadBuiltin(MaxstienPlugin.class);
        RuneLite.main(args);
    }
}
