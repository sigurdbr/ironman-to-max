package com.ironmantomax;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import net.runelite.api.coords.WorldPoint;
import static com.ironmantomax.Preview.*;
import static com.ironmantomax.IronmanToMaxPanel.*;
import static com.ironmantomax.Surface.*;

/** Test-only illustration. Positions use real world-point deltas. Terrain is schematic. */
final class MapPreview {
    static final int WIDTH=376, HEIGHT=330, PX=229, PY=86;
    static final int DX=TO.getX()-FROM.getX(), DY=TO.getY()-FROM.getY();
    static final int TX=PX+DX*4, TY=PY-DY*4;
    private static void ink(Graphics2D g,int c){g.setColor(new Color(c));}
    private static void fill(Graphics2D g,int c,int x,int y,int w,int h){ink(g,c);g.fillRect(x,y,w,h);}
    private static void stroke(Graphics2D g,Shape path,float w,int c){
        ink(g,c);g.setStroke(new BasicStroke(w,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(path);
    }
    private static Path2D trail(int... pts){
        Path2D p=new Path2D.Double();p.moveTo(pts[0],pts[1]);
        for(int i=2;i<pts.length;i+=2)p.lineTo(pts[i],pts[i+1]);
        return p;
    }
    private static void road(Graphics2D g,int w,int... pts) {
        Shape line=trail(pts);
        stroke(g,line,w+5,0x7e7d55);stroke(g,line,w+2,0x9b8b60);stroke(g,line,w,0xb9a477);
    }
    private static void pond(Graphics2D g,int x,int y,int w,int h){
        Shape pool=new Ellipse2D.Double(x,y,w,h);
        stroke(g,pool,7,0x5e6846);stroke(g,pool,4,0x434f3a);
        ink(g,0x45615a);g.fill(pool);stroke(g,pool,1,0x6a8166);
        ink(g,0x718976);g.fillRect(x+w/3,y+4,6,1);g.fillRect(x+w/2,y+h-4,4,1);
    }
    private static void house(Graphics2D g,int x,int y,int w,int h,int roof){
        fill(g,0x414335,x+3,y+4,w,h);fill(g,0x312f28,x-2,y-2,w+4,h+4);
        fill(g,0xbaab84,x,y,w,h);fill(g,0x423b30,x+w/2-2,y+h-3,5,5);
        fill(g,roof,x,y-1,w,h-4);
        g.setColor(new Color(255,246,211,43));g.fillRect(x,y-1,w,(h-5)/2);
        g.setColor(new Color(30,23,17,60));g.fillRect(x,y+(h-5)/2,w,(h-5)/2);
        for(int i=2;i<h-5;i+=4)g.drawLine(x,y+i,x+w-1,y+i);
        fill(g,0xb59b77,x-1,y+(h-5)/2-1,w+2,2);
        fill(g,0x544738,x+w-6,y-4,4,6);
    }
    private static void tree(Graphics2D g,int x,int y,int r,Random rng){
        g.setColor(new Color(21,34,25,92));g.fillOval(x-r+2,y-r+5,2*r+2,2*r);
        fill(g,0x3e3828,x-1,y+1,3,r+3);
        int[] colors={0x496846,0x5b743e,0x3c6142,0x506b3a};
        Color main=new Color(colors[rng.nextInt(4)]);
        for(int i=0;i<4;i++){
            int dx=x+(i==0?-r/2:i==1?r/2:0),dy=y+(i<2?0:i==2?-r/2:r/3);
            int a=r*3/4;
            g.setColor(main.darker().darker());g.fillOval(dx-a-1,dy-a-1,2*a+2,2*a+3);
            g.setColor(main);g.fillOval(dx-a,dy-a,2*a,2*a);
            g.setColor(new Color(205,215,114,75));g.fillOval(dx-a+1,dy-a+1,a,a*2/3);
        }
    }
    private static void terrain(Graphics2D g){
        Random random=new Random(102);
        g.setPaint(new GradientPaint(100,50,new Color(0x83905a),100,235,new Color(0x555f40)));
        g.fillRect(-40,-50,500,460);
        for(int i=0;i<540;i++){
            int x=random.nextInt(440)-25,y=random.nextInt(410)-25;
            g.setColor(new Color(random.nextBoolean()?0x0c172c14:0x0be7c877,true));
            g.fillOval(x,y,14+random.nextInt(43),8+random.nextInt(15));
        }
        Polygon river=new Polygon(new int[]{270,276,272,283,282,264,260,274,278,269,270,258,248,226,216,205,209,222,238,256,277,289,299,304,317,312,304,310,314,304,315,321,317},
          new int[]{-60,0,27,47,71,96,111,134,146,163,175,193,213,225,243,263,281,291,296,293,276,239,215,199,179,141,118,99,83,63,32,19,-60},33);
        stroke(g,river,14,0x666a45);stroke(g,river,9,0xa39669);stroke(g,river,5,0x869582);
        ink(g,0x346575);g.fill(river);stroke(g,river,2,0x639492);
        for(int i=0;i<200;i++){
            int x=200+random.nextInt(123),y=random.nextInt(320);
            if(river.contains(x,y,8,2)){g.setColor(new Color(186,223,197,55));g.fillRect(x,y,3+random.nextInt(6),1);}
        }
        road(g,12,210,-30,210,7,222,23,226,55,218,75,210,107,188,123,167,124,149,132);
        road(g,10,137,42,182,42,201,49,227,48,241,52,272,53);
        road(g,10,312,53,332,52,350,41,392,40);
        road(g,5,148,132,133,159,113,169,99,184,90,208,104,225,103,241,109,261,109,275,98,290,66,301);
        road(g,5,202,94,191,106,169,107,147,100,99,101,74,111,29,109,-5,129);
        fill(g,0x453925,265,43,58,20);
        for(int x=266;x<322;x+=5)fill(g,0xa78854,x,45,4,16);
        fill(g,0xc4a873,263,43,61,2);fill(g,0xc4a873,263,60,61,2);
        fill(g,0x414839,67,-10,112,97);fill(g,0xaaa787,65,-10,111,94);
        fill(g,0x7e8068,71,-10,99,88);fill(g,0x8c955a,77,-5,87,76);
        fill(g,0xafa57f,125,37,55,11);
        for(int x:new int[]{61,160})for(int y:new int[]{-6,68}){
            fill(g,0x434a40,x+1,y+3,22,21);fill(g,0xc3bb9d,x,y,21,21);
            fill(g,0x615f53,x+3,y+3,15,15);fill(g,0x777368,x+5,y+5,11,11);
            for(int j=0;j<22;j+=6)fill(g,0xdad0af,x+j,y-1,3,4);
        }
        house(g,86,14,38,45,0x71675b);house(g,194,-2,17,23,0x875847);
        house(g,238,9,27,24,0x91694b);house(g,233,65,20,14,0x915b48);
        house(g,222,103,23,17,0x895c42);house(g,340,67,30,25,0x925f49);
        house(g,323,106,21,15,0x836344);
        house(g,TX-10,TY-7,20,18,0x8b7351);
        int[][] water={{11,198,48,22},{42,187,33,17},{-5,275,58,21},{52,233,16,11},{149,198,39,15},
          {161,190,19,14},{146,284,31,18},{171,293,22,10},{69,321,55,21},{124,316,18,8}};
        for(int[] spot:water)pond(g,spot[0],spot[1],spot[2],spot[3]);
        for(int i=0;i<255;i++){
            int x=random.nextInt(416)-16,y=random.nextInt(394)-28;
            if((x>50 && x<326 && y<120) || river.contains(x-8,y-8,6,6) || (x>199 && x<322 && y<304)
                || (x>313 && y<135) || (x>81 && x<150 && y>146 && y<284) || (x>18&&x<185&&y>119&&y<149))continue;
            boolean wet=false;
            for(int[] spot:water)if(new Rectangle(spot[0],spot[1],spot[2],spot[3]).contains(x,y))wet=true;
            if(wet || random.nextInt(100)>68)continue;
            tree(g,x,y,3+random.nextInt(4),random);
        }
        for(int i=0;i<11000;i++){
            g.setColor(random.nextBoolean()?new Color(255,239,164,15):new Color(12,12,7,17));
            g.fillRect(random.nextInt(440)-26,random.nextInt(400)-35,1+random.nextInt(3),1+random.nextInt(2));
        }
        g.setColor(new Color(9,18,23,34));g.fillRect(-35,-35,440,413);
    }
    private static void labelBox(Graphics2D g,String label,int x,int y,Color fg){
        g.setFont(font(12,true));int w=g.getFontMetrics().stringWidth(label)+18;
        g.setColor(new Color(11,15,18,226));g.fillRoundRect(x-w/2,y-12,w,24,10,10);
        g.setColor(fg);g.drawString(label,x-(w-18)/2,y+4);
    }
    private static void world(Graphics2D base,int x,int y){
        frame(base,x,y,WIDTH,HEIGHT);
        Graphics2D g=(Graphics2D)base.create();g.translate(x,y);
        g.clip(new RoundRectangle2D.Double(0,0,WIDTH,HEIGHT,20,20));
        terrain(g);
        labelBox(g,"World map",59,27,FG);
        g.setColor(new Color(13,17,18,204));g.fillOval(WIDTH-52,12,40,40);
        g.setFont(font(10,true));g.setColor(FG);g.drawString("N",WIDTH-36,26);
        new Glyph("arrow0",GOLD,16).paintIcon(null,g,WIDTH-40,28);
        g.setColor(new Color(166,221,253,65));g.fillOval(PX-14,PY-14,28,28);
        g.setColor(BG);g.fillOval(PX-7,PY-7,14,14);
        g.setColor(Color.WHITE);g.fillOval(PX-5,PY-5,10,10);
        labelBox(g,"You",PX-33,PY,FG);
        g.setColor(new Color(255,192,85,62));g.fillOval(TX-18,TY-18,36,36);
        g.setColor(GOLD);g.setStroke(new BasicStroke(1.5f));g.drawOval(TX-13,TY-13,26,26);
        Graphics2D pin=(Graphics2D)g.create();pin.translate(TX,TY);pin.scale(1.2,1.2);Pin.marker(pin,GOLD);pin.dispose();
        labelBox(g,"Spade",TX,TY-56,GOLD);
        g.setColor(new Color(12,15,18,200));g.fillRoundRect(13,HEIGHT-37,170,24,10,10);
        g.setFont(font(11,true));g.setColor(FG);g.drawString(DATA.places.get("swamp").label,23,HEIGHT-21);
        g.dispose();
    }
    private static void mini(Graphics2D base,int cx,int cy,WorldPoint player){
        int r=74;
        int east=TO.getX()-player.getX(),north=TO.getY()-player.getY();
        Graphics2D g=(Graphics2D)base.create();
        g.translate(cx,cy);g.scale(.89,.89);
        ink(g,0x101215);g.fillOval(-r-5,-r-5,2*r+10,2*r+10);
        ink(g,0x6e716c);g.fillOval(-r-3,-r-3,2*r+6,2*r+6);
        ink(g,0x242923);g.fillOval(-r-2,-r-2,2*r+4,2*r+4);
        Graphics2D bg=(Graphics2D)g.create();
        bg.clip(new Ellipse2D.Double(-r,-r,2*r,2*r));
        bg.translate(-TX+east*4,-TY-north*4);terrain(bg);bg.dispose();
        fill(g,0x111515,-4,-4,8,8);fill(g,0xffffff,-3,-3,6,6);
        Pin.mini(g,0,0,new Pin.Projection(east,north,4,0),GOLD);
        g.dispose();
        String label=player.distanceTo(TO)+" tiles away";
        base.setFont(font(12,true));base.setColor(FG);
        base.drawString(label,cx-base.getFontMetrics().stringWidth(label)/2,cy+88);
    }
    static void make(IronmanToMaxPanel panel) throws Exception{
        BufferedImage board=canvas(WIDTH+W+66,H+48);
        Graphics2D g=context(board);
        world(g,24,24);
        int y=24+HEIGHT+16;
        frame(g,24,y,WIDTH,H-HEIGHT-16);
        g.setColor(BG);g.fillRoundRect(24,y,WIDTH,H-HEIGHT-16,20,20);
        g.setFont(font(12,true));g.setColor(MUTED);g.drawString("Minimap",40,y+23);
        mini(g,24+WIDTH/4,y+104,FROM);
        mini(g,24+3*WIDTH/4,y+104,new WorldPoint(TO.getX()+4,TO.getY()+6,0));
        new Glyph("right",MUTED,19).paintIcon(null,g,24+WIDTH/2-9,y+94);
        drawPanel(g,panel,24+WIDTH+18,24);
        g.dispose();save("Ironman-to-Max-Map",board);
    }
}
