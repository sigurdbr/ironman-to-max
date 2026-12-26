package com.ironmantomax;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.image.BufferedImage;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.Tile;
import net.runelite.api.TileItem;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;
import net.runelite.client.ui.overlay.worldmap.WorldMapPoint;
import net.runelite.client.ui.overlay.worldmap.WorldMapPointManager;

/** One plugin-owned map marker. All scene lookups run on game ticks, never on Swing. */
final class RouteMap extends Overlay {
    private final Client client;
    private final WorldMapPointManager manager;
    private final BufferedImage icon=IronmanToMaxPanel.icon();
    private WorldMapPoint pin;
    private Target current;
    private WorldPoint local;
    private String caption;
    private boolean showScene;
    RouteMap(Client client,WorldMapPointManager manager) {
        this.client=client; this.manager=manager;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.UNDER_WIDGETS);
    }
    void select(Target t) {
        if(t==current || t!=null && t.same(current)) return;
        if(pin!=null) manager.remove(pin);
        pin=null; current=t; local=null; caption=null;
        if(t==null) return;
        pin=new WorldMapPoint(t.place.point,icon);
        pin.setTooltip("Ironman to Max · "+t.title+"<br>"+t.place.description()+"<br>"+t.place.coordinates());
        pin.setName("Ironman to Max · "+t.title);
        pin.setSnapToEdge(true);
        pin.setJumpOnClick(true);
        pin.setTarget(t.place.point);
        manager.add(pin);
    }
    boolean focus() {
        if(current==null) return false;
        Widget w=client.getWidget(InterfaceID.Worldmap.MAP_DISPLAY);
        if(w==null || w.isHidden() || client.getWorldMap()==null) return false;
        if(client.getWorldMap().getWorldMapData()==null || !client.getWorldMap().getWorldMapData()
            .surfaceContainsPosition(current.place.point.getX(),current.place.point.getY())) return false;
        client.getWorldMap().setWorldMapPositionTarget(current.place.point);
        return true;
    }
    void refresh(boolean enabled) {
        showScene=enabled;
        local=null;
        if(current==null || !enabled) return;
        WorldView world=client.getTopLevelWorldView();
        if(world==null || world.isInstance()) return;
        Guide.Place p=current.place;
        if(world.getPlane()!=p.point.getPlane()) return;
        LocalPoint anchor=LocalPoint.fromWorld(world,p.point);
        if(anchor==null) return;
        local=p.point;
        caption=p.kind+" · "+current.title;
        if(!p.npc.isEmpty()) {
            int best=15;
            for(NPC npc:world.npcs()) {
                if(npc==null || !p.npc.equalsIgnoreCase(npc.getName())) continue;
                WorldPoint at=npc.getWorldLocation();
                int d=p.point.distanceTo(at);
                if(d<best) { best=d; local=at; caption=p.npc; }
            }
        }
        // Prefer a locally visible spawn. Never infer that a spawn is available from the map.
        if(current.need!=null && p.npc.isEmpty() && !p.kind.equals("Entrance")) {
            WorldPoint item=find(world,anchor,current.need.gear.ids);
            if(item!=null) { local=item; caption=current.title+" · on the ground"; }
            else if(p.kind.equals("Spawn")) caption="Pickup · "+current.title;
        }
    }
    private WorldPoint find(WorldView world,LocalPoint anchor,int[] ids) {
        Tile[][] tiles=world.getScene().getTiles()[world.getPlane()];
        int x=anchor.getSceneX(), y=anchor.getSceneY(), best=5;
        WorldPoint nearest=null;
        for(int i=Math.max(0,x-4);i<=x+4 && i<tiles.length;i++) {
            for(int j=Math.max(0,y-4);j<=y+4 && j<tiles[i].length;j++) {
                Tile tile=tiles[i][j];
                int delta=Math.max(Math.abs(x-i),Math.abs(y-j));
                if(tile==null || delta>=best) continue;
                List<TileItem> found=tile.getGroundItems();
                if(found!=null) for(TileItem item:found) for(int id:ids) {
                    if(item.getId()==id) { nearest=tile.getWorldLocation(); best=delta; }
                }
            }
        }
        return nearest;
    }
    @Override public Dimension render(Graphics2D graphics) {
        if(!showScene || current==null || local==null) return null;
        WorldView world=client.getTopLevelWorldView();
        if(world==null || world.isInstance() || world.getPlane()!=local.getPlane()) return null;
        LocalPoint loc=LocalPoint.fromWorld(world,local);
        if(loc==null) return null;
        Color color=current.place.dangerous()?IronmanToMaxPanel.RED:IronmanToMaxPanel.GOLD;
        Polygon tile=Perspective.getCanvasTilePoly(client,loc);
        if(tile!=null) {
            OverlayUtil.renderPolygon(graphics,tile,color);
            Point pos=Perspective.getCanvasTextLocation(client,graphics,loc,caption,55);
            if(pos!=null) OverlayUtil.renderTextLocation(graphics,pos,caption,color);
        }
        Point mini=Perspective.localToMinimap(client,loc);
        if(mini!=null) OverlayUtil.renderMinimapLocation(graphics,mini,color);
        return null;
    }
}
