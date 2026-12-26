package com.ironmantomax;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(IronmanToMaxPlugin.GROUP)
public interface IronmanToMaxConfig extends Config {
    @ConfigItem(keyName="tips", name="Packing tips in chat", position=0,
        description="Show a local message when the step changes or you check your bank.")
    default boolean tips() { return true; }

    @ConfigItem(keyName="remind", name="Remind me at the bank", position=1,
        description="When you close the bank, remind you to withdraw or unnote any items you still need.")
    default boolean remind() { return true; }
    @ConfigItem(keyName="follow",name="Advance automatically",position=2,
        description="Move to the next unfinished step once all goals are verified.")
    default boolean follow() { return true; }

    @ConfigItem(keyName="automaticMap",name="Pin missing items",position=3,
        description="After a bank check, pin a source for the first missing item. You can pick a different source at any time.")
    default boolean automaticMap() { return true; }

    @ConfigItem(keyName="scene",name="Show nearby targets",position=4,
        description="Mark the tile and minimap when you get close to the target.")
    default boolean scene() { return true; }

    @ConfigItem(keyName="bankMarks",name="Highlight bank items",position=5,
        description="Outline visible bank items in blue when you need to withdraw them for the current step.")
    default boolean bankMarks() { return true; }
}
