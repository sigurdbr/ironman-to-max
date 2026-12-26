package com.ironmantomax;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public final class StartIronmanToMax {
    public static void main(String[] args) throws Exception {
        ExternalPluginManager.loadBuiltin(IronmanToMaxPlugin.class);
        RuneLite.main(args);
    }
}
