package com.ironmantomax;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.HashSet;
import java.util.Set;
import net.runelite.api.QuestState;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

/** Decoration on the visible bank layer only. No clicks, filtering or movement of items. */
final class BankMarks extends WidgetItemOverlay {
    private volatile Set<Integer> marked=Set.of();
    BankMarks() { showOnBank(); }
    void clear() { marked=Set.of(); }
    void update(Guide.Step step,Checks.Facts f) {
        if(f.stock.state!=Stock.Bank.OPEN) { clear(); return; }
        Set<Integer> ids=new HashSet<>();
        for(Guide.Pack pack:step.packs) {
            if(pack.quest!=null && f.quests.get(pack.quest)==QuestState.FINISHED) continue;
            for(Guide.Need n:pack.list) {
                if(n.optional || f.stock.check(n).take==0) continue;
                for(int id:n.gear.ids) if(f.stock.bank.usable.containsKey(id)) ids.add(id);
            }
        }
        marked=Set.copyOf(ids);
    }
    boolean contains(int id) { return marked.contains(id); }
    @Override public void renderItemOverlay(Graphics2D g,int id,WidgetItem item) {
        if(!contains(id) || item.getQuantity()<=0) return;
        Rectangle r=item.getCanvasBounds();
        Color previous=g.getColor();
        g.setColor(IronmanToMaxPanel.BLUE);
        g.drawRoundRect(r.x,r.y,r.width-1,r.height-1,7,7);
        g.drawRoundRect(r.x+1,r.y+1,r.width-3,r.height-3,6,6);
        g.setColor(previous);
    }
}
