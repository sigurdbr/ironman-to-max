# Data and credits

The English route text, plugin logic and compass icon are original to Ironman to Max. Game names and mechanics refer to Old School RuneScape, a game by Jagex. This is an independent community project.

## References

- [RuneLite](https://github.com/runelite/runelite) provides the API, quest states, generated game values and coordinate system. Its world map and time tracking plugins were used to check locations, region IDs, birdhouse state and plant data. See the [RuneLite API notice](../licenses/RuneLite-API.txt).
- [RuneLite example plugin](https://github.com/runelite/example-plugin) supplies the project conventions and Gradle wrapper. The [Gradle license](../licenses/Gradle-LICENSE.txt) and [notice](../licenses/Gradle-NOTICE.txt) accompany the wrapper.
- [OSRS Wiki](https://oldschool.runescape.wiki/) is the reference for the game mechanics, quest requirements, item sources and the articles linked from individual route entries. See [X Marks the Spot](https://oldschool.runescape.wiki/w/X_Marks_the_Spot), [Spade](https://oldschool.runescape.wiki/w/Spade), [Animated spade](https://oldschool.runescape.wiki/w/Animated_spade) and [Max cape](https://oldschool.runescape.wiki/w/Max_cape).
- Location references include [OSRSDB's Lumbridge Swamp entry](https://osrsdb.com/map/spade-lumbridge-swamp), [NPC location data](https://github.com/mejrs/data_osrs) and [Quest Helper](https://github.com/Zoinkwiz/quest-helper) for quest stage and game coordinate checks. These projects are not runtime dependencies.

## Editing the guide

Data files are UTF-8 TSVs without column headers in [the resource directory](../src/main/resources/com/ironmantomax). Keep trailing empty fields. An item key can represent multiple acceptable item IDs.

| File | Columns |
| --- | --- |
| route.tsv | Step ID, original guide page, chapter, title, wiki page, action, tip title, tip |
| packs.tsv | Step ID, optional Quest enum name, label, required items, optional items |
| items.tsv | Item key, display name, comma-separated IDs, short hint, wiki page |
| sources.tsv | Item key, source type, instruction, wiki page, place key |
| places.tsv | Place key, marker type, X, Y, plane, location name, optional NPC name |
| book.tsv | Guide page, group, title, wiki page, training note, tip heading, tip |

The four digging locations are keyed in Target. Other route goals live in Checks. Old route IDs must retain their meaning because profiles store completion by step number. Update the checks and tests together when changing an objective. Use a new profile schema or provide a migration if renumbering becomes necessary.

Map coordinates mark a particular source or a convenient starting point, including entrances and ingredient suppliers. NPCs can wander and underground areas can require a different map. Please report changes with the step number, item ID, source label and expected location. Leave account details and bank screenshots out of public reports.
