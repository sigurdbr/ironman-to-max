package com.ironmantomax;

import java.util.*;
import net.runelite.api.Skill;

/** Per login, local only. Count intervals between gains, never the login XP or a first XP drop. */
final class Pace {
    private static final long WARMUP=120_000, IDLE=120_000, WINDOW=600_000;
    static final int PLAN=50_000;
    private static final class Sample {
        final long time;
        final int xp;
        Sample(long time,int xp) { this.time=time; this.xp=xp; }
    }
    private final Map<Skill,Deque<Sample>> history=new EnumMap<>(Skill.class);
    private final Map<Skill,Integer> previous=new EnumMap<>(Skill.class);

    Map<Skill,Integer> update(long now, Map<Skill,Integer> values) {
        Map<Skill,Integer> rates=new EnumMap<>(Skill.class);
        values.forEach((skill,xp)->{
            Integer before=previous.put(skill,xp);
            Deque<Sample> row=history.computeIfAbsent(skill,k->new ArrayDeque<>());
            if(before==null || xp<before || before<0) { row.clear(); return; }
            if(!row.isEmpty() && now-row.getLast().time>IDLE) row.clear();
            if(xp>before) row.addLast(new Sample(now,xp));
            while(!row.isEmpty() && now-row.getFirst().time>WINDOW) row.removeFirst();
            if(row.size()<4) return;
            Sample a=row.getFirst(), b=row.getLast();
            if(b.time-a.time>=WARMUP) {
                long rate=Math.round((b.xp-a.xp)*3600000.0/(b.time-a.time));
                if(rate>0 && rate<=Integer.MAX_VALUE) rates.put(skill,(int)rate);
            }
        });
        return rates;
    }
    static String duration(long remaining,int rate) {
        if(remaining<=0) return "Maxed";
        if(rate<=0) return "–";
        long minutes=(remaining*60+rate-1)/rate;
        if(minutes<60) return minutes+"m";
        return Guide.fmt(minutes/60)+"h"+(minutes%60==0?"":" "+minutes%60+"m");
    }
}
