package com.ironmantomax;

import org.junit.Test;
import java.lang.reflect.Proxy;
import java.lang.reflect.Field;
import java.util.*;
import java.util.function.BiFunction;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ItemComposition;
import net.runelite.api.Player;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.events.*;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.Widget;
import static org.junit.Assert.*;
import static com.ironmantomax.Stock.Status.*;

public class IronmanToMaxTest {
    private static final Guide GUIDE=new Guide();
    private static final Guide.Need SPADE=new Guide.Need(GUIDE.catalog.get("spade"),1,false);
    private static final Stock.Bag EMPTY=Stock.Bag.EMPTY;
    private static Stock.Bag bag(int id,long n) {
        return new Stock.Bag(Map.of(id,n),Map.of());
    }
    private static Stock stock(Stock.Bag b) {return new Stock(EMPTY,EMPTY,b,true,"12:01");}

    @Test public void wholeGuideAndSources() {
        assertEquals(102,GUIDE.steps.size());
        assertEquals(24,Skill.values().length);
        assertEquals(291,GUIDE.catalog.size());
        assertEquals(145,GUIDE.steps.stream().mapToInt(s->s.packs.size()).sum());
        for(Guide.Step step:GUIDE.steps) {
            assertFalse(step.packs.isEmpty());
            assertTrue(step.body.length()>20);
            assertTrue(Guide.wiki(step.wiki).startsWith("https://oldschool.runescape.wiki/w/"));
        }
        for(Guide.Gear g:GUIDE.catalog.values()) {
            assertFalse(g.key,g.sources.isEmpty());
            assertFalse(g.key,g.hint.isEmpty());
            for (Guide.Source s:g.sources) assertFalse(s.text.isBlank() || s.article.isBlank());
        }
        for(Skill skill:Skill.values()) assertEquals(6,GUIDE.chapters.get(Guide.chapter(skill)).size());
        assertEquals(14,GUIDE.materials.size());
        assertEquals(592485L,GUIDE.materials.get(9).units(6517178));
    }
    @Test public void findByItemIdNameOrMonster() {
        assertTrue(SPADE.gear.matches("952"));
        assertTrue(SPADE.gear.matches("spade"));
        assertTrue(GUIDE.catalog.get("mask").matches("cave horror"));
        assertTrue(GUIDE.at(5).matches("x marks"));
        assertTrue(SPADE.gear.sources.stream().anyMatch(s->s.kind.equals("Shop") && s.text.contains("Sarah")));
        assertTrue(SPADE.gear.sources.stream().anyMatch(s->s.kind.equals("Monster") && s.text.contains("Animated spade")));
        assertTrue(GUIDE.uses.get("spade").contains(GUIDE.at(72)));
        assertFalse(GUIDE.uses.get("spade").contains(GUIDE.at(30)));
    }
    @Test public void missingAndUnseenAreDifferent() {
        assertEquals(UNKNOWN, Stock.NONE.check(SPADE).status);
        assertEquals(MISSING,stock(EMPTY).check(SPADE).status);
        assertTrue(stock(EMPTY).advice(GUIDE.at(5),Map.of(),false).contains("Lumbridge Swamp"));
        assertTrue(Stock.NONE.advice(GUIDE.at(5),Map.of(),false).contains("Open your bank"));
    }
    @Test public void bankWithdrawalAndWornEquipment() {
        assertEquals(BANK,stock(bag(952,2)).check(SPADE).status);
        assertTrue(stock(bag(952,2)).check(SPADE).message().contains("In bank"));
        assertEquals(HELD,new Stock(bag(952,1),EMPTY,EMPTY,false,"").check(SPADE).status);
        assertEquals(HELD,new Stock(EMPTY,bag(1359,1),null,false,"")
            .check(new Guide.Need(GUIDE.catalog.get("axe"),1,false)).status);
        assertEquals(HELD,new Stock(bag(7409,1),EMPTY,null,false,"")
            .check(new Guide.Need(GUIDE.catalog.get("saks"),1,false)).status);
        assertTrue(new Stock(EMPTY,EMPTY,bag(952,1),false,"17:00").check(SPADE).message().contains("Last seen in bank"));
    }
    @Test public void hintsAndSharedStock() {
        Stock both=new Stock(bag(952,1),EMPTY,bag(952,6),true,"17:00");
        assertTrue(both.check(SPADE).message().contains("In bank 6"));
        assertEquals("",both.advice(GUIDE.at(5),Map.of(),true));
        Stock behind=new Stock(EMPTY,EMPTY,bag(952,1),false,"17:00");
        assertTrue(behind.advice(GUIDE.at(5),Map.of(),true).contains("Withdraw 1"));
        String missing=stock(EMPTY).advice(GUIDE.at(5),Map.of(),false);
        for(String part:List.of("Missing 1","Lumbridge Swamp","Sarah","Animated spade"))
            assertTrue(part,missing.contains(part));
        assertTrue(missing.length()<225);
        assertTrue(GUIDE.catalog.get("dx").matches("dagannoth rex"));
        assertTrue(GUIDE.catalog.get("saks").matches("sarah"));
    }
    @Test public void lastBankAndWikiAddresses() {
        Stock last=new Stock(EMPTY,EMPTY,EMPTY,false,"19:00");
        assertTrue(last.check(SPADE).summary().contains("last check"));
        assertEquals("https://oldschool.runescape.wiki/w/Sarah%27s_Farming_shop.",Guide.wiki("Sarah's Farming shop."));
        assertEquals("https://oldschool.runescape.wiki/w/Spade#Item_spawns",Guide.wiki("Spade#Item_spawns"));
        assertTrue(GUIDE.catalog.values().stream().flatMap(g -> g.sources.stream())
            .filter(s -> s.kind.equals("Monster")).count()>=45L);
        assertTrue(GUIDE.catalog.values().stream().flatMap(g -> g.sources.stream())
            .filter(s -> s.kind.equals("Shop")).count()>=98L);
    }
    @Test public void partialToolsAndMaterials() {
        Guide.Need clay=new Guide.Need(GUIDE.catalog.get("clay"),6,false);
        Stock.Check c=new Stock(bag(434,2),EMPTY,bag(434,3),true,"").check(clay);
        assertEquals(MISSING,c.status);
        assertEquals(3,c.take); assertEquals(1,c.missing);
        Stock.Check full=new Stock(bag(434,2),EMPTY,bag(434,20),true,"").check(clay);
        assertEquals(BANK,full.status); assertEquals(4,full.take);assertEquals(0,full.missing);
        assertEquals(0L,new Stock(bag(995,Integer.MAX_VALUE),EMPTY,bag(995,99),true,"")
            .check(new Guide.Need(GUIDE.catalog.get("coins"),2376000,false)).missing);
    }
    @Test public void profileRoundtripAndUndo() {
        Progress p=Progress.parse(null);
        p.toggle();p.go(5);p.toggle();p.go(102);p.toggle();
        Progress saved=Progress.parse(p.encode());
        assertEquals(3,saved.count());assertEquals(2,saved.step());assertTrue(saved.has(102));
        saved.go(5);saved.toggle();assertFalse(saved.has(5));
        assertEquals(0,Progress.parse("garbage").count());
        assertTrue(p.has(5));
        assertEquals(1,Progress.parse(null).step());
    }

    @SuppressWarnings("unchecked")
    private static <T> T mock(Class<T> type,BiFunction<String,Object[],Object> behavior) {
        return (T)Proxy.newProxyInstance(type.getClassLoader(),new Class[]{type},
            (proxy,method,args)->behavior.apply(method.getName(),args));
    }
    private static ItemComposition def(int id) {
        return mock(ItemComposition.class,(method,args)->{
            if(method.equals("getPlaceholderTemplateId"))return id==99001 ? 14401:-1;
            if(method.equals("getNote")) return id==953?799:-1;
            if(method.equals("getLinkedNoteId")) return 952;
            return id;
        });
    }
    @Test public void placeholdersEmptySlotsAndNotes() {
        Stock.Bag fake=Stock.Bag.read(new Item[]{new Item(-1,0),new Item(952,0),new Item(99001,1),
            new Item(953,2),null},IronmanToMaxTest::def);
        assertTrue(fake.usable.isEmpty());
        assertEquals(2,fake.count(SPADE.gear,true));
        assertEquals(NOTE,new Stock(fake,EMPTY,EMPTY,true,"").check(SPADE).status);
        Stock.Bag combined=Stock.Bag.read(new Item[]{new Item(952,1),new Item(952,1)},IronmanToMaxTest::def);
        assertEquals(2,combined.count(SPADE.gear,false));
    }
    @Test public void questFinishedDoesNotRequestSpade() {
        String m=stock(EMPTY).advice(GUIDE.at(5),Map.of(Quest.X_MARKS_THE_SPOT, QuestState.FINISHED),false);
        assertFalse(m.contains("Spade"));
        assertEquals("",stock(EMPTY).advice(GUIDE.at(5),Map.of(),true));
    }

    private int account=11;
    private boolean open, pin;
    private final Map<Integer,Item[]> content=new HashMap<>();
    private final List<String> chat=new ArrayList<>();
    private final Player loggedIn=mock(Player.class,(name,args)->null);
    private final Widget visible=mock(Widget.class,(name,args)->false);
    private ItemContainer container(int type) {
        return mock(ItemContainer.class,(m,a)->m.equals("getId")?type:content.getOrDefault(type,new Item[0]));
    }
    private Object nextCall(String name,Object[] args) {
        switch(name) {
            case "getGameState": return GameState.LOGGED_IN;
            case "getAccountHash": return (long)account;
            case "getLocalPlayer": return loggedIn;
            case "getItemContainer": return container((int)args[0]);
            case "getItemDefinition": return def((int)args[0]);
            case "getRealSkillLevel": return 1;
            case "getVarbitValue":
            case "getVarpValue": return 0;
            case "getSkillExperience": return 0;
            case "getWidget":
                int id=(int)args[0];
                return (open && id==InterfaceID.Bankmain.ITEMS)||(pin && id==InterfaceID.BankpinKeypad.UNIVERSE) ? visible:null;
            case "getIntStack": return new int[]{1};
            case "runScript": return null;
            case "addChatMessage": chat.add((String)args[2]);return null;
            default: throw new AssertionError(name);
        }
    }
    private static void inject(Object target,String key,Object obj) throws Exception {
        Field f=target.getClass().getDeclaredField(key);f.setAccessible(true);f.set(target,obj);
    }
    @Test public void simulateClientTicksAndChangingCharacter() throws Exception {
        IronmanToMaxPlugin plugin=new IronmanToMaxPlugin();
        inject(plugin,"client",mock(Client.class,this::nextCall));
        inject(plugin,"settings",new IronmanToMaxConfig(){});
        inject(plugin,"steps",new StepStore(){
            @Override String profile(){return "local"+account;}
            @Override String read(){Progress p=new Progress();p.go(5);return p.encode();}
        });
        SwingUtilities.invokeAndWait(()->{
            try {inject(plugin,"panel",new IronmanToMaxPanel(GUIDE,(a,b,c)->{}));}
            catch(Exception e){throw new AssertionError(e);}
        });
        GameTick tick=new GameTick();
        content.put(InventoryID.BANK,new Item[]{new Item(952,1)});
        // A stale bank container exists, but no bank widget is visible.
        plugin.onGameTick(tick);
        assertTrue(chat.get(0).contains("Open your bank"));
        open=true;pin=true;plugin.onGameTick(tick);assertEquals(1,chat.size());
        pin=false;plugin.onGameTick(tick);
        assertTrue(chat.get(1).contains("Spade") && chat.get(1).contains("In bank"));
        plugin.onGameTick(tick);plugin.onGameTick(tick);assertEquals(2,chat.size());
        content.put(InventoryID.BANK,new Item[]{new Item(952,0)});
        content.put(InventoryID.INV,new Item[]{new Item(952,1)});
        for(int id:new int[]{InventoryID.BANK,InventoryID.INV})
            plugin.onItemContainerChanged(new ItemContainerChanged(id,container(id)));
        plugin.onGameTick(tick);
        open=false;plugin.onGameTick(tick);
        assertEquals(2,chat.size()); // no warning for an item already in the backpack
        content.clear();account=12;
        plugin.onGameTick(tick);
        assertTrue(chat.get(2).contains("Open your bank"));
        open=true;plugin.onGameTick(tick);plugin.onGameTick(tick);
        assertTrue(chat.get(3).contains("Lumbridge Swamp"));
        GameStateChanged logout=new GameStateChanged();
        logout.setGameState(GameState.LOGIN_SCREEN);
        plugin.onGameStateChanged(logout);
        Field active=IronmanToMaxPlugin.class.getDeclaredField("play");active.setAccessible(true);
        assertNull(active.get(plugin));
        SwingUtilities.invokeAndWait(()->{});
    }

    @Test public void englishPluginAndCatalog() {
        assertEquals("Ironman to Max", IronmanToMaxPlugin.class.getAnnotation(
            net.runelite.client.plugins.PluginDescriptor.class).name());
        assertEquals("2,376,000", Guide.fmt(2376000));
        assertEquals("Pickaxe", GUIDE.catalog.get("pick").label);
        assertTrue(GUIDE.at(1).matches("account type"));
        assertTrue(GUIDE.at(102).body.contains("Sailing"));
        assertEquals(114, GUIDE.chapters.values().stream().mapToInt(List::size).sum());
        assertEquals(321, GUIDE.locations.size());
        assertEquals(184, GUIDE.places.size());
        assertTrue(GUIDE.places.get("crazy").dangerous());
        assertFalse(GUIDE.places.get("swamp").dangerous());
    }

    @Test public void englishPackingAndMapLabels() {
        assertEquals("Open your bank to check", Stock.NONE.check(SPADE).summary());
        assertEquals("In bank · 2", stock(bag(952,2)).check(SPADE).summary());
        assertEquals("Withdraw 1", stock(bag(952,2)).check(SPADE).details());
        assertEquals("Missing 1", stock(EMPTY).check(SPADE).summary());
        assertEquals("In inventory · 1", new Stock(bag(952,1),EMPTY,EMPTY,true,"").check(SPADE).summary());
        assertEquals("Spawn · Lumbridge Swamp shed", SPADE.gear.sources.get(0).place.description());
        assertEquals("Shop", SPADE.gear.sources.get(1).kind);
        assertEquals("Monster", SPADE.gear.sources.get(2).kind);
    }

    @Test public void renamedPluginReadsPreviousProfileWithoutOverwritingIt() {
        Map<String,String> values = new HashMap<>();
        StepStore store = new StepStore() {
            @Override String load(String group, String key) { return values.get(group + "/" + key); }
        };
        assertNull(store.read());
        values.put("maxstien/routeV1", "1:2:1" + "0".repeat(101));
        assertTrue(Progress.parse(store.read()).has(1));
        Progress prior = new Progress();
        prior.verify(1);
        prior.go(5);
        values.put("maxstien/routeV2", prior.encode());
        assertTrue(Progress.parse(store.read()).auto(1));
        assertEquals(5, Progress.parse(store.read()).step());
        Progress current = new Progress();
        current.go(42);
        values.put("ironmantomax/routeV2", current.encode());
        assertEquals(42, Progress.parse(store.read()).step());
        assertEquals(prior.encode(), values.get("maxstien/routeV2"));
    }
}
