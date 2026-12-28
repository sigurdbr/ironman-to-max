package com.ironmantomax;

import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.coords.WorldPoint;
import static net.runelite.api.gameval.VarbitID.CLUEQUEST;

/** Immutable selection passed from the game thread to the map, overlay and sidebar. */
final class Target {
    static final int PIN=1000, FIND=2000, CLEAR=-2, FIRST=-3, FOCUS=-4, RESUME=-5, CLUE=-6;
    final Guide.Place place;
    final Guide.Source source;
    final String title;
    final Guide.Need need;
    final boolean manual;

    private Target(Guide.Place p,String title,Guide.Source source,Guide.Need n,boolean manual) {
        place=p; this.source=source; this.title=title; need=n; this.manual=manual;
    }
    private static Target item(Guide.Source s,Guide.Need n,boolean manual) {
        return new Target(s.place,s.gear.label,s,n,manual);
    }
    static Target selected(Guide.Source source,Guide.Step step) {
        return selected(source,step,java.util.Map.of());
    }
    static Target selected(Guide.Source source,Guide.Step step,java.util.Map<Quest,QuestState> quests) {
        return item(source,needed(source.gear,step,quests),true);
    }
    // An intentional search can use an unchecked bank, but never treats it as empty.
    static Guide.Need needed(Guide.Gear gear,Guide.Step step,java.util.Map<Quest,QuestState> quests) {
        int qty=1;
        for(Guide.Pack pack:step.packs) {
            if(pack.quest!=null && quests.get(pack.quest)==QuestState.FINISHED) continue;
            for(Guide.Need n:pack.list) if(n.gear==gear) qty=Math.max(qty,n.qty);
        }
        return new Guide.Need(gear,qty,false);
    }
    static Target search(Guide.Gear gear,Guide.Step step,Checks.Facts facts) {
        Guide.Need need=needed(gear,step,facts.quests);
        Stock.Status state=facts.stock.check(need).status;
        if(state!=Stock.Status.UNKNOWN && state!=Stock.Status.MISSING) return null;
        for(Guide.Source source:gear.sources)
            if(!source.place.dangerous()) return item(source,need,true);
        return null;
    }
    static Target clue(Guide guide,Checks.Facts facts) {
        if(!facts.values.containsKey(CLUEQUEST) || facts.quests.get(Quest.X_MARKS_THE_SPOT)==QuestState.FINISHED)
            return null;
        String key,title;
        switch(facts.read(CLUEQUEST)) {
            case 0: case 1: key="veos"; title="Talk to Veos"; break;
            case 2: key="bobdig"; title="Dig 1 of 4"; break;
            case 3: key="castledig"; title="Dig 2 of 4"; break;
            case 4: key="draydig"; title="Dig 3 of 4"; break;
            case 5: key="martindig"; title="Dig 4 of 4"; break;
            case 6:
                int chest=net.runelite.api.gameval.ItemID.CLUEQUEST_CASKET;
                if(!facts.stock.bag.usable.containsKey(chest)) {
                    if(facts.stock.bank!=null && facts.stock.bank.usable.containsKey(chest)) return null;
                    key="martindig"; title="Dig up the casket again"; break;
                }
                key="veosend"; title="Return to Veos in Port Sarim"; break;
            case 7: key="veosend"; title="Talk to Veos"; break;
            default: return null;
        }
        return new Target(guide.places.get(key),title,null,null,false);
    }
    boolean same(Target other) {
        return other!=null && place==other.place && source==other.source && title.equals(other.title) && manual==other.manual;
    }
    static Target choose(Guide data,Progress progress,Checks.Facts facts,Target selected,boolean automatic) {
        if(selected!=null && selected.manual) {
            Stock.Status s=facts.stock.check(selected.need).status;
            if(s==Stock.Status.MISSING || s==Stock.Status.UNKNOWN) return selected;
        }
        int no=progress.step();
        if(!automatic || progress.has(no)) return null;
        Guide.Step step=data.at(no);
        if(no==5 && facts.read(CLUEQUEST)>=6) {
            Target last=clue(data,facts);
            if(last==null || last.place.key.equals("veosend")) return last;
        }
        for(Guide.Pack p:step.packs) {
            if(p.quest!=null && facts.quests.get(p.quest)==QuestState.FINISHED) continue;
            for(Guide.Need n:p.list) {
                if(n.optional || facts.stock.check(n).status!=Stock.Status.MISSING) continue;
                if(n.gear.key.equals("coins") && (n.qty>10000 || progress.auto(7))) {
                    if(facts.levels.getOrDefault(net.runelite.api.Skill.THIEVING,0)>=55)
                        return item(n.gear.sources.get(1),n,false);
                    continue;
                }
                // Never pick the Wilderness on the player's behalf.
                for(Guide.Source s:n.gear.sources)
                    if(!s.place.dangerous()) return item(s,n,false);
            }
        }
        if(no==5 && facts.stock.bag.count(data.catalog.get("spade"),false)>0) return clue(data,facts);
        if(no==102 && facts.levels.size()==24 && facts.levels.values().stream().allMatch(v->v>=99)) {
            for(Guide.Pack p:step.packs) for(Guide.Need n:p.list)
                if(!n.optional && facts.stock.check(n).status!=Stock.Status.HELD) return null;
            return item(data.catalog.get("max").sources.get(0),new Guide.Need(data.catalog.get("max"),1,false),false);
        }
        return null;
    }
    String distance(WorldPoint from) {
        if(from==null) return "";
        WorldPoint to=place.point;
        if((to.getY()>6400)!=(from.getY()>6400)) return "Different map area";
        if(from.getPlane()!=to.getPlane()) return "Target is on plane "+to.getPlane();
        int dx=to.getX()-from.getX(),dy=to.getY()-from.getY();
        int n=from.distanceTo(to);
        if(n<2) return "At the marker";
        String[] dir={"north","northeast","east","southeast","south","southwest","west","northwest"};
        int index=Math.floorMod((int)Math.round(Math.atan2(dx,dy)*4/Math.PI),8);
        return n+" tiles "+dir[index];
    }
}
