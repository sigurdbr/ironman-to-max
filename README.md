# Ironman to Max

Plan your next trip from Tutorial Island to the max cape. This RuneLite sidebar follows **102 milestones** for a regular members’ Ironman, checks your supplies and shows where to find missing items. The Skills tab covers all 24 skills, including Sailing.

![Route, item search and time to 99 with simulated bank, item and Fishing data.](docs/ironman-to-max.png)

## Getting started

Launch RuneLite through the Jagex Launcher as usual. In the plugin configuration panel, open **Plugin Hub**, search for **Ironman to Max** and click **Install**. RuneLite distributes the [version approved by the Plugin Hub](https://github.com/runelite/plugin-hub/blob/master/plugins/ironman-to-max). The previews here use simulated data from version 2.2.0. Updates appear in RuneLite after Plugin Hub review and publication.


1. Click the compass in the sidebar. Give the plugin a few seconds to read quest states.
2. Open and unlock your regular bank. Visible items you need for the current step get a blue outline. Withdraw what you need and close the bank.
3. Expand **Step guide**, **Packing list** or **Up next** when you want more detail. Click the step number to browse the route.
4. In **Items**, try **952**, **Spade**, **Sarah** or **Animated spade**. An exact item match or a selected result pins a source automatically if you still need the item. The arrow on the minimap becomes a dot when the target is in range. Choose a different source to move the marker.
5. Use **Center map** with the world map open. The × beside this button removes the pin. Select **Resume map pins** on the route to resume. Search can still start a new pin. Turning off automatic pins in the configuration leaves manual source selection available.
6. Choose a skill in **Skills** to see remaining XP and estimated training time. The session rate uses up to ten minutes of recent XP gains, with at least four gain samples over two minutes. A break of over two minutes resets the sample. The editable planning rate starts at 50,000 XP/h. A custom rate overrides session estimates until you switch back or change sessions. Estimates exclude time spent gathering supplies.

![World map and minimap markers on illustrative terrain.](docs/map-prototype.png)

## Finding a spade

Select step 5, **X Marks the Spot**, on a character who has yet to finish the quest.

| What RuneLite has seen | What the sidebar shows |
| --- | --- |
| No bank opened this session | **Open bank to check**. You can still browse sources. |
| One spade in your bank | **Withdraw a spade** and **1 in bank**. Look for the blue outline when the spade is visible. |
| No spade after checking the bank | **Missing** in the packing list. The map points to the free spawn in the Lumbridge Swamp shed. You can choose Sarah’s shop or the Animated spade monster instead. |
| A spade in your inventory | **On hand · 1** in the packing list. The marker can follow Veos and the four dig spots as the quest advances. |
| Quest complete | The plugin verifies step 5 and hides the completed quest’s list. |

Shop and monster pins mark known locations. Up close, the marker can follow a visible NPC with the right name or highlight a matching ground item near the spawn. Store stock, item availability and individual monster drops vary.

**Entrance**, **Start** and **Area** mark a starting point. Some sources lead to materials or a place to make the item. Dungeons and other floors may require a different map area. Distances are measured in tiles, without routing around obstacles. Scene markers are disabled in instances. Automatic pins exclude Wilderness destinations.

## How progress works

Each step has [its own checks](src/main/java/com/ironmantomax/Checks.java). The plugin also checks later milestones, so you can start with an existing account. Checks use quest states, unboosted levels, quest points, Kudos, diaries, observed items and selected activities. For example, the guide can recognise fairy ring access before you finish Fairytale II.

- A verified milestone stays complete even after you use a required item. The packing list tracks current supplies separately.
- Levels count regardless of how you trained. Most quests are checked as a whole. The four dig spots in X Marks the Spot have extra stage tracking.
- For step 38, the client needs to see a planted herb patch at Falador, Catherby, Ardougne or Hosidius. Step 39 needs both seaweed patches planted and four birdhouses recorded. Earlier runs the client never saw may be missing.
- Choose **Mark complete** for a different route or an old achievement the plugin cannot observe. Manual marks are counted separately. Select **Undo manual mark** to reverse one. Automatic advancement can be disabled in settings.
- Step 101 requires level 99 in all 24 skills. Step 102 also requires the client to see a max cape or a supported variant.

## Coverage and privacy

The bundled catalogue has 291 items or groups, 321 sources and 184 map locations including dig spots. The 145 packing lists include optional items and supplies you collect along the way. Consumed items may appear missing until their quest is complete. Tool Leprechaun storage, the seed vault and group storage are outside the regular bank.

Bank contents stay in memory. The sidebar shows the last observed count and time after you close the bank. Open the bank again after logging out, hopping worlds or changing characters. Noted items appear separately and empty placeholders never count. RuneLite saves step numbers and marks per character. The plugin can read earlier Maxstien progress for the same profile.

The plugin never asks for your login or PIN. You perform all game actions yourself. Wiki buttons open your browser on request. A Wiki search sends the term you chose to search for.

## Development

This is a standard Plugin Hub project. The plugin reads public API state on the client thread and sends snapshots to Swing. It draws bank outlines, a world map pin and nearby markers. There is no custom server, automatic input, path execution or credential access.

Use JDK 21 with the included Gradle wrapper. Compilation targets Java 11. To build, test and render the panels offline from simulated game data without launching a client, use either command after downloading the dependencies.

```sh
./gradlew clean test jar preview
./gradlew -PruneLiteVersion=1.13.10 clean test jar preview
```

On Windows, use `gradlew.bat`. Test reports appear in `build/reports/tests/test` and sample panels in `build/demo`. The optional Gradle `run` task is for development. The plugin itself never launches a client.

[Data and credits](docs/SOURCES.md) · [Testing checklist](docs/TESTING.md) · [BSD 2-Clause license](LICENSE)
