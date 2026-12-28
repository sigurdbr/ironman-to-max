package com.ironmantomax;

import java.awt.Component;
import java.awt.Container;
import java.util.*;
import javax.swing.*;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.*;

public class PrototypeTest {
    private static final Guide GUIDE=new Guide();
    private static final Guide.Gear SPADE=GUIDE.catalog.get("spade");
    private static final Stock.Bag EMPTY=Stock.Bag.EMPTY,YES=new Stock.Bag(Map.of(952,1L),Map.of());
    private Checks.Facts state(Stock.Bag bag,Stock.Bag bank){
        return new Checks.Facts(Map.of(Quest.X_MARKS_THE_SPOT,QuestState.IN_PROGRESS),Map.of(),
            new Stock(bag,EMPTY,bank,bank!=null,"18:42"),Map.of());
    }
    @Test public void lookupsRequireAnUnambiguousMatch(){
        assertSame(SPADE,GUIDE.exact(" spaDE "));
        assertSame(SPADE,GUIDE.exact("952"));
        assertNull(GUIDE.exact("spa"));
        assertNull(GUIDE.exact("Sarah"));
        assertNull(GUIDE.exact(""));
        assertTrue(GUIDE.locations.size()<Target.FIND-Target.PIN);
        for(Guide.Gear gear:GUIDE.catalog.values()) {
            assertFalse(gear.sources.isEmpty());
            Target t=Target.search(gear,GUIDE.at(1),state(EMPTY,EMPTY));
            if(t!=null)assertFalse(t.place.dangerous());
            else assertTrue(gear.sources.stream().allMatch(s->s.place.dangerous()));
        }
    }
    @Test public void searchRespectsTheBankNotesAndInventory(){
        Guide.Step step=GUIDE.at(5);
        Target target=Target.search(SPADE,step,state(EMPTY,EMPTY));
        assertEquals("swamp",target.place.key);
        assertEquals("39 tiles southwest",target.distance(new WorldPoint(3230,3209,0)));
        assertEquals("Different map area",target.distance(new WorldPoint(3230,9000,0)));
        assertEquals("Target is on plane 0",target.distance(new WorldPoint(3230,3209,1)));
        assertNull(Target.search(SPADE,step,state(EMPTY,YES)));
        assertNull(Target.search(SPADE,step,state(YES,EMPTY)));
        assertNull(Target.search(SPADE,step,state(new Stock.Bag(Map.of(),Map.of(952,1L)),EMPTY)));
        assertNotNull(Target.search(SPADE,step,state(EMPTY,null)));
        assertNull(Target.choose(GUIDE,new Progress(),state(YES,EMPTY),target,false));
    }
    @Test public void minimapMatchesBearingAndCamera(){
        Pin.Projection far=new Pin.Projection(-27,-39,4,0);
        assertTrue(far.far);assertTrue(far.x<0 && far.y>0);
        assertEquals(Pin.RADIUS,Math.hypot(far.x,far.y),0.001);
        Pin.Projection near=new Pin.Projection(-4,-6,4,0);
        assertFalse(near.far);assertEquals(-16,near.x,.001);assertEquals(24,near.y,.001);
        Pin.Projection rotated=new Pin.Projection(0,6,4,4096);
        assertEquals(24,rotated.x,.001);assertEquals(0,rotated.y,.001);
        Pin.Projection north=new Pin.Projection(0,10,2,0);
        assertEquals(-20,north.y,.001);
        assertTrue(new Pin.Projection(0,10,8,0).far);
    }
    @Test public void measuredHoursUseRecentExperienceAndExcludeIdleGaps(){
        Pace pace=new Pace();
        for(int i=0;i<=4;i++){
            assertTrue(pace.update(i*30000,Map.of(Skill.FISHING,6_569_431+600*i)).isEmpty());
        }
        Map<Skill,Integer> result=pace.update(150000,Map.of(Skill.FISHING,6_572_431));
        assertEquals(Integer.valueOf(72000),result.get(Skill.FISHING));
        assertEquals("89h 45m",Pace.duration(Guide.MAX_XP-6_572_431,result.get(Skill.FISHING)));
        assertTrue(pace.update(271000,Map.of(Skill.FISHING,6_572_431)).isEmpty());
        assertTrue(pace.update(300000,Map.of(Skill.FISHING,6_573_000)).isEmpty());
        assertTrue(pace.update(310000,Map.of(Skill.FISHING,0)).isEmpty());
        assertEquals("Maxed",Pace.duration(-1,0));
        assertEquals("1m",Pace.duration(1,70000));
        assertEquals("1h",Pace.duration(50000,50000));
        assertEquals("–",Pace.duration(120,0));
    }
    private static <T extends Component> T find(Container parent,Class<T> type){
        for(Component child:parent.getComponents()) {
            if(type.isInstance(child))return type.cast(child);
            if(child instanceof Container){
                T match=find((Container)child,type);if(match!=null)return match;
            }
        }
        return null;
    }
    @Test public void searchCommitsOnePinWithoutASecondButton() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            List<Integer> calls=new ArrayList<>();
            IronmanToMaxPanel panel=new IronmanToMaxPanel(GUIDE,(s,n,c)->calls.add(c));
            panel.updateView(new View(1,new Progress(),state(EMPTY,EMPTY).stock,Map.of(),Map.of(),Map.of()));
            panel.select(1);
            JTextField search=find(panel,JTextField.class);
            search.setText("Spa");
            assertTrue(calls.isEmpty());
            search.setText("Spade");search.postActionEvent();
            assertEquals(List.of(Target.FIND+SPADE.sources.get(0).index),calls);
            search.setText("952");search.postActionEvent();
            assertEquals(2,calls.size());assertEquals(calls.get(0),calls.get(1));
            search.setText("Spade");panel.updateView(View.EMPTY);
            assertTrue(search.getText().isEmpty());
        });
    }
    @Test public void defaultPanelsFitAtClientWidth() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            for(int id:new int[]{0,1,2,3,4,5}){
                IronmanToMaxPanel panel=Preview.panel(id);
                JScrollPane body=find(panel,JScrollPane.class);
                assertNotNull(body);
                assertFalse("Horizontal "+id,body.getHorizontalScrollBar().isVisible());
                assertFalse("Vertical "+id,body.getVerticalScrollBar().isVisible());
            }
        });
    }
}
