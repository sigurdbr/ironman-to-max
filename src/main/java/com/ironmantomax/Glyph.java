package com.ironmantomax;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.swing.Icon;

import static com.ironmantomax.IronmanToMaxPanel.*;

/** Small original vector icons at RuneLite's native sidebar scale. */
final class Glyph implements Icon {
    final String name;
    final Color color;
    final int size;
    Glyph(String name,Color c,int size){ this.name=name; color=c; this.size=size; }
    @Override public int getIconWidth(){ return size; }
    @Override public int getIconHeight(){ return size; }
    @Override public void paintIcon(Component c, Graphics base,int x,int y) {
        Graphics2D g=(Graphics2D)base.create();
        g.translate(x,y);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);
        g.scale(size/20d,size/20d);
        g.setColor(color);
        g.setStroke(new BasicStroke(1.65f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        switch(name) {
            case "brand":
                g.setStroke(new BasicStroke(1.2f));
                g.draw(new Ellipse2D.Double(2.6,2.6,14.8,14.8));
                g.rotate(.55,10,10);g.setColor(BG);
                Path2D needle=path(10,-.7,14.1,10,10,20.7,5.9,10,10,-.7);
                g.setStroke(new BasicStroke(2.4f));g.draw(needle);
                g.setColor(new Color(0xfff1cb));g.fill(path(10,-.4,13.6,10,10,20.4,6.4,10));
                g.setColor(color);g.fill(path(10,-.4,13.6,10,6.4,10));
                g.setColor(BG);g.fill(new Ellipse2D.Double(8.4,8.4,3.2,3.2));break;
            case "bank":
                line(g,1,7,10,2,19,7,1,7);line(g,2,17,18,17);
                for(int i=4;i<=16;i+=4)line(g,i,9.5,i,14);
                break;
            case "book":
                g.draw(new RoundRectangle2D.Double(3,2.5,14,15,2,2));line(g,6.5,2.5,6.5,17);
                line(g,9.5,7,14,7);line(g,9.5,10,13,10);break;
            case "list":
                for(int i=4;i<=16;i+=6){line(g,8,i,17,i);line(g,2,i,3,i+1,5,i-1.5);}break;
            case "route":
                g.drawOval(2,13,4,4);g.drawOval(14,3,4,4);line(g,6,15,14,15);
                g.drawArc(11,10,5,5,-90,180);line(g,6,10,14,10);g.drawArc(4,5,5,5,90,180);
                line(g,6,5,14,5);break;
            case "search":
                g.draw(new Ellipse2D.Double(2.1,2.1,11.7,11.7));line(g,12.4,12.4,17.8,17.8);break;
            case "stats":
                for(int i=0;i<3;i++)g.fill(new RoundRectangle2D.Double(2+i*6,12-i*5,3.5,6+i*5,1.8,1.8));break;
            case "left":line(g,12.6,4.7,7.3,10,12.6,15.3);break;
            case "right":line(g,7.4,4.7,12.7,10,7.4,15.3);break;
            case "down":line(g,4.7,7.4,10,12.7,15.3,7.4);break;
            case "up":line(g,4.7,12.6,10,7.3,15.3,12.6);break;
            case "clear":line(g,5,5,15,15);line(g,5,15,15,5);break;
            case "check":line(g,3,10,8,15,17,5);break;
            case "more":for(int i=4;i<=16;i+=6)g.fillOval(i-1,9,2,2);break;
            case "pin":
                Path2D p=new Path2D.Double();
                p.moveTo(10,18.5);p.curveTo(-12,-4,32,-4,10,18.5);g.draw(p);
                g.fillOval(8,6,4,4);break;
            case "map":
                line(g,1.5,4,7,2,13,4.5,18.5,2.5,18.5,16,13,18,7,15.5,1.5,17.5,1.5,4);
                line(g,7,2,7,15.5);line(g,13,4.5,13,18);break;
            case "center":
                g.drawOval(3,3,14,14);g.fillOval(8,8,4,4);
                for(int i=0;i<4;i++){line(g,10,.5,10,4.5);g.rotate(Math.PI/2,10,10);}break;
            case "bag":
                g.draw(new RoundRectangle2D.Double(3,5,14,13,4,4));
                g.drawArc(7,1,6,7,0,180);line(g,6.5,9,13.5,9);line(g,6.5,13,13.5,13);
                break;
            case "shop":
                line(g,2,8,4,3,16,3,18,8);for(int i=2;i<=14;i+=4)g.drawArc(i,6,4,4,180,180);
                line(g,4,10,4,17,16,17,16,10);line(g,8,17,8,13,12,13,12,17);break;
            case "combat":
                line(g,5,14,1.8,18);line(g,2,11,9,18);
                line(g,4.5,13.5,14,4,18.5,1.5,16,6,6.5,15.5);
                line(g,3,3,7,7);line(g,13,13,18,18);line(g,11,18,18,11);break;
            case "edit":
                line(g,2.5,17.5,3.5,13,14.5,2,18,5.5,7,16.5,2.5,17.5);line(g,12,4.5,15.5,8);break;
            case "clock":
                g.drawOval(2,2,16,16);line(g,10,5,10,10,13.5,12);break;
            case "spade":
                g.rotate(.72,10,10);
                g.setStroke(new BasicStroke(1.65f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.setColor(new Color(0xb77946));line(g,10,4,10,14);
                g.setColor(new Color(0xe9b776));line(g,7.7,1,12.3,1,12.3,3.8,10,5.3,7.7,3.8,7.7,1);
                g.setColor(new Color(0x8b9cac));
                g.fill(path(6.4,12,13.6,12,13.4,16.6,10,19.7,6.6,16.6));
                g.setColor(new Color(0xdde5ec));g.fill(path(6.4,12,10,12,10,19.7,6.6,16.6));
                g.setColor(new Color(0xbcc8d5));g.fillRect(9,10,2,6);break;
            case "fish":
                g.rotate(-.44,10,10);
                g.setColor(new Color(0x447f9e));g.fill(path(6,7,8,3,13,6,11,10,8,16,6,13));
                g.setColor(new Color(0x8fcbdf));g.fill(path(6,10,1,5.7,1.6,10,1,14.3));
                g.fill(path(4,10,8,6.3,13.4,5.8,17.4,7.6,19.6,10,16.7,13.2,12,14.5,8,13.7));
                g.setColor(new Color(0xd9ebea));g.fill(path(4,10,19.6,10,16.7,13.2,12,14.5,8,13.7));
                g.setColor(new Color(0x203443));g.fill(new Ellipse2D.Double(15,8,1.7,1.7));
                g.setColor(new Color(0x5188a3));g.fill(path(8,11,12,10,9,13));break;
            default:
                if(name.startsWith("arrow")) {
                    g.rotate(Integer.parseInt(name.substring(5))*Math.PI/4,10,10);
                    g.fill(path(10,.7,17.3,18.2,10,14.3,2.7,18.2));
                }
        }
        g.dispose();
    }
    private static Path2D path(double... v) {
        Path2D p=new Path2D.Double();p.moveTo(v[0],v[1]);
        for(int i=2;i<v.length;i+=2)p.lineTo(v[i],v[i+1]);
        return p;
    }
    private static void line(Graphics2D g,double... v) {g.draw(path(v));}
    static BufferedImage logo() {
        BufferedImage out=new BufferedImage(18,18,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=out.createGraphics();new Glyph("brand",GOLD,18).paintIcon(null,g,0,0);g.dispose();
        return out;
    }
}
