package com.ironmantomax;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import javax.swing.*;
import javax.imageio.ImageIO;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;

import static com.ironmantomax.IronmanToMaxPanel.*;
import static com.ironmantomax.Surface.*;

/** Offline fixtures use actual plugin controls, icons and target projection. No client or login. */
public final class Preview {
    static final Guide DATA=new Guide();
    static final Checks CHECKS=new Checks(DATA);
    static final int W=242,H=556,SCALE=2;
    static final WorldPoint FROM=new WorldPoint(3230,3209,0);
    static final WorldPoint TO=DATA.places.get("swamp").point;
    static final Color BORDER=new Color(0x333944);
    static final Map<Skill,Integer> LEVELS=new EnumMap<>(Skill.class);
    static final Map<Skill,Integer> XP=new EnumMap<>(Skill.class);
    private static void arrange(Container c) {
        c.doLayout();
        for(Component k:c.getComponents()) if(k instanceof Container)arrange((Container)k);
    }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            try{
                UIManager.setLookAndFeel("com.formdev.flatlaf.FlatDarkLaf");
                make();
            }catch(Exception ex){throw new IllegalStateException(ex);}
        });
    }
    static IronmanToMaxPanel panel(int index) {
        IronmanToMaxPanel panel=new IronmanToMaxPanel(DATA,(a,b,c)->{});
        Progress p=new Progress();
        for(int j=1;j<=4;j++)p.verify(j);
        p.go(5);
        Stock.Bag empty=Stock.Bag.EMPTY,yes=new Stock.Bag(Map.of(952,1L),Map.of());
        Stock.Bag bank=index==0 ? null:index==1?yes:empty;
        Checks.Facts facts=new Checks.Facts(Map.of(Quest.X_MARKS_THE_SPOT,QuestState.IN_PROGRESS),LEVELS,
            new Stock(index==3?yes:empty,empty,bank,index==1,"18:42"),
            Map.of(net.runelite.api.gameval.VarbitID.CLUEQUEST,2));
        Target target=Target.choose(DATA,p,facts,null,true);
        if(index==4)target=Target.search(DATA.catalog.get("spade"),DATA.at(5),facts);
        WorldPoint player=index==3?TO:FROM;
        Map<Skill,Integer> rates=Map.of(Skill.FISHING,72_000);
        View view=new View(1,p,facts,XP,CHECKS.report(5,facts),target,Target.clue(DATA,facts),
            target==null?"":target.distance(player),false,rates);
        panel.updateView(view);
        if(index==4)panel.inspect(DATA.catalog.get("spade"));
        if(index==5)panel.article(Guide.chapter(Skill.FISHING),Skill.FISHING);
        if(index==6)panel.select(2);
        if(index==7)panel.select(1);
        panel.setSize(W,H);
        for(int j=0;j<5;j++)arrange(panel);
        return panel;
    }
    static BufferedImage canvas(int w,int h){
        return new BufferedImage(w*SCALE,h*SCALE,BufferedImage.TYPE_INT_RGB);
    }
    static Graphics2D context(BufferedImage image){
        Graphics2D g=image.createGraphics();clean(g);
        g.scale(SCALE,SCALE);int w=image.getWidth()/SCALE,h=image.getHeight()/SCALE;
        g.setPaint(new GradientPaint(0,0,new Color(0x10141a),w,h,new Color(0x090c10)));
        g.fillRect(0,0,w,h);
        return g;
    }
    static void frame(Graphics2D g,int x,int y,int w,int h){
        g.setColor(new Color(0,0,0,36));
        for(int i=6;i>0;i-=2)g.fillRoundRect(x-i,y+4-i,w+2*i,h+2*i,18+2*i,18+2*i);
        g.setColor(BORDER);g.fillRoundRect(x-1,y-1,w+2,h+2,22,22);
    }
    static void drawPanel(Graphics2D g,IronmanToMaxPanel panel,int x,int y){
        frame(g,x,y,W,H);Graphics2D local=(Graphics2D)g.create();local.translate(x,y);
        local.clip(new RoundRectangle2D.Double(0,0,W,H,20,20));panel.printAll(local);local.dispose();
    }
    static void save(String name,BufferedImage out) throws Exception{
        ImageIO.write(out,"png",new File("build/demo/"+name+".png"));
    }
    private static void make() throws Exception {
        new File("build/demo").mkdirs();
        for(Skill s:Skill.values()){ LEVELS.put(s,1);XP.put(s,0); }
        LEVELS.put(Skill.HITPOINTS,10);XP.put(Skill.HITPOINTS,1154);
        LEVELS.put(Skill.FISHING,92);XP.put(Skill.FISHING,6_572_431);
        IronmanToMaxPanel[] views=new IronmanToMaxPanel[8];
        for(int i=0;i<views.length;i++){
            views[i]=panel(i);
            BufferedImage shot=canvas(W,H);
            Graphics2D g=context(shot);views[i].printAll(g);g.dispose();save("panel"+i,shot);
        }
        int[] chosen={1,4,5};
        BufferedImage board=canvas(3*W+84,H+48);
        Graphics2D g=context(board);
        for(int i=0;i<3;i++)drawPanel(g,views[chosen[i]],24+i*(W+18),24);
        g.dispose();save("Ironman-to-Max-Prototype",board);
        save("icon",IronmanToMaxPanel.icon());
        MapPreview.make(views[2]);
    }
}
