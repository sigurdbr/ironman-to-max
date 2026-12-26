package no.maxstien;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(MaxstienPlugin.GROUP)
public interface MaxstienConfig extends Config {
    @ConfigItem(keyName="tips", name="Pakketips i chatten", position=0,
        description="Lokale meldinger ved stegbytte og når du sjekker banken.")
    default boolean tips() { return true; }

    @ConfigItem(keyName="remind", name="Påminnelse når banken lukkes", position=1,
        description="Si fra om varer i banken eller banknoter som fortsatt trengs.")
    default boolean remind() { return true; }
    @ConfigItem(keyName="follow",name="Gå videre automatisk",position=2,
        description="Gå til neste åpne steg når alle målene er bekreftet.")
    default boolean follow() { return true; }

    @ConfigItem(keyName="automaticMap",name="Vis manglende varer på kartet",position=3,
        description="Velg første manglende krav etter banksjekken. Du kan også velge en kilde selv.")
    default boolean automaticMap() { return true; }

    @ConfigItem(keyName="scene",name="Vis mål i spillbildet",position=4,
        description="Vis markør på ruten og minikartet i nærheten av målet.")
    default boolean scene() { return true; }

    @ConfigItem(keyName="bankMarks",name="Marker varer i banken",position=5,
        description="Blå ramme rundt synlige varer du kan ta ut til aktivt steg.")
    default boolean bankMarks() { return true; }
}
