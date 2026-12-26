package com.ironmantomax;

import java.lang.reflect.Proxy;
import java.util.*;
import net.runelite.api.Client;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.ui.overlay.worldmap.WorldMapPoint;
import net.runelite.client.ui.overlay.worldmap.WorldMapPointManager;
import org.junit.Test;
import static net.runelite.api.QuestState.*;
import static net.runelite.api.gameval.VarbitID.*;
import static org.junit.Assert.*;

public class RouteTest {
    private static final Guide DATA=new Guide();
    private static final Checks CHECK=new Checks(DATA);
    private final Progress p=new Progress();
    private final Map<Quest,QuestState> q=new EnumMap<>(Quest.class);
    private final Map<Skill,Integer> levels=new EnumMap<>(Skill.class);
    private final Map<Integer,Integer> vars=new HashMap<>();
    private final Stock.Bag empty=Stock.Bag.EMPTY;
    private Stock.Bag bag=empty,bank=null,worn=empty;
    private Stock.Bag item(int id,long count) { return new Stock.Bag(Map.of(id,count),Map.of()); }
    private Checks.Facts state() { return new Checks.Facts(q,levels,new Stock(bag,worn,bank,bank!=null,"12:10"),vars); }
    private Target auto() { return Target.choose(DATA,p,state(),null,true); }

    @Test public void everyMilestoneHasEvidenceAndEverySourceHasAPoint() {
        assertTrue(CHECK.scan.size()>60);
        for(int i=1;i<=Guide.LAST;i++) {
            assertFalse("no condition "+i,CHECK.report(i,state()).isEmpty());
            assertFalse("verified from empty data "+i,CHECK.met(i,state()));
        }
        for(Guide.Gear g:DATA.catalog.values()) for(Guide.Source source:g.sources) {
            assertSame(g,source.gear);
            assertSame(DATA.locations.get(source.index),source);
            assertSame(DATA.places.get(source.place.key),source.place);
            WorldPoint pt=source.place.point;
            assertTrue(pt.getX()>0 && pt.getY()>0 && pt.getPlane()>=0 && pt.getPlane()<=3);
        }
    }
    @Test public void xMarksTracksFourDigsThenCompletion() {
        p.go(5); q.put(Quest.X_MARKS_THE_SPOT,IN_PROGRESS);
        vars.put(CLUEQUEST,2);
        assertNull(auto());
        bank=empty;
        Target shed=auto();
        assertEquals(new WorldPoint(3203,3170,0),shed.place.point);
        assertEquals("Spade",shed.title);
        bank=item(952,1);assertNull(auto());
        bank=empty;bag=item(952,1);
        String[] places={"bobdig","castledig","draydig","martindig","veosend"};
        for(int stage=2;stage<=6;stage++) {
            if(stage==6) bag=new Stock.Bag(Map.of(952,1L,23071,1L),Map.of());
            vars.put(CLUEQUEST,stage);
            assertEquals(places[stage-2],auto().place.key);
            CHECK.verify(p,state(),true);
            assertEquals(5,p.step()); assertFalse(p.auto(5));
        }
        q.put(Quest.X_MARKS_THE_SPOT,FINISHED);
        CHECK.verify(p,state(),true);
        assertTrue(p.auto(5)); assertEquals(6,p.step());assertNull(auto());
    }
    @Test public void alternativesAndManualOverride() {
        p.go(5); bank=empty;
        Guide.Source shop=DATA.catalog.get("spade").sources.get(1);
        Target selected=Target.selected(shop,DATA.at(5));
        assertEquals("Sarah",selected.place.npc);
        assertSame(selected,Target.choose(DATA,p,state(),selected,false));
        assertNull(Target.choose(DATA,p,state(),null,false));
        bag=item(952,1);
        assertNull(Target.choose(DATA,p,state(),selected,false));
        assertTrue(DATA.catalog.get("spade").matches("animated spade"));
        assertEquals("Mac",DATA.catalog.get("max").sources.get(0).place.npc);
    }
    @Test public void startedIsNotFinishedAndAccessRequiresPermission() {
        q.put(Quest.FAIRYTALE_II__CURE_A_QUEEN,IN_PROGRESS);
        assertFalse(CHECK.met(28,state()));
        vars.put(FAIRYRING_PERMISSION,1);
        assertTrue(CHECK.met(28,state()));
        q.put(Quest.X_MARKS_THE_SPOT,IN_PROGRESS);
        assertFalse(CHECK.met(5,state()));
        q.put(Quest.COOKS_ASSISTANT,FINISHED);q.put(Quest.SHEEP_SHEARER,FINISHED);
        assertTrue(CHECK.met(3,state()));
        q.put(Quest.SHEEP_SHEARER,IN_PROGRESS); assertFalse(CHECK.met(3,state()));
    }
    @Test public void userMarksAndProfileMigration() {
        Progress old=Progress.parse("1:2:1"+"0".repeat(101));
        assertEquals(1,old.count()); assertFalse(old.auto(1));
        assertEquals(2,old.step()); q.put(Quest.LEARNING_THE_ROPES,FINISHED);
        CHECK.verify(old,state(),true); assertFalse(old.auto(1));
        vars.put(IRONMAN,1);
        CHECK.verify(old,state(),true); assertTrue(old.auto(1));
        assertEquals(1,old.count()); assertEquals(1,old.verified());
        Progress saved=Progress.parse(old.encode());
        assertTrue(saved.auto(1)); saved.go(1);saved.toggle(); assertTrue(saved.auto(1));
        saved.firstOpen();assertEquals(2,saved.step());
    }
    @Test public void skipVerifiedLaterStepsAndKeepManualBrowsing() {
        p.go(48); levels.put(Skill.ATTACK,59);
        levels.put(Skill.FISHING,53);levels.put(Skill.COOKING,53);
        CHECK.verify(p,state(),true); assertEquals(48,p.step());assertTrue(p.auto(49));
        levels.put(Skill.ATTACK,60);CHECK.verify(p,state(),true);assertEquals(50,p.step());
        p.go(49);CHECK.verify(p,state(),true);assertEquals(49,p.step());
        p.go(45);levels.put(Skill.PRAYER,43);CHECK.verify(p,state(),false);
        assertTrue(p.auto(45));assertEquals(45,p.step());
    }
    @Test public void slayerHelmCountsButBasicMaskDoesNot() {
        q.put(Quest.CABIN_FEVER,FINISHED);levels.put(Skill.SLAYER,58);
        worn=item(4164,1);assertFalse(CHECK.met(76,state()));
        worn=item(11865,1);assertTrue(CHECK.met(76,state()));
    }
    @Test public void fullCapeNeedsSailingAndCape() {
        for(Skill s:Skill.values()) levels.put(s,99);
        levels.put(Skill.SAILING,98);bank=item(995,2376000);
        assertFalse(CHECK.met(101,state()));assertFalse(CHECK.met(102,state()));
        levels.put(Skill.SAILING,99);
        assertTrue(CHECK.met(101,state()));assertFalse(CHECK.met(102,state()));
        worn=item(13280,1);assertTrue(CHECK.met(102,state()));
        levels.put(Skill.HUNTER,98);assertFalse(CHECK.met(102,state()));
    }
    @Test public void questPointsAndMuseumRewardsAreIndependent() {
        vars.put(-VarPlayerID.QP_TOTAL,174); vars.put(VM_KUDOS,150);
        assertFalse(CHECK.met(64,state()));assertFalse(CHECK.met(33,state()));
        vars.put(-VarPlayerID.QP_TOTAL,175);assertTrue(CHECK.met(64,state()));
        for(int id:new int[]{VM_DIGSITE_COIN_SARA,VM_DIGSITE_COIN_SENN,VM_DIGSITE_POTTERY,
            VM_DIGSITE_SYMBOL_ANC,VM_DIGSITE_SYMBOL_OLD}) vars.put(id,1);
        assertTrue(CHECK.met(33,state()));
    }
    @Test public void farmChannelsCannotCrossRegions() {
        Patches f=new Patches();
        for(int i=0;i<4;i++) f.sample(1000,5,6,11);
        assertFalse(f.herbs());assertFalse(f.seaweed());
        for(int i=0;i<4;i++) f.sample(12083,4,4,67);
        assertFalse(f.herbs());assertFalse(f.seaweed());
        f.sample(12083,4,4,10);assertTrue(f.herbs());assertFalse(f.seaweed());
        f.sample(15008,4,4,10);f.sample(15008,4,4,10);assertFalse(f.seaweed());
        f.sample(15008,4,4,10);assertTrue(f.seaweed());
    }
    @Test public void mapHasOneOwnedPinAndCleansUp() {
        List<WorldMapPoint> owned=new ArrayList<>();
        WorldMapPointManager manager=new WorldMapPointManager(){
            @Override public void add(WorldMapPoint point) { owned.add(point); }
            @Override public void remove(WorldMapPoint point) { assertTrue(owned.remove(point)); }
        };
        Client client=(Client)Proxy.newProxyInstance(Client.class.getClassLoader(),new Class[]{Client.class},
            (proxy,m,args)->null);
        RouteMap map=new RouteMap(client,manager);
        p.go(5);bank=empty;
        map.select(auto());map.select(auto());
        assertEquals(1,owned.size());
        assertTrue(owned.get(0).isJumpOnClick());assertTrue(owned.get(0).isSnapToEdge());
        assertEquals("At the marker",auto().distance(owned.get(0).getWorldPoint()));
        map.select(Target.selected(DATA.locations.get(1),DATA.at(5)));
        assertEquals(1,owned.size());assertEquals(new WorldPoint(3038,3292,0),owned.get(0).getWorldPoint());
        map.select(null);map.select(null);assertTrue(owned.isEmpty());
    }
    @Test public void bankFrameOnlyForUnpackedRequiredItemsInOpenBank() {
        BankMarks marks=new BankMarks();
        bank=new Stock.Bag(Map.of(952,1L,23067,1L),Map.of());
        marks.update(DATA.at(5),state());
        assertTrue(marks.contains(952));assertFalse(marks.contains(23067));
        bag=item(952,1);
        marks.update(DATA.at(5),state());assertFalse(marks.contains(952));
        bag=empty;q.put(Quest.X_MARKS_THE_SPOT,FINISHED);
        marks.update(DATA.at(5),state());assertFalse(marks.contains(952));
        q.clear();
        marks.update(DATA.at(5),new Checks.Facts(q,levels,new Stock(empty,empty,bank,false,"12:15"),vars));
        assertFalse(marks.contains(952));
    }
    @Test public void noWildernessDestinationAutomatically() {
        bank=empty;
        for(int i=1;i<=Guide.LAST;i++) {
            p.go(i);
            Target t=auto();
            if(t!=null) assertFalse("step "+i,t.place.dangerous());
        }
    }
    @Test public void casketRecoveryDependsOnLocation() {
        p.go(5);vars.put(CLUEQUEST,6);bank=empty;bag=item(952,1);
        assertEquals("martindig",auto().place.key);
        bank=item(23071,1);assertNull(auto());
        bag=item(23071,1);bank=empty;assertEquals("veosend",auto().place.key);
    }
    @Test public void glovesMustBeObservedAndCannotBeProvenByCoins() {
        p.go(66);bank=item(995,130000);
        CHECK.verify(p,state(),true);assertEquals(66,p.step());
        bank=empty;worn=item(7462,1);
        CHECK.verify(p,state(),true);assertTrue(p.auto(66));assertEquals(67,p.step());
        worn=empty;CHECK.verify(p,state(),true);assertTrue(p.auto(66));
    }
    @Test public void depletedHouseIsNotSeeded() {
        levels.put(Skill.CRAFTING,8);levels.put(Skill.CONSTRUCTION,25);
        vars.put(-VarPlayerID.BIRDHOUSE_TRANSMIT_A,3);vars.put(-VarPlayerID.BIRDHOUSE_TRANSMIT_B,6);
        vars.put(-VarPlayerID.BIRDHOUSE_TRANSMIT_C,9);vars.put(-VarPlayerID.BIRDHOUSE_TRANSMIT_D,1);
        assertFalse(CHECK.met(36,state()));
        vars.put(-VarPlayerID.BIRDHOUSE_TRANSMIT_D,12);
        assertTrue(CHECK.met(36,state()));
    }
}
