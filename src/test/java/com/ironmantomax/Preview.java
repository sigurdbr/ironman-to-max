package com.ironmantomax;

import java.util.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.*;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;

/** Offline fixture. No client launch or login. */
public final class Preview {
    private static void arrange(Container c) {
        c.doLayout();
        for(Component k:c.getComponents()) if(k instanceof Container) arrange((Container)k);
    }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            try {
                UIManager.setLookAndFeel("com.formdev.flatlaf.FlatDarkLaf");
                make();
            } catch(Exception e) { throw new IllegalStateException(e); }
        });
    }
    private static void make() throws Exception {
        new File("build/demo").mkdirs();
        Guide data=new Guide();
        Checks checks=new Checks(data);
        Map<Skill,Integer> lv=new EnumMap<>(Skill.class);
        for(Skill s:Skill.values()) lv.put(s,1);
        lv.put(Skill.HITPOINTS,10);
        BufferedImage[] samples=new BufferedImage[3];
        for(int i=0;i<6;i++) {
            int code=i;
            IronmanToMaxPanel panel=new IronmanToMaxPanel(data,(a,b,c)->{});
            Progress p=new Progress();
            for(int j=1;j<=4;j++) p.verify(j);
            p.go(5);
            Stock.Bag yes=new Stock.Bag(Map.of(952,1L),Map.of());
            Stock.Bag bank=i==0 ? null : i==1 ? yes : Stock.Bag.EMPTY;
            Checks.Facts facts=new Checks.Facts(Map.of(Quest.X_MARKS_THE_SPOT,QuestState.IN_PROGRESS),lv,
                new Stock(i==3?yes:Stock.Bag.EMPTY,Stock.Bag.EMPTY,bank,true,"18:42"),
                Map.of(net.runelite.api.gameval.VarbitID.CLUEQUEST,2));
            Target t=Target.choose(data,p,facts,null,true);
            View view=new View(1,p,facts,Map.of(),checks.report(5,facts),t,Target.clue(data,facts),
                t==null?"":t.distance(new net.runelite.api.coords.WorldPoint(3222,3219,0)),false);
            panel.updateView(view);
            if(i==4) panel.select(2);
            if(i==5) panel.select(1);
            panel.setSize(242,1160);
            for(int a=0;a<4;a++) arrange(panel);
            BufferedImage out=new BufferedImage(242,1160,BufferedImage.TYPE_INT_RGB);
            Graphics2D g=out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            panel.printAll(g);g.dispose();
            if(i>=1 && i<=3) samples[i-1]=out;
            ImageIO.write(out,"png",new File("build/demo/panel"+code+".png"));
        }
        BufferedImage board=new BufferedImage(826,1320,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=board.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x101719));g.fillRect(0,0,826,1320);
        g.setFont(new Font("Dialog",Font.BOLD,23));g.setColor(IronmanToMaxPanel.FG);
        g.drawString("Ironman to Max    /    X Marks the Spot",30,41);
        g.setFont(new Font("Dialog",Font.PLAIN,14));g.setColor(IronmanToMaxPanel.MUTED);
        g.drawString("Step 5     ·     RuneLite sidebar with simulated bank and quest data",30,69);
        String[] labels={"In bank","Missing","In inventory"};
        Color[] colors={IronmanToMaxPanel.BLUE,IronmanToMaxPanel.RED,IronmanToMaxPanel.GREEN};
        for(int i=0;i<3;i++) {
            int x=30+i*262;
            g.setFont(new Font("Dialog",Font.BOLD,15)); g.setColor(colors[i]);
            g.drawString(labels[i],x,104);g.fillRect(x,115,242,3);
            g.drawImage(samples[i],x,118,null);
        }
        g.dispose();
        ImageIO.write(board,"png",new File("build/demo/ironman-to-max.png"));
        ImageIO.write(IronmanToMaxPanel.icon(),"png",new File("build/demo/icon.png"));
    }
}
