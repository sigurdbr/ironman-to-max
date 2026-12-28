package com.ironmantomax;

import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import java.util.*;

final class View {
    static final View EMPTY=new View(0,new Progress(),Stock.NONE,Map.of(),Map.of(),Map.of());
    final int session;
    final Progress progress;
    final Stock stock;
    final Map<Quest,QuestState> quests;
    final Map<Skill,Integer> levels,xp,rates;
    final List<Checks.Result> results;
    final Target target,clue;
    final String bearing;
    final boolean paused;
    View(int session,Progress progress,Stock stock,Map<Quest,QuestState> quests,
        Map<Skill,Integer> levels,Map<Skill,Integer> xp) {
        this(session,progress,new Checks.Facts(quests,levels,stock,Map.of()),xp,List.of(),null,null,"",false);
    }
    View(int session,Progress progress,Checks.Facts f,Map<Skill,Integer> xp,
         List<Checks.Result> results,Target target,Target clue,String bearing,boolean paused) {
        this(session,progress,f,xp,results,target,clue,bearing,paused,Map.of());
    }
    View(int session,Progress progress,Checks.Facts f,Map<Skill,Integer> xp,
         List<Checks.Result> results,Target target,Target clue,String bearing,boolean paused,
         Map<Skill,Integer> rates) {
        this.rates=Map.copyOf(rates);
        this.session=session;
        this.progress=Progress.parse(progress.encode());
        this.stock=f.stock;
        this.quests=Map.copyOf(f.quests);
        this.levels=Map.copyOf(f.levels);
        this.xp=Map.copyOf(xp);
        this.results=List.copyOf(results);
        this.target=target; this.clue=clue; this.bearing=bearing; this.paused=paused;
    }
    int total() { return levels.values().stream().mapToInt(Integer::intValue).sum(); }
    long remaining(Skill s) { return Math.max(0,Guide.MAX_XP-xp.getOrDefault(s,0)); }
}
