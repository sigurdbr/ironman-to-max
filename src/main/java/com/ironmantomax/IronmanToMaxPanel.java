package com.ironmantomax;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.LinkBrowser;
import static com.ironmantomax.Guide.fmt;
import static com.ironmantomax.Surface.*;
import com.ironmantomax.Surface.Action;

/** Single priority per view. Only immutable game snapshots cross onto Swing. */
final class IronmanToMaxPanel extends PluginPanel {
    interface Command { void apply(int session,int step,int target); }
    static final Color BG=new Color(0x171a20), TILE=new Color(0x242932), LINE=new Color(0x303640),
        FG=new Color(0xf5f6f8), MUTED=new Color(0xaab4c1), GOLD=new Color(0xffc567),
        GREEN=new Color(0x77dfb3), BLUE=new Color(0x8ecaff), RED=new Color(0xffab95);
    private static final int W=198, INSIDE=174;
    private final Guide data;
    private final Command command;
    private final JPanel root=column(BG,14), header=column(BG,0), filter=column(BG,14);
    private final JScrollPane scroll=new JScrollPane(root);
    private final Action[] tabs=new Action[3];
    private final Action bank=mini("bank","Bank",MUTED,()->toggle("bank"));
    private final JTextField search=new JTextField();
    private final JCheckBox pending=new JCheckBox("Unfinished only");
    private final javax.swing.Timer debounce=new javax.swing.Timer(350,e->exact());
    private final Set<String> open=new HashSet<>();
    private final Map<Skill,Integer> plans=new EnumMap<>(Skill.class);
    private final JLabel bearing=label("",GOLD,12,true);
    private View view=View.EMPTY;
    private String latest="";
    private int tab,page,limit=14;
    private Skill skill;
    private Guide.Gear found;
    private boolean internal, browsing;
    static BufferedImage icon(){return Glyph.logo();}

    IronmanToMaxPanel(Guide guide,Command command) {
        super(false);this.data=guide;this.command=command;
        setLayout(new BorderLayout());setBackground(BG);
        JPanel brand=row(47);brand.setBorder(new EmptyBorder(4,14,0,9));
        JLabel title=label("Ironman to Max",FG,14,true);
        title.setIcon(new Glyph("brand",GOLD,22));title.setIconTextGap(8);
        brand.add(title,BorderLayout.CENTER);brand.add(bank,BorderLayout.EAST);header.add(brand);
        JPanel nav=new JPanel(new GridLayout(1,3,2,0));nav.setOpaque(false);height(nav,37);
        nav.setBorder(new EmptyBorder(0,6,0,6));
        String[] names={"Route","Items","Skills"};
        for(int i=0;i<3;i++){
            int n=i;
            tabs[i]=button(names[n],"",MUTED,null,37,()->select(n));
            tabs[i].tab=true;nav.add(tabs[i]);
        }
        header.add(nav);line(header);
        debounce.setRepeats(false);
        search.setToolTipText("Find an item, ID, quest, step, shop or monster");
        search.setBackground(TILE);search.setForeground(FG);search.setCaretColor(GOLD);
        search.putClientProperty("JTextField.placeholderText","Item, quest or step");
        search.setBorder(new EmptyBorder(0,1,0,0));search.setFont(font(13,false));
        search.getDocument().addDocumentListener(new DocumentListener() {
            private void changed() {
                if(internal || tab!=1) return;
                found=null;limit=14;open.clear();render(true);debounce.restart();
            }
            public void insertUpdate(DocumentEvent e){changed();}
            public void removeUpdate(DocumentEvent e){changed();}
            public void changedUpdate(DocumentEvent e){changed();}
        });
        search.addActionListener(e->{debounce.stop();submit();});
        JPanel field=box(TILE,8);field.setLayout(new BorderLayout(7,0));
        field.setBorder(new EmptyBorder(0,10,0,4));height(field,36);
        field.add(glyph("search",MUTED,16),BorderLayout.WEST);field.add(search,BorderLayout.CENTER);
        field.add(mini("clear","Clear search",MUTED,()->{ search.setText("");search.requestFocusInWindow(); }),BorderLayout.EAST);
        gap(filter,14);filter.add(field);filter.setVisible(false);header.add(filter);
        pending.setOpaque(false);pending.setForeground(MUTED);pending.setFont(font(12,false));pending.setFocusPainted(false);
        height(pending,26);pending.addActionListener(e->render(true));
        add(header,BorderLayout.NORTH);
        scroll.setBorder(null);scroll.getViewport().setBackground(BG);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(21);add(scroll,BorderLayout.CENTER);
        updateView(View.EMPTY);
    }
    private void go(int code){
        if(view.session==0)return;
        command.apply(view.session,view.progress.step(),code);
        if(tab!=0 && (code>0 && code<=Guide.LAST || code==Target.FIRST))select(0);
    }
    void select(int n){
        debounce.stop();tab=n;browsing=false;page=0;skill=null;open.clear();filter.setVisible(n==1);render(true);
        if(n==1) {search.requestFocusInWindow();search.selectAll();}
    }
    void updateView(View v){
        boolean session=v.session!=view.session;
        boolean move=session || v.progress.step()!=view.progress.step();
        if(move) {open.clear();debounce.stop();}
        if(session){
            browsing=false;pending.setSelected(false);plans.clear();found=null;
            internal=true;search.setText("");internal=false;
        }
        view=v;latest=v.bearing;render(move);
    }
    void updateBearing(int session,Target target,String text){
        if(session==view.session && view.target==target) {latest=text;direction();}
    }
    private void toggle(String name){
        if(!open.add(name))open.remove(name);
        render(false);
    }
    private boolean drawer(String key,String title,String icon){
        line(root);boolean yes=open.contains(key);
        root.add(fold(title,icon,yes,()->toggle(key)));return yes;
    }
    private void para(JPanel box,String text,Color c){
        text(box,text,c,12,false,box==root?W:INSIDE);gap(box,7);
    }
    private void small(String s){
        text(root,s,MUTED,11,true,W);gap(root,8);
    }
    private Action link(String article,String caption){
        return button(caption,"",BLUE,TILE,31,()->LinkBrowser.browse(Guide.wiki(article)));
    }
    private void render(boolean reset){
        int old=scroll.getVerticalScrollBar().getValue();
        for(int i=0;i<tabs.length;i++){
            tabs[i].active=i==tab;tabs[i].setForeground(tab==i?GOLD:MUTED);
        }
        boolean unknown=view.stock.state==Stock.Bank.UNKNOWN;
        boolean live=view.stock.state==Stock.Bank.OPEN;
        String status=view.session==0?"Log in to check your bank":unknown?"Open your bank to check items":
            live?"Bank open":"Bank checked at "+view.stock.time;
        bank.setIcon(new Glyph("bank",unknown?MUTED:live?GREEN:BLUE,18));bank.setToolTipText(status);
        root.removeAll();gap(root,14);
        if(open.contains("bank")){
            para(root,status,live?GREEN:MUTED);
            if(!unknown)para(root,live?"Checking available items.":"Counts are from your last bank visit.",MUTED);
            line(root);gap(root,10);
        }
        if(tab==0)route();
        else if(tab==1)find();
        else if(page==0)skills();
        else methods();
        gap(root,14);root.revalidate();root.repaint();revalidate();repaint();
        SwingUtilities.invokeLater(()->scroll.getVerticalScrollBar().setValue(reset?0:old));
    }
    private void direction(){
        bearing.setText(latest.isEmpty()?"Pinned on map":latest);
        String[] names={"north","northeast","east","southeast","south","southwest","west","northwest"};
        String glyph="pin";
        for(int i=0;i<names.length;i++)if(latest.endsWith(" "+names[i]))glyph="arrow"+i;
        bearing.setIcon(new Glyph(glyph,GOLD,15));bearing.setIconTextGap(6);
    }
    private void destination(JPanel tile,Target t){
        boolean danger=t.place.dangerous();
        if(danger) text(tile,"Wilderness · PvP risk",RED,12,true,INSIDE);
        text(tile,t.place.label,FG,13,true,INSIDE);gap(tile,5);
        direction();height(bearing,20);tile.add(bearing);gap(tile,12);
        JPanel actions=row(32);
        Action focus=button("Center map","center",BG,danger?RED:GOLD,32,()->go(Target.FOCUS));
        focus.setToolTipText("Center the open world map · "+t.place.coordinates());
        actions.add(focus,BorderLayout.CENTER);
        Action clear=mini("clear","Remove pin",MUTED,()->go(Target.CLEAR));
        actions.add(clear,BorderLayout.EAST);tile.add(actions);
    }
    private void route(){
        int no=view.progress.step();Guide.Step step=data.at(no);
        boolean done=view.progress.has(no),online=view.session!=0;
        JPanel stepBar=row(26);
        Action count=button("Step "+no+" of "+Guide.LAST,"",MUTED,null,26,this::browse);
        count.setHorizontalAlignment(SwingConstants.LEFT);
        count.setToolTipText(view.progress.count()+" complete · "+view.progress.verified()+" verified");
        stepBar.add(count,BorderLayout.CENTER);
        JPanel arrows=new JPanel(new GridLayout(1,2,3,0));arrows.setOpaque(false);
        Action left=mini("left","Previous step",FG,()->go(no-1)),right=mini("right","Next step",FG,()->go(no+1));
        left.setEnabled(no>1 && online);right.setEnabled(no<Guide.LAST && online);
        arrows.add(left);arrows.add(right);stepBar.add(arrows,BorderLayout.EAST);
        root.add(stepBar);gap(root,4);
        text(root,step.title,FG,18,true,W);gap(root,13);
        Stock.Check first=null;
        for(Guide.Pack pack:step.packs){
            if(complete(pack))continue;
            for(Guide.Need n:pack.list)if(!n.optional){
                Stock.Check check=view.stock.check(n);
                if(first==null && check.status!=Stock.Status.HELD)first=check;
            }
        }
        Target t=view.target;
        if(t!=null && t.need!=null && !done && !t.manual)first=view.stock.check(t.need);
        if(!online)para(root,"Log in to track your progress.",MUTED);
        else if(done)para(root,view.progress.auto(no)?"Verified in game":"Marked complete",GREEN);
        else if(first!=null && !(no==5 && t!=null && t.source==null && t.place.key.equals("veosend"))){
            Stock.Check r=first;
            JPanel hero=card();
            String action=status(r);
            switch(r.status){
                case BANK:action="Withdraw "+fmt(r.take)+" · "+(r.state==Stock.Bank.OPEN?fmt(r.stored)+" in bank":"Last checked "+view.stock.time);break;
                case NOTE:action="Unnote at a bank";break;
                case UNKNOWN:action="Open bank to check";break;
                case MISSING:action=r.missing==1 ? status(r):fmt(r.missing)+" missing";break;
                default:break;
            }
            String title=r.need.gear.label;
            if(r.need.qty==1 && title.length()<=7 && !title.endsWith("s") && !Set.of(
                "Clay","Cheese","Silk","Vodka","Coal","Bread","Thread","Garlic","Spice","Red dye","Bark","Wool","Leather").contains(title)){
                String what=("aeiou".indexOf(Character.toLowerCase(title.charAt(0)))>=0?"an ":"a ")+title.toLowerCase(Locale.ROOT);
                if(r.status==Stock.Status.BANK){
                    title="Withdraw "+what;
                    action=r.state==Stock.Bank.OPEN?fmt(r.stored)+" in bank":"Last seen in bank";
                } else if(r.status==Stock.Status.MISSING)title="Get "+what;
            }
            hero.add(itemRow(r.need.gear,title,action,ink(r),()->inspect(r.need.gear)));
            if(t!=null && t.source!=null && t.source.gear==r.need.gear){
                gap(hero,10);line(hero);gap(hero,11);destination(hero,t);t=null;
            }
            root.add(hero);gap(root,14);
            if(no==5 && view.clue!=null && view.clue.place.kind.equals("Dig") && r.status==Stock.Status.BANK){
                small("NEXT  ·  "+view.clue.title.toUpperCase(Locale.ROOT));
                para(root,view.clue.place.label,FG);
            }
        } else if(t==null || t.source!=null) {
            String instruction=step.body.split("(?<=[.!?]) +",2)[0];
            para(root,instruction,FG);
        }
        if(t!=null){
            JPanel tile=card();
            text(tile,t.source==null?t.title:"Pinned · "+t.title,GOLD,12,true,INSIDE);gap(tile,7);
            destination(tile,t);root.add(tile);gap(root,14);
        } else if(view.paused){
            root.add(button("Resume map pins","pin",GOLD,TILE,33,()->go(Target.RESUME)));gap(root,10);
        }
        if(no==Guide.LAST)para(root,"Total level  "+fmt(view.total())+" / 2,376",GOLD);
        gap(root,6);
        if(drawer("guide","Step guide","book")){
            para(root,step.body,FG);
            for(Checks.Result r:view.results)para(root,(r.met?"✓  ":"•  ")+r.label,r.met?GREEN:MUTED);
            if(view.clue!=null && (view.target==null || view.target.source!=null)){
                root.add(button("Pin quest location","pin",BLUE,TILE,31,()->go(Target.CLUE)));gap(root,5);
            }
            root.add(link(step.wiki,"OSRS Wiki"));gap(root,10);
        }
        if(drawer("pack","Packing list","bag")){
            int i=0;
            for(Guide.Pack pack:step.packs){
                String key="done"+i++;
                if(complete(pack)){
                    root.add(fold("Completed group","check",open.contains(key),()->toggle(key)));
                    if(!open.contains(key))continue;
                }
                small(pack.name);
                boolean opt=false;
                for(Guide.Need n:pack.list){
                    if(n.optional && !opt){gap(root,5);small("Optional");opt=true;}
                    supply(n);
                }
                if(pack.list.isEmpty())para(root,"No items listed",MUTED);
                gap(root,8);
            }
            if(online)root.add(button("Send tip to local chat","",MUTED,TILE,30,()->go(-1)));
            gap(root,10);
        }
        if(no<Guide.LAST && drawer("soon","Up next","route")){
            para(root,step.tip,MUTED);
            for(int j=no+1;j<=Math.min(no+5,Guide.LAST);j++){
                if(view.progress.has(j))continue;
                Guide.Step future=data.at(j);
                stepLink(future);
                for(Guide.Pack pack:future.packs)if(!complete(pack))for(Guide.Need n:pack.list)if(!n.optional)supply(n);
                gap(root,7);
            }
        }
        line(root);
        if(online) {
            gap(root,10);
            if(!view.progress.auto(no))root.add(button(done?"Undo manual mark":"Mark complete","check",MUTED,null,31,()->go(0)));
            if(view.progress.count()<Guide.LAST && (done || no>view.progress.count()+1))
                root.add(button("First unfinished step","route",BLUE,null,31,()->go(Target.FIRST)));
        }
    }
    private boolean complete(Guide.Pack p){return p.quest!=null && view.quests.get(p.quest)==QuestState.FINISHED;}
    private String status(Stock.Check r){
        switch(r.status){
            case HELD:return r.worn>0 && r.inventory==0?"Equipped":"On hand · "+fmt(r.inventory+r.worn);
            case BANK:return (r.state==Stock.Bank.OPEN?"In bank":"Last in bank")+" · "+fmt(r.stored);
            case NOTE:return "Noted · "+fmt(r.notes);
            case MISSING:return r.state==Stock.Bank.LAST_SEEN?"Missing at last check":"Missing";
            default:return "Bank unchecked";
        }
    }
    private Color ink(Stock.Check r){
        switch(r.status){
            case HELD:return GREEN;
            case BANK:return BLUE;
            case MISSING:return RED;
            default:return GOLD;
        }
    }
    private Action itemRow(Guide.Gear gear,String title,String info,Color c,Runnable click){
        Action item=new Action("","",FG,null,46,13,true,click).tail("right",MUTED);
        item.setLayout(new BorderLayout(9,0));
        item.add(glyph(gear.key.equals("spade")?"spade":"bag",MUTED,27),BorderLayout.WEST);
        JPanel detail=column(new Color(0,0,0,0),0);
        int w=126;
        detail.add(Box.createVerticalGlue());
        text(detail,title,FG,13,true,w);gap(detail,3);
        text(detail,info,c,11.5f,false,w);
        detail.add(Box.createVerticalGlue());
        height(item,Math.max(46,detail.getPreferredSize().height+8));
        item.add(detail,BorderLayout.CENTER);
        item.getAccessibleContext().setAccessibleName(title+" "+info);
        item.setToolTipText(title+" · "+info);return item;
    }
    private void supply(Guide.Need n){
        Stock.Check r=view.stock.check(n);
        Action row=itemRow(n.gear,n.gear.label+(n.qty==1?"":" × "+fmt(n.qty)),status(r),ink(r),()->inspect(n.gear));
        row.setToolTipText(r.message());root.add(row);
    }
    private void submit(){
        String q=Guide.folded(search.getText());Guide.Gear match=data.exact(q);
        if(match!=null){inspect(match);return;}
        if(q.matches("[0-9]{1,3}")){
            int n=Integer.parseInt(q);
            if(n>=1 && n<=Guide.LAST){go(n);return;}
        }
        if(!q.isBlank()) {
            List<Guide.Gear> results=new ArrayList<>();
            for(Guide.Gear g:data.catalog.values())if(g.matches(q))results.add(g);
            if(results.size()==1)inspect(results.get(0));
        }
    }
    private void exact(){
        if(tab!=1)return;
        Guide.Gear match=data.exact(search.getText());
        if(match!=null)inspect(match);
    }
    void inspect(Guide.Gear gear){
        debounce.stop();
        if(tab!=1)select(1);
        found=gear;open.clear();
        if(!search.getText().equals(gear.label)){
            internal=true;search.setText(gear.label);internal=false;
        }
        render(true);
        if(view.session!=0 && !gear.sources.isEmpty() &&
            (view.target==null || view.target.source==null || view.target.source.gear!=gear))
            go(Target.FIND+gear.sources.get(0).index);
    }
    private void stepLink(Guide.Step s){
        Action b=new Action(s.no+"   "+s.title,"",view.progress.has(s.no)?GREEN:FG,null,32,12,false,
            ()->{if(view.session==0)toggle("step"+s.no);else go(s.no);}).tail("right",MUTED);
        b.setToolTipText(s.title);root.add(b);
        if(open.contains("step"+s.no)){para(root,s.body,FG);root.add(link(s.wiki,"OSRS Wiki"));}
    }
    private void browse(){
        if(tab!=1)select(1);
        internal=true;search.setText("");internal=false;
        found=null;browsing=true;limit=14;render(true);
    }
    private void find(){
        if(found!=null){detail(found);return;}
        String q=Guide.folded(search.getText());int count=0;
        if(q.isEmpty() && !browsing){
            Set<Guide.Gear> seen=new HashSet<>();
            if(view.target!=null && view.target.need!=null){
                small("PINNED");supply(view.target.need);gap(root,10);
                seen.add(view.target.need.gear);
            }
            Guide.Step step=data.at(view.progress.step());
            boolean any=false;
            for(Guide.Pack pack:step.packs)if(!complete(pack))for(Guide.Need n:pack.list)if(!n.optional && seen.add(n.gear)){
                if(!any)small("STEP "+step.no+"  ·  REQUIRED");
                supply(n);any=true;
            }
            if(seen.isEmpty())para(root,"Search by item name, ID, shop or monster.",MUTED);
            gap(root,8);line(root);
            root.add(new Action("Browse route","route",FG,null,40,12,false,this::browse).tail("right",MUTED));
            return;
        }
        root.add(pending);gap(root,6);
        if(q.isEmpty()){
            if(view.target!=null && view.target.need!=null){
                small("PINNED");supply(view.target.need);gap(root,12);
            }
            small("ROUTE STEPS");
        } else {
            for(Guide.Gear gear:data.catalog.values()){
                if(!gear.matches(q))continue;
                Guide.Need n=Target.needed(gear,data.at(view.progress.step()),view.quests);
                Stock.Status state=view.stock.check(n).status;
                if(pending.isSelected() && state!=Stock.Status.MISSING && state!=Stock.Status.UNKNOWN)continue;
                if(++count<=limit)supply(n);
            }
        }
        for(Guide.Step s:data.steps){
            if(!s.matches(q) || pending.isSelected() && view.progress.has(s.no))continue;
            if(++count<=limit)stepLink(s);
        }
        if(count>limit)root.add(button("Show more","down",MUTED,TILE,32,()->{limit+=14;render(false);}));
        if(count==0) {
            para(root,"No matches in the guide.",MUTED);
            if(!q.isEmpty() && q.length()<=90)root.add(link("Special:Search/"+search.getText().trim(),"Search OSRS Wiki"));
        }
    }
    private static String sourceName(Guide.Source s) {
        if(s.kind.equals("Monster"))return s.article.equals(s.gear.wiki)?s.place.label:s.article;
        if(s.kind.equals("Shop") && !s.place.npc.isBlank())return s.place.npc;
        return s.place.label;
    }
    private void sourceRow(Guide.Source s,boolean select){
        boolean risk=s.place.dangerous();
        String icon=s.kind.equals("Monster")?"combat":s.kind.equals("Shop")?"shop":"pin";
        String label=risk?"Wilderness · PvP":sourceName(s);
        if(s.kind.equals("Shop")){
            java.util.regex.Matcher cost=java.util.regex.Pattern.compile("(?i)for ([0-9,]+ gp)\\b").matcher(s.text);
            if(cost.find())label+="  ·  "+cost.group(1);
        }
        if(s.place.key.equals("tarnnpc"))label+=" (inside)";
        Action action=new Action(label,icon,risk?RED:FG,null,36,12,false,
            ()->{ if(select)go(Target.PIN+s.index);else toggle("source"+s.index); }).tail(select?"pin":"down",risk?RED:MUTED);
        action.setToolTipText(s.kind+" · "+s.place.label+" · "+s.text);root.add(action);
        if(open.contains("source"+s.index)){para(root,s.text,FG);para(root,s.place.description(),MUTED);}
    }
    private void detail(Guide.Gear gear){
        Guide.Need need=Target.needed(gear,data.at(view.progress.step()),view.quests);
        Stock.Check r=view.stock.check(need);
        Target t=view.target;
        Guide.Source chosen=t!=null && t.source!=null && t.source.gear==gear?t.source:null;
        boolean select=view.session>0 && (r.status==Stock.Status.MISSING || r.status==Stock.Status.UNKNOWN);
        JPanel state=row(22);
        String amount=r.status==Stock.Status.MISSING?"Missing "+fmt(r.missing):status(r);
        state.add(label(amount,ink(r),12,true),BorderLayout.WEST);
        if(r.state==Stock.Bank.LAST_SEEN || r.state==Stock.Bank.OPEN) {
            JLabel check=label(r.state==Stock.Bank.OPEN?"Bank open":"Checked "+view.stock.time,MUTED,11,false);
            state.add(check,BorderLayout.EAST);
        }
        root.add(state);gap(root,10);
        if(chosen!=null){
            JPanel tile=card();
            JLabel pin=label("Pinned  ·  "+chosen.kind,GOLD,11,true);
            pin.setIcon(new Glyph("pin",GOLD,14));pin.setIconTextGap(5);height(pin,17);
            tile.add(pin);gap(tile,8);destination(tile,t);root.add(tile);gap(root,10);
        } else if(!r.details().isEmpty())para(root,r.details(),BLUE);
        else if(!select && view.session==0)para(root,"Log in to pin an item.",MUTED);
        else if(r.status==Stock.Status.UNKNOWN)para(root,"Open your bank to check.",MUTED);
        List<Guide.Source> other=new ArrayList<>(gear.sources);other.remove(chosen);
        if(!other.isEmpty()){
            line(root);gap(root,13);small(chosen==null?"SOURCES":"OTHER SOURCES");
            int i=0;
            for(Guide.Source alt:other){
                if(++i>2 && !open.contains("more"))continue;
                sourceRow(alt,select);
            }
            if(other.size()>2)root.add(new Action(open.contains("more")?"Fewer sources":"+"+(other.size()-2)+" more sources",
                "",MUTED,null,30,11.5f,false,()->toggle("more")).tail(open.contains("more")?"up":"down",MUTED));
            gap(root,7);
        }
        if(drawer("item","Item details","book")){
            if(chosen!=null) {
                para(root,chosen.text,FG);para(root,chosen.place.coordinates(),MUTED);
                if(!chosen.article.equals(gear.wiki)) {root.add(link(chosen.article,"Source guide"));gap(root,5);}
            } else para(root,r.message(),FG);
            if(!r.details().isEmpty())para(root,r.details(),MUTED);
            root.add(link(gear.wiki,"OSRS Wiki"));gap(root,9);
            for(Guide.Step s:data.uses.getOrDefault(gear.key,List.of()))stepLink(s);
        }
    }
    private int rate(Skill s){return plans.getOrDefault(s,view.rates.getOrDefault(s,Pace.PLAN));}
    private boolean sessionRate(Skill s){return view.rates.containsKey(s) && !plans.containsKey(s);}
    private void skills(){
        JPanel h=row(30);
        h.add(label("Total level",MUTED,12,false),BorderLayout.WEST);
        h.add(label(view.session==0?"–":fmt(view.total())+" / 2,376",FG,14,true),BorderLayout.EAST);
        root.add(h);gap(root,5);meter(root,view.total()/2376.0,GOLD,5);gap(root,14);
        List<Skill> order=new ArrayList<>(Arrays.asList(Skill.values()));
        order.sort(Comparator.comparing(s->!sessionRate(s)));
        for(Skill s:order){
            int lv=view.levels.getOrDefault(s,0);
            boolean done=lv==99;
            String eta=(sessionRate(s) || plans.containsKey(s) || done) && view.xp.getOrDefault(s,-1)>=0?
                Pace.duration(view.remaining(s),rate(s)):"";
            Action b=new Action("","",FG,null,37,12,false,()->article(Guide.chapter(s),s));
            b.setLayout(new BorderLayout(4,0));
            b.add(width(label(lv==0?"–":""+lv,done?GREEN:GOLD,12,true),21,24),BorderLayout.WEST);
            b.add(label(s.getName(),FG,12,false),BorderLayout.CENTER);
            b.add(eta.isEmpty()?glyph("right",MUTED,15):label(eta,done?GREEN:sessionRate(s)?BLUE:MUTED,11,false),BorderLayout.EAST);
            b.setToolTipText(s.getName()+" · "+(sessionRate(s)?"Session":"Plan")+" · "+fmt(rate(s))+" XP/h");
            b.getAccessibleContext().setAccessibleName(s.getName()+" "+lv+" "+eta);root.add(b);line(root);
        }
        gap(root,8);
        root.add(button("Slayer tasks","",FG,TILE,32,()->article(22,null)));
        gap(root,6);root.add(button("Money and priorities","",FG,TILE,32,()->article(41,null)));
        gap(root,6);root.add(button("Visit Mac for your cape","",GOLD,TILE,32,()->go(102)));
    }
    void article(int number,Skill selected){
        tab=2;page=number;skill=selected;filter.setVisible(false);open.clear();render(true);
    }
    private void editRate(){
        Skill value=skill;
        int session=view.session;
        Object[] choices={"Use plan","Use session","Cancel"};
        JTextField field=new JTextField(String.valueOf(rate(value)),10);
        int choice=JOptionPane.showOptionDialog(this,new Object[]{"Planned XP per hour",field},
            value.getName(),JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,choices,choices[0]);
        if(view.session!=session || skill!=value)return;
        if(choice==0) {
            String input=field.getText().replace(",","").replace(" ","");
            if(!input.matches("[1-9][0-9]{0,8}")){JOptionPane.showMessageDialog(this,"Enter 1 to 99,999,999 XP per hour.");return;}
            plans.put(value,Integer.parseInt(input));
        } else if(choice==1) plans.remove(value);
        render(false);
    }
    private void stat(JPanel p,String title,String value){
        JPanel row=row(26);
        row.add(label(title,MUTED,12,false),BorderLayout.WEST);
        row.add(label(value,FG,12,true),BorderLayout.EAST);p.add(row);
    }
    private void methods(){
        Action back=new Action("All skills","left",MUTED,null,26,12,false,()->select(2));
        back.setHorizontalAlignment(SwingConstants.LEFT);root.add(back);gap(root,10);
        List<Guide.Article> articles=data.chapters.get(page);
        if(skill!=null){
            int lv=view.levels.getOrDefault(skill,0);
            JPanel name=row(32);
            JLabel title=label(skill.getName(),FG,18,true);
            title.setIcon(new Glyph(skill==Skill.FISHING?"fish":"stats",GOLD,25));title.setIconTextGap(8);
            name.add(title,BorderLayout.CENTER);
            if(lv>0)name.add(label("Lvl "+lv,MUTED,13,true),BorderLayout.EAST);
            root.add(name);gap(root,14);
            int xp=view.xp.getOrDefault(skill,-1);
            if(xp>=0 && view.session!=0){
                long left=view.remaining(skill);boolean max=left==0;
                JPanel tile=card();
                text(tile,max?"LEVEL 99":"TIME TO 99",MUTED,11,true,INSIDE);gap(tile,2);
                text(tile,Pace.duration(left,rate(skill)),max?GREEN:GOLD,26,true,INSIDE);gap(tile,9);
                meter(tile,xp/(double)Guide.MAX_XP,max?GREEN:GOLD,6);gap(tile,8);
                stat(tile,"XP remaining",fmt(left));root.add(tile);gap(root,7);
                if(!max){
                    Action rate=button("","",FG,null,46,this::editRate).tail("edit",MUTED);
                    rate.setLayout(new BorderLayout(4,0));
                    String caption=sessionRate(skill)?"Session rate":"Plan rate";
                    rate.add(label(caption,MUTED,12,false),BorderLayout.WEST);
                    rate.add(label(fmt(rate(skill))+" XP/h",FG,12,true),BorderLayout.EAST);
                    rate.setToolTipText("Edit XP per hour · "+(sessionRate(skill)?"Recent XP gains":"Planning estimate"));
                    rate.getAccessibleContext().setAccessibleName(rate.getToolTipText());root.add(rate);
                    if(!sessionRate(skill) && !plans.containsKey(skill))para(root,"Using a planning rate until you train for two minutes.",MUTED);
                }
                if(drawer("xp","XP progress","stats")){
                    stat(root,"Current XP",fmt(xp));stat(root,"Level 99",fmt(Guide.MAX_XP));
                    if(!max && lv>0 && lv<99)stat(root,"To level "+(lv+1),fmt(Math.max(0,net.runelite.api.Experience.getXpForLevel(lv+1)-xp)));
                    gap(root,8);
                    para(root,"Session rate uses up to ten minutes of recent gains. Time excludes breaks and gathering supplies.",MUTED);
                }
                if(!max && data.materials.stream().anyMatch(m->m.skill==skill) && drawer("supplies","Supplies","bag")){
                    for(Guide.Material m:data.materials)if(m.skill==skill)para(root,m.name+" · "+fmt(m.units(left)),FG);
                    para(root,"Each method is estimated separately.",MUTED);
                }
            } else para(root,"Log in to estimate time to 99.",MUTED);
        } else text(root,articles.get(0).group,FG,16,true,W);
        if(skill==null || drawer("methods","Training methods","book")){
            for(Guide.Article a:articles){
                gap(root,7);text(root,a.title,GOLD,13,true,W);gap(root,5);
                para(root,a.body,FG);root.add(link(a.wiki,"OSRS Wiki"));gap(root,10);
            }
            small(articles.get(0).note);para(root,articles.get(0).tip,FG);
        }
        line(root);
    }
}
