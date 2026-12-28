package com.ironmantomax;

import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import static com.ironmantomax.IronmanToMaxPanel.*;

/** Native Swing controls. Captions that don't fit wrap instead of clipping. */
final class Surface {
    static final String FACE=face();
    private static String face() {
        Set<String> families=new HashSet<>(Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for(String f:new String[]{"Inter","Segoe UI","Open Sans","Dialog"}) if(families.contains(f)) return f;
        return Font.DIALOG;
    }
    static Font font(float size,boolean bold){return new Font(FACE,bold?Font.BOLD:Font.PLAIN,12).deriveFont(size);}
    static void height(JComponent c,int h) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMinimumSize(new Dimension(0,h)); c.setPreferredSize(new Dimension(186,h));
        c.setMaximumSize(new Dimension(1000,h));
    }
    static <T extends JComponent> T width(T c,int w,int h) {
        c.setPreferredSize(new Dimension(w,h)); c.setMinimumSize(new Dimension(w,h));return c;
    }
    static void gap(JPanel parent,int pixels){parent.add(Box.createVerticalStrut(pixels));}
    static void clean(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
    static JPanel box(Color color,int radius) {
        JPanel p=new JPanel() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g=(Graphics2D)graphics.create();clean(g);
                g.setColor(getBackground());
                g.fillRoundRect(0,0,getWidth(),getHeight(),radius*2,radius*2);g.dispose();
            }
        };
        p.setBackground(color);p.setOpaque(false);p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));return p;
    }
    static JPanel column(Color color,int padding) {
        JPanel p=box(color,0);
        p.setBorder(new EmptyBorder(0,padding,0,padding));return p;
    }
    static JPanel card() {
        JPanel p=box(TILE,10);
        p.setBorder(new EmptyBorder(12,12,12,12));return p;
    }
    static JPanel row(int h) {
        JPanel p=new JPanel(new BorderLayout(6,0));p.setOpaque(false);height(p,h);return p;
    }
    static JLabel label(String caption,Color color,float size,boolean bold) {
        JLabel l=new JLabel(caption);l.setForeground(color);l.setFont(font(size,bold));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);return l;
    }
    static JLabel glyph(String icon,Color c,int size) {
        JLabel l=label("",c,12,false);l.setIcon(new Glyph(icon,c,size));return l;
    }
    static void text(JPanel parent,String value,Color c,float size,boolean bold,int maxWidth) {
        Font f=font(size,bold);
        FontMetrics fm=parent.getFontMetrics(f);
        StringBuilder line=new StringBuilder();
        for(String word:value.split(" +")) {
            if(line.length()>0 && fm.stringWidth(line+" "+word)>maxWidth) {
                addLine(parent,line.toString(),c,size,bold);line.setLength(0);
            }
            if(line.length()>0) line.append(' ');
            line.append(word);
        }
        if(line.length()>0) addLine(parent,line.toString(),c,size,bold);
    }
    private static void addLine(JPanel p,String s,Color c,float size,boolean bold) {
        JLabel l=label(s,c,size,bold);height(l,(int)Math.ceil(size*1.40));p.add(l);
    }
    static void line(JPanel p){JPanel rule=new JPanel();rule.setBackground(LINE);height(rule,1);p.add(rule);}
    static void meter(JPanel p,double fraction,Color c,int thickness){
        JComponent bar=new JComponent(){
            @Override protected void paintComponent(Graphics base){
                Graphics2D g=(Graphics2D)base.create();clean(g);
                int w=getWidth(),h=getHeight();
                g.setColor(new Color(0x3e4652));g.fillRoundRect(0,0,w,h,h,h);
                g.setColor(c);g.fillRoundRect(0,0,(int)Math.round(Math.min(1,Math.max(0,fraction))*w),h,h,h);g.dispose();
            }
        };
        height(bar,thickness);p.add(bar);
    }
    static final class Action extends JButton {
        final Color fill;
        String trailing;
        Color trailColor;
        boolean tab, active;
        Action(String title,String icon,Color fg,Color bg,int h,float size,boolean bold,Runnable run) {
            super(title);
            setUI(new javax.swing.plaf.basic.BasicButtonUI());
            fill=bg;
            setOpaque(false);setForeground(fg);setContentAreaFilled(false);setBorderPainted(false);
            setRolloverEnabled(true);setFocusPainted(false);
            setBorder(new EmptyBorder(0,0,0,0));setFont(font(size,bold));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if(!icon.isEmpty()) setIcon(new Glyph(icon,fg,size>12?16:15));
            setIconTextGap(7);Surface.height(this,h);addActionListener(e->run.run());
        }
        Action tail(String icon, Color color) {
            trailing=icon;trailColor=color;setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(new EmptyBorder(0,1,0,20));return this;
        }
        @Override protected void paintComponent(Graphics base){
            Graphics2D g=(Graphics2D)base.create();clean(g);
            int w=getWidth(),h=getHeight();
            if(fill!=null) {g.setColor(fill);g.fillRoundRect(0,0,w,h,14,14);}
            if(isEnabled() && (getModel().isRollover() || getModel().isPressed())) {
                g.setColor(new Color(255,255,255,getModel().isPressed()?30:15));
                g.fillRoundRect(0,0,w,h,12,12);
            }
            if(isFocusOwner()){g.setColor(GOLD);g.drawRoundRect(1,1,w-3,h-3,12,12);}
            if(tab && active) {g.setColor(GOLD);g.fillRoundRect(6,h-3,w-12,3,3,3);}
            if(trailing!=null)new Glyph(trailing,trailColor,15).paintIcon(this,g,w-16,(h-15)/2);
            super.paintComponent(g);g.dispose();
        }
    }
    static Action button(String title,String icon,Color fg,Color bg,int h,Runnable run) {
        return new Action(title,icon,fg,bg,h,12,true,run);
    }
    static Action mini(String icon,String tip,Color fg,Runnable run) {
        Action b=button("",icon,fg,null,28,run);
        width(b,26,28);b.setToolTipText(tip);b.getAccessibleContext().setAccessibleName(tip);return b;
    }
    static Action fold(String title,String icon,boolean open,Runnable run) {
        return new Action(title,icon,open?GOLD:FG,null,41,12.5f,false,run).tail(open?"up":"down",MUTED);
    }
}
