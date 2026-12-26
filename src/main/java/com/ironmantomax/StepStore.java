package com.ironmantomax;

import javax.inject.Inject;
import net.runelite.client.config.ConfigManager;

// The only persisted player data is the route index and manual and observed milestones.
class StepStore {
    @Inject private ConfigManager config;
    String profile() { return config.getRSProfileKey(); }
    String load(String group, String key) { return config.getRSProfileConfiguration(group,key); }
    String read() {
        String value=load(IronmanToMaxPlugin.GROUP,"routeV2");
        if (value != null) return value;
        // Retain the step numbers and marks from the original pre-release.
        value=load("maxstien","routeV2");
        return value==null?load("maxstien","routeV1"):value;
    }
    void save(String steps) { config.setRSProfileConfiguration(IronmanToMaxPlugin.GROUP,"routeV2",steps); }
}
