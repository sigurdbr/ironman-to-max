package com.ironmantomax;

import com.google.inject.Provides;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import net.runelite.api.*;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.worldmap.WorldMapPointManager;

@PluginDescriptor(name="Ironman to Max", description="Follow an Ironman route to the max cape with progress checks, bank tracking and item locations",
    tags={"ironman","guide","bank","items","quests","map","max","skills"})
public final class IronmanToMaxPlugin extends Plugin {
    static final String GROUP="ironmantomax";
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("HH:mm");
    @Inject private Client client;
    @Inject private ClientThread clientThread;
    @Inject private ClientToolbar toolbar;
    @Inject private StepStore steps;
    @Inject private IronmanToMaxConfig settings;

    @Inject private WorldMapPointManager points;
    @Inject private OverlayManager overlays;
    private final Guide guide=new Guide();
    private final Checks checks=new Checks(guide);
    private volatile RouteMap map;
    private final BankMarks marks=new BankMarks();
    private volatile IronmanToMaxPanel panel;
    private NavigationButton nav;

    // Accessed only on RuneLite's client thread. Replaced on every login and world hop.
    private Play play;
    private int nextSession;
    private static final class Play {
        final long account;
        final int number;
        String profile;
        Progress route;
        Stock.Bag bank, bag, worn;
        boolean wasOpen, inBank, dirtyBags=true, dirtyBank=true, refresh=true;
        String checked="";
        int ticks, opened, lastChat=-20;
        final Map<Quest,QuestState> quests=new EnumMap<>(Quest.class);
        Map<Integer,Integer> values=Map.of();
        final Patches patches=new Patches();
        final Pace pace=new Pace();
        Map<Skill,Integer> rates=Map.of();
        int scanAt;
        Target target,chosen;
        boolean paused,clueOnly;
        String bearing="";
        Checks.Facts facts() { return new Checks.Facts(quests,levels,stock(),values); }
        void resetMap() { paused=false; clueOnly=false; chosen=null; }
        Map<Skill,Integer> levels=Map.of(), xp=Map.of();
        Play(long account, int number, String profile, String saved) {
            this.account=account; this.number=number; this.profile=profile;
            this.route=Progress.parse(saved);
        }
        Stock stock() { return new Stock(bag,worn,bank,inBank,checked); }
    }

    @Provides IronmanToMaxConfig config(ConfigManager manager) {
        return manager.getConfig(IronmanToMaxConfig.class);
    }

    @Override protected void startUp() {
        IronmanToMaxPanel p=new IronmanToMaxPanel(guide,this::command);
        map=new RouteMap(client,points);
        overlays.add(map);
        overlays.add(map.minimap);
        overlays.add(marks);
        panel=p;
        nav=NavigationButton.builder().tooltip("Ironman to Max").icon(IronmanToMaxPanel.icon())
            .priority(6).panel(p).build();
        toolbar.addNavigation(nav);
    }

    @Override protected void shutDown() {
        panel=null;
        if (nav!=null) toolbar.removeNavigation(nav);
        nav=null;
        overlays.remove(marks);
        marks.clear();
        RouteMap old=map;
        map=null;
        if(old!=null) { overlays.remove(old); overlays.remove(old.minimap); }
        clientThread.invokeLater(() -> {
            if(old!=null) old.select(null);
            if(panel==null) play=null;
        });
    }

    private void publish(View view) {
        IronmanToMaxPanel p=panel;
        if (p!=null) SwingUtilities.invokeLater(() -> { if (panel==p) p.updateView(view); });
    }

    private void clear() {
        marks.clear();
        RouteMap active=map;
        if(active!=null) active.select(null);
        if (play!=null) {
            play=null;
            publish(View.EMPTY);
        }
    }

    @Subscribe public void onGameStateChanged(GameStateChanged e) {
        GameState state=e.getGameState();
        // LOADING is also used for short map changes inside a session.
        if(state==GameState.LOADING && play!=null) {
            play.patches.reset();
            RouteMap layer=map;
            if(layer!=null) layer.refresh(false);
        }
        if (state!=GameState.LOADING && state!=GameState.LOGGED_IN) clear();
    }

    @Subscribe public void onProfileChanged(ProfileChanged event) {
        clientThread.invokeLater(this::clear);
    }

    @Subscribe public void onItemContainerChanged(ItemContainerChanged e) {
        if (play==null) return;
        switch (e.getContainerId()) {
            case InventoryID.BANK: play.dirtyBank=true; break;
            case InventoryID.INV:
            case InventoryID.WORN: play.dirtyBags=true; break;
            default: break;
        }
    }

    private boolean visible(int id) {
        Widget w=client.getWidget(id);
        return w!=null && !w.isHidden();
    }
    private Stock.Bag read(ItemContainer c) {
        return Stock.Bag.read(c.getItems(),client::getItemDefinition);
    }

    @Subscribe public void onGameTick(GameTick ignored) {
        if (panel==null || client.getGameState()!=GameState.LOGGED_IN) return;
        long account=client.getAccountHash();
        if (account==-1 || client.getLocalPlayer()==null) { clear(); return; }
        String key=steps.profile();
        if (play==null || play.account!=account || !Objects.equals(key,play.profile)) {
            clear();
            play=new Play(account,++nextSession,key,steps.read());
        }
        Play p=play;
        p.ticks++;
        boolean changed=p.refresh;
        if (p.dirtyBags || p.bag==null || p.worn==null || p.ticks%12==0) {
            ItemContainer inv=client.getItemContainer(InventoryID.INV);
            ItemContainer eq=client.getItemContainer(InventoryID.WORN);
            // A not-yet-synchronised inventory is not an empty inventory.
            if (inv==null) return;
            Stock.Bag bag=read(inv), worn=eq==null ? Stock.Bag.EMPTY : read(eq);
            changed |= !bag.equals(p.bag) || !worn.equals(p.worn);
            p.bag=bag; p.worn=worn; p.dirtyBags=eq==null;
        }
        boolean shown=visible(InterfaceID.Bankmain.ITEMS) && !visible(InterfaceID.BankpinKeypad.UNIVERSE);
        boolean prev=p.inBank;
        boolean justOpened=shown && !p.wasOpen;
        if (justOpened) { p.opened=p.ticks; p.dirtyBank=true; }
        p.wasOpen=shown;
        p.inBank=shown && prev;

        // Only learn a bank after seeing the actual unlocked interface. Later events keep the
        // snapshot up to date, including a last-tick withdrawal when closing the interface.
        if ((shown || p.bank!=null) && (p.dirtyBank || (shown && (!prev || p.ticks%20==0)))) {
            ItemContainer bank=client.getItemContainer(InventoryID.BANK);
            if (bank!=null && (shown || p.bank!=null)) {
                boolean empty=bank.getItems().length==0;
                if (shown && (!empty || p.ticks>p.opened)) {
                    Stock.Bag fresh=read(bank);
                    changed |= !fresh.equals(p.bank);
                    p.bank=fresh; p.inBank=true; p.dirtyBank=false;
                    p.checked=TIME.format(LocalTime.now());
                } else if (!shown && !empty && p.bank!=null) {
                    Stock.Bag fresh=read(bank);
                    changed |= !fresh.equals(p.bank);
                    p.bank=fresh; p.dirtyBank=false;
                    p.checked=TIME.format(LocalTime.now());
                }
            }
            if (!shown) p.dirtyBank=false;
        }
        if (prev!=p.inBank) changed=true;
        boolean bankEntered=p.inBank && !prev;
        boolean bankLeft=prev && !shown;
        p.patches.observe(client);
        boolean inspect=p.refresh || bankEntered || bankLeft || p.ticks%4==0;
        if(inspect || p.route.step()==5 || p.quests.size()<checks.scan.size()) {
            changed |= updateQuests(p);
            Map<Integer,Integer> values=checks.read(client);
            if(p.patches.herbs()) values.put(Checks.HERB_CROP,1);
            if(p.patches.seaweed()) values.put(Checks.SEA_CROP,1);
            if(p.route.auto(36)) values.put(Checks.BIRD_RUN,1);
            changed |= !values.equals(p.values);
            p.values=values;
        }
        if(inspect) {
            Map<Skill,Integer> levels=new EnumMap<>(Skill.class), xp=new EnumMap<>(Skill.class);
            for (Skill s:Skill.values()) {
                levels.put(s,Math.min(99,client.getRealSkillLevel(s)));
                xp.put(s,client.getSkillExperience(s));
            }
            changed |= !levels.equals(p.levels) || !xp.equals(p.xp);
            Map<Skill,Integer> rates=p.pace.update(System.nanoTime()/1_000_000,xp);
            changed |= !rates.equals(p.rates);
            p.rates=rates;
            p.levels=levels; p.xp=xp;
        }
        int was=p.route.step();
        if(changed) {
            int verified=p.route.verified();
            checks.verify(p.route,p.facts(),settings.follow());
            if(verified!=p.route.verified()) save(p);
            if(was!=p.route.step()) {
                p.resetMap();
                updateQuests(p);
                p.refresh=true;
                if(settings.tips()) client.addChatMessage(ChatMessageType.GAMEMESSAGE,"",
                    "[Ironman to Max] Step "+was+" verified. Next step "+p.route.step()+" · "+guide.at(p.route.step()).title,"");
            }
        }
        if(changed || inspect) {
            changed |= point(p);
            markBank(p);
        }
        RouteMap layer=map;
        if(layer!=null && p.target!=null) {
            layer.refresh(settings.scene());
            String distance=p.target.distance(client.getLocalPlayer().getWorldLocation());
            if(!distance.equals(p.bearing)) {
                p.bearing=distance;
                if(!changed) {
                    IronmanToMaxPanel ui=panel;
                    int session=p.number;
                    Target current=p.target;
                    if(ui!=null) SwingUtilities.invokeLater(()->{
                        if(panel==ui) ui.updateBearing(session,current,distance);
                    });
                }
            }
        }
        if(changed) emit(p);
        if(bankEntered || p.refresh || (bankLeft && settings.remind())) say(p,bankLeft && !p.refresh,false);
        p.refresh=false;
    }

    private void save(Play p) {
        steps.save(p.route.encode());
        p.profile=steps.profile();
    }
    private boolean updateQuests(Play p) {
        Set<Quest> batch=EnumSet.noneOf(Quest.class);
        batch.addAll(checks.active.get(p.route.step()));
        int budget=p.quests.size()<checks.scan.size()?10:4;
        for(int i=0;i<budget;i++) {
            batch.add(checks.scan.get(p.scanAt));
            p.scanAt=(p.scanAt+1)%checks.scan.size();
        }
        boolean changed=false;
        for(Quest q:batch) {
            QuestState state=q.getState(client);
            changed |= p.quests.put(q,state)!=state;
        }
        return changed;
    }
    private boolean point(Play p) {
        Target next=p.clueOnly ? Target.clue(guide,p.facts())
            : Target.choose(guide,p.route,p.facts(),p.chosen,settings.automaticMap() && !p.paused);
        if(next==null || !next.manual) p.chosen=null;
        if(next==p.target || next!=null && next.same(p.target)) return false;
        p.target=next;
        p.bearing="";
        RouteMap layer=map;
        if(layer!=null) layer.select(next);
        return true;
    }
    private void markBank(Play p) {
        if(settings.bankMarks() && p.inBank && !p.route.has(p.route.step()))
            marks.update(guide.at(p.route.step()),p.facts());
        else marks.clear();
    }
    private void emit(Play p) {
        Checks.Facts f=p.facts();
        Target clue=p.route.step()==5 ? Target.clue(guide,f) : null;
        publish(new View(p.number,p.route,f,p.xp,checks.report(p.route.step(),f),p.target,clue,p.bearing,p.paused,p.rates));
    }
    private void say(Play p, boolean leaving, boolean manual) {
        if (!manual && (!settings.tips() || (leaving && p.ticks-p.lastChat<2))) return;
        Guide.Step step=guide.at(p.route.step());
        if (p.route.has(step.no) && !manual) return;
        String info=p.stock().advice(step,p.quests,leaving);
        if(p.route.step()==5 && p.values.getOrDefault(net.runelite.api.gameval.VarbitID.CLUEQUEST,0)==6
            && p.bank!=null && p.bank.usable.containsKey(23071)) info="Ancient casket · Withdraw it from the bank and take it to Veos.";
        if (info.isEmpty() && !manual) return;
        if (info.isEmpty()) info="No more items on this packing list.";
        String msg="[Ironman to Max "+step.no+"] "+info;
        // This adds a local game message. Nothing is typed or sent to other players.
        client.addChatMessage(ChatMessageType.GAMEMESSAGE,"",msg.length()>245 ? msg.substring(0,242)+"..." : msg,"");
        p.lastChat=p.ticks;
    }
    private void command(int session, int step, int target) {
        clientThread.invokeLater(() -> {
            Play p=play;
            if (panel==null || p==null || session!=p.number || p.route.step()!=step
                || client.getGameState()!=GameState.LOGGED_IN || p.account!=client.getAccountHash()
                || !Objects.equals(p.profile,steps.profile())) return;
            if(target==-1) { updateQuests(p); emit(p); say(p,false,true); return; }
            if(target>=Target.PIN || target==Target.CLEAR || target==Target.FOCUS
                || target==Target.RESUME || target==Target.CLUE) {
                if(target==Target.CLEAR) { p.resetMap(); p.paused=true; }
                if(target==Target.RESUME) p.resetMap();
                if(target==Target.CLUE && step==5) { p.resetMap(); p.clueOnly=true; }
                if(target>=Target.FIND) {
                    int index=target-Target.FIND;
                    if(index>=guide.locations.size() || !settings.automaticMap()) return;
                    Guide.Gear gear=guide.locations.get(index).gear;
                    Target choice=Target.search(gear,guide.at(step),p.facts());
                    if(choice!=null) {
                        p.resetMap();
                        p.chosen=choice;
                    } else if(p.chosen!=null) {
                        p.chosen=null;
                    }
                } else if(target>=Target.PIN) {
                    int index=target-Target.PIN;
                    if(index>=guide.locations.size()) return;
                    p.resetMap();
                    p.chosen=Target.selected(guide.locations.get(index),guide.at(step),p.quests);
                }
                point(p);
                RouteMap layer=map;
                if(layer!=null && p.target!=null && target==Target.FOCUS && !layer.focus())
                    client.addChatMessage(ChatMessageType.GAMEMESSAGE,"","[Ironman to Max] Open the matching area on the world map. "+p.target.place.description(),"");
                emit(p);
                return;
            }
            if(target==0) p.route.toggle();
            else if(target==Target.FIRST) p.route.firstOpen();
            else if(target>=1 && target<=Guide.LAST) p.route.go(target);
            else return;
            p.resetMap();
            save(p);
            p.refresh=true;
            updateQuests(p);
            point(p);
            markBank(p);
            emit(p);
        });
    }
}
