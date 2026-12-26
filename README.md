# Maxstien

**A Norwegian Ironman guide for RuneLite.** Follow 102 milestones from Tutorial Island to the Max cape. Check your inventory, equipment and last visible bank. Locate missing supplies using map pins, shop and monster names, and local scene markers.

Maxstien er laget for vanlig Ironman med medlemskap. Den bruker OSRS-navnene du ser i spillet. «Til 99» dekker alle 24 ferdigheter, inkludert Sailing.

![Tre visninger av det faktiske RuneLite-panelet med simulerte spilldata](docs/Maxstien-panel.png)

## Kom i gang

Når Maxstien er godkjent og publisert i [Plugin Hub](https://runelite.net/plugin-hub), kan du åpne RuneLite fra Jagex Launcher på vanlig måte. Åpne innstillingene, velg **Plugin Hub**, søk etter **Maxstien** og installer. Denne kildekoden eller en løs JAR gir ingen oppføring i Plugin Hub.

1. Trykk på kompasset i sidefeltet. Vent noen sekunder mens pluginen leser oppdragsstatus.
2. Åpne en vanlig bank og lås den opp selv. Du får en blå ramme rundt synlige varer du trenger fra banken til aktivt steg. Lukk banken når du er ferdig.
3. Trykk **Gå til første åpne steg**. Bruk **Finn** for å velge et annet steg, søke på en vare, et monster eller en butikk. Søk for eksempel etter `952`, `Spade` eller `Sarah`.
4. Bruk **Vis på kart** ved ønsket kilde. Åpne verdenskartet og klikk på kompassmerket. Hvis kartet allerede er åpent, kan du velge **Sentrer**. **Fjern** pauser automatisk markering til du bytter steg eller trykker **Fortsett med kartmål**.
5. Bruk **Til 99** for å sammenligne XP som gjenstår, metoder og materialanslag. Planlegg fem steg fremover nederst i stegpanelet.

## Slik fungerer spaden

Velg steg 5, **X Marks the Spot**, på en figur som har oppdraget igjen.

| Det RuneLite har sett | Panelet og kartet |
| --- | --- |
| Ingen åpen bank ennå | Åpne banken for å sjekke. Du kan slå opp kildene med en gang. |
| Én spade i banken | I banken · 1. Ta ut 1. Konturen vises når spaden er synlig i banken. |
| Kontoen mangler spade | Hentestedet i Lumbridge Swamp vises automatisk. Velg Sarah eller Animated spade for andre alternativer. |
| Spaden er i sekken | Med deg · 1. Nå kan markøren følge Veos og de fire gravestedene via oppdragsstatus. |
| Oppdraget er fullført | Steg 5 blir bekreftet og oppdragets pakkeliste skjules. |

Kartmål for butikker og monstre peker til et kjent sted. I nærheten kan markøren flytte seg til en synlig NPC med riktig navn. En gjenstand som vises på bakken i nærheten av et hentested kan få en egen markering. Andre spillere kan ha tatt varen. Butikkens beholdning og et bestemt monsterdropp kan ikke garanteres.

**Inngang**, **Start** og **Område** viser hvor du kan begynne. Noen kilder viser et råstoff eller et sted der du kan lage varen. Grotter og andre etasjer kan kreve at du bytter kartområde. Avstanden er målt i ruter i luftlinje. I instanser er markering i spillbildet slått av. Wilderness velges aldri som automatisk mål.

## Hva blir bekreftet?

Alle steg har egne målbetingelser i [Checks.java](src/main/java/no/maxstien/Checks.java). Programmet undersøker også steg lenger frem. RuneLite kan bekrefte oppdrag, faktiske nivåer uten boosts, oppdragspoeng, Kudos, dagbøker, registrert utstyr og utvalgte aktiviteter. Det kan for eksempel oppdage når fairy rings er åpnet før del II er fullført.

- Et bekreftet mål beholdes selv om du senere bruker varen. Gjenstandslista viser det du har tilgjengelig nå.
- Metodene i guiden er råd. En nivåkontroll viser resultatet uavhengig av treningsmetoden. Detaljert oppfølging av gravestedene er spesifikk for X Marks the Spot. De fleste oppdrag kontrolleres på oppdragsnivå.
- Urtefeltene i steg 38 må observeres ved Falador, Catherby, Ardougne eller Hosidius. For steg 39 må begge tangfeltene observeres plantet, og fire fuglehus må ha vært registrert. Tidligere runder som klienten aldri har sett kan mangle.
- Bruk **Merk ferdig selv** for en alternativ rute eller et tidligere utført steg du ikke kan vise frem. Egne merker telles separat. Gå tilbake og velg **Angre eget merke** for å fjerne det. Du kan slå av automatisk fremdrift i innstillingene.
- Steg 101 krever 99 i alle 24 ferdigheter. Steg 102 krever i tillegg at klienten har sett en Max cape eller en støttet variant.

## Dekning og personvern

Den lokale katalogen har 291 varer eller varegrupper, 321 kilder og 184 kartpunkter, inkludert gravesteder. Pakkelistene dekker de 102 veiledningsstegene. Noen varer er forslag eller skaffes underveis. Forbrukte ting kan vises som manglende frem til det tilknyttede oppdraget er ferdig. Spesiallagre som Tool Leprechaun, seed vault og gruppebank inngår ikke.

Bankinnholdet oppbevares i minnet. Når banken lukkes, viser panelet sist observerte beholdning og klokkeslett. Åpne banken på nytt etter utlogging, verdensbytte eller bytte av figur. RuneLite lagrer stegnummer og markeringer i figurens profil. Banknoter vises som noterte varer. Tomme plassholdere teller aldri.

Pluginen ber aldri om brukernavn, passord eller PIN. Den kan tegne markører, vise lokale beskjeder og sentrere verdenskartet på forespørsel. Alle handlinger i spillet gjør du selv. Wiki-knapper åpner nettleseren når du velger dem. Et søk som du selv sender til Wiki inneholder søkeordet ditt.

## Developer and reviewer notes

This is a standard Plugin Hub project. The plugin reads RuneLite events and public API state on the client thread and passes snapshots to Swing. It draws bank outlines, a world map point and a nearby tile marker. No custom server, automatic input, path execution, game client modifications or credential access are used. Optional OSRS Wiki links open via RuneLite's LinkBrowser. All route and source data ship in the plugin. The test harness uses simulated client data. No live account was used during automated testing.

Use JDK 21 and the bundled Gradle wrapper. Compilation targets Java 11. To build the JAR, run the tests and render the sample panels without starting RuneLite, use the following commands.

```sh
./gradlew clean test jar preview
./gradlew -PruneLiteVersion=1.13.10 clean test jar preview
```

On Windows, use `gradlew.bat`. Test reports appear in `build/reports/tests/test`. The optional Gradle `run` task is for development. The plugin itself never starts a client. The normal distribution channel is the [RuneLite Plugin Hub](https://github.com/runelite/plugin-hub).

[Data and credits](docs/SOURCES.md) · [Testing checklist](docs/TESTING.md) · [BSD 2-Clause license](LICENSE)
