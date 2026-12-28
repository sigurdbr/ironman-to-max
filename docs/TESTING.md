# Verification

## Automated checks

The Gradle test suite and offline preview use simulated player state with the RuneLite API. No Jagex login is necessary.

```sh
./gradlew -PruneLiteVersion=1.13.10 clean test jar preview
```

The suite checks English names, messages and numeric formatting, profile compatibility, the catalog and route, all milestone definitions, incomplete and completed quests, manual progress migration, unknown and visible banks, placeholders, notes, alternate item IDs, profile changes, map marker replacement and removal, the four X Marks the Spot digging stages, plant and birdhouse conditions, and the final cape requirement. The prototype also checks exact search and selection, safe automatic sources, camera-relative bearings, XP timing and the compact sidebar layout. Simulated panels are written under `build/demo`.

## In-client acceptance checklist

The following checks require a working game session. They are separate from the automated tests.

- [ ] Enable Ironman to Max and open the compass panel. Verify the current skill levels and finished quests against the character.
- [ ] Select step 5 on a character with the quest unfinished. Before opening the bank, confirm that an unobserved bank is labelled unknown.
- [ ] Open the bank with a spade in it. Look for a blue outline and an instruction to take one. Withdraw it normally. Confirm that the bank outline clears.
- [ ] With the spade absent, try the free location, Sarah and the mine entrance. Check the world map marker, then the scene marker near the selected location. Verify that clicking the marker does not move the character.
- [ ] Obtain a spade and follow the quest. Confirm that the active target follows the clue, then verify that completion advances the guide.
- [ ] Test a noted and a partially stocked item. Test a completed quest with a consumed item. Check that the latter does not trigger packing reminders.
- [ ] Change worlds and characters. Confirm that the bank returns to unknown and each character retains its own progress.
- [ ] With the bank checked and a spade missing, type a partial item name and then the full name. Check the pin, rotate the camera, change minimap zoom and walk towards the destination. Confirm the arrow becomes a dot and clears when the item is held.
- [ ] Compare session and planning rates for two skills. Check that the estimate updates with gains, resets after a break and shows Maxed at level 99.
- [ ] Turn the plugin off. Ensure the navigation button, world map marker and overlays disappear.
- [ ] Verify farm patch transmission, diaries, fairy rings and cape variants on real characters as available.

A passing build does not confirm that every game value and every location is still current. Recheck these after relevant game updates.
