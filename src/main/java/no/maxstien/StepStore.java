package no.maxstien;

import javax.inject.Inject;
import net.runelite.client.config.ConfigManager;

// The only persisted player data is the route index and manual and observed milestones.
class StepStore {
    @Inject private ConfigManager config;
    String profile() { return config.getRSProfileKey(); }
    String read() {
        String value=config.getRSProfileConfiguration(MaxstienPlugin.GROUP,"routeV2");
        return value==null?config.getRSProfileConfiguration(MaxstienPlugin.GROUP,"routeV1"):value;
    }
    void save(String steps) { config.setRSProfileConfiguration(MaxstienPlugin.GROUP,"routeV2",steps); }
}
