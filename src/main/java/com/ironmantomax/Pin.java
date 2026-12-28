package com.ironmantomax;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

/** The world-map image is anchored by the tip. The minimap bearing follows camera rotation. */
final class Pin {
    static final Color EDGE=new Color(0x1b1812);
    static final int RADIUS=60;
    static final class Projection {
        final double x,y,angle;
        final boolean far;
        Projection(double east,double north,double pixelsPerTile,int yaw) {
            angle=Math.atan2(east,north)+(yaw & 16383)*Math.PI/8192;
            double distance=Math.hypot(east,north)*pixelsPerTile;
            far=distance>RADIUS;
            x=Math.sin(angle)*Math.min(distance,RADIUS);
            y=-Math.cos(angle)*Math.min(distance,RADIUS);
        }
    }
    static BufferedImage image(Color accent) {
        BufferedImage img=new BufferedImage(28,35,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=img.createGraphics();
        g.translate(14,32);
        marker(g,accent);
        g.dispose();
        return img;
    }
    static void marker(Graphics2D g,Color accent) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0,0,0,92));g.fillOval(-6,-2,12,5);
        Path2D.Double p=new Path2D.Double();
        p.moveTo(0,0);
        p.curveTo(-2,-4,-11.8,-12,-11.8,-19);
        p.curveTo(-11.8,-34.5,11.8,-34.5,11.8,-19);
        p.curveTo(11.8,-12,2,-4,0,0);
        p.closePath();
        g.setStroke(new BasicStroke(2.7f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(EDGE);g.draw(p);g.setColor(accent);g.fill(p);
        g.setColor(new Color(255,249,215,175));g.setStroke(new BasicStroke(1f));g.drawArc(-10,-29,20,20,18,144);
        g.setColor(EDGE);g.fillOval(-7,-26,14,14);g.setColor(accent);g.fillOval(-3,-22,6,6);
    }
    static void mini(Graphics2D base,double cx,double cy,Projection point,Color accent) {
        Graphics2D g=(Graphics2D)base.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(cx+point.x,cy+point.y);
        if(point.far) {
            g.rotate(point.angle);
            Polygon p=new Polygon(new int[]{0,7,0,-7},new int[]{-9,7,4,7},4);
            g.setColor(EDGE);g.setStroke(new BasicStroke(3.1f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(p);
            g.setColor(accent);g.fill(p);
            g.setColor(new Color(255,255,230,150));g.fillPolygon(new int[]{0,0,-7},new int[]{-9,4,7},3);
        } else {
            g.setColor(EDGE);g.fillOval(-6,-6,12,12);
            g.setColor(accent);g.fillOval(-5,-5,10,10);
            g.setColor(EDGE);g.fillOval(-2,-2,4,4);
        }
        g.dispose();
    }
}
