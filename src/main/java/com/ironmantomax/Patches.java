package com.ironmantomax;

import net.runelite.api.Client;
import net.runelite.api.WidgetNode;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.widgets.WidgetModalMode;
import static net.runelite.api.gameval.VarbitID.*;

/** Patch channels are reused outside each area. Require stable readings with no modal open. */
final class Patches {
    private int last=-1;
    private int count;
    private boolean herbs,seaweed;
    void observe(Client client) {
        if(herbs && seaweed) return;
        WorldPoint wp=client.getLocalPlayer().getWorldLocation();
        if(wp==null) { reset(); return; }
        int id=wp.getRegionID();
        if(id!=15008 && !herbRegion(id)) { reset(); return; }
        WorldView world=client.getTopLevelWorldView();
        if(world==null || world.isInstance()) { reset(); return; }
        for(WidgetNode node:client.getComponentTable())
            if(node.getModalMode()!=WidgetModalMode.NON_MODAL) { reset(); return; }
        sample(id,client.getVarbitValue(FARMING_TRANSMIT_A),client.getVarbitValue(FARMING_TRANSMIT_B),
            client.getVarbitValue(FARMING_TRANSMIT_D));
    }
    void reset() { last=-1; count=0; }
    boolean herbRegion(int id) {
        return id==10548 || id==11062 || id==12083 || id==6967;
    }
    void sample(int region,int a,int b,int d) {
        if(last!=region) { last=region; count=0; }
        if(++count<3) return;
        if(herbRegion(region) && d>=4 && d<=109 && d!=67) herbs=true;
        if(region==15008 && a>=4 && a<=10 && b>=4 && b<=10) seaweed=true;
    }
    boolean herbs() { return herbs; }
    boolean seaweed() { return seaweed; }
}
