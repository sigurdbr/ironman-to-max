package no.maxstien;

import java.awt.*;
import java.awt.event.*;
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
import static no.maxstien.Guide.fmt;

/** Swing only. No Client or ItemContainer calls are allowed on this side. */
final class MaxstienPanel extends PluginPanel {
    interface Command { void apply(int session, int step, int target); }
    private final Guide data;
    private final Command command;
    static final Color BG=new Color(0x171F23), TILE=new Color(0x243036), DARK=new Color(0x142629),
        FG=new Color(0xF6F3E7), MUTED=new Color(0xB6C9CD), GREEN=new Color(0x75D8AF),
        GOLD=new Color(0xF1BE71), BLUE=new Color(0x8ACDFF), RED=new Color(0xFFAC90),
        LINE=new Color(0x364950);
    private static final int W=191;
    private final JPanel head=column(DARK,8,9), root=column(BG,7,8);
    private final JScrollPane scroll=new JScrollPane(root);
    private final JTextField search=new JTextField();
    private final JCheckBox pending=new JCheckBox("Bare det som gjenstår");
    private final JProgressBar bar=new JProgressBar(0,Guide.LAST);
    private final JButton[] tabs=new JButton[3];
    private final JLabel counter=label("",GOLD,12,true), bankLabel=label("",MUTED,11,false);
    private final JPanel filter=column(BG,5,8);
    private View view=View.EMPTY;
    private int tab, page;
    private Skill skill;
    private int searchLimit=24;
    private boolean nextFive, showExtra=true;
    private boolean showTips, compact;
    private final JLabel bearing=label("",MUTED,11,false);
    private final Set<String> sources=new HashSet<>();
    private final Set<Integer> expanded=new HashSet<>();

    MaxstienPanel(Guide guide, Command command) {
        super(false);
        data=guide; this.command=command;
        setLayout(new BorderLayout());
        setBackground(BG);
        JPanel brand=row(DARK);
        JLabel title=label(" Maxstien",FG,16,true);
        title.setIcon(new ImageIcon(icon()));
        brand.add(title,BorderLayout.WEST); brand.add(counter,BorderLayout.EAST);
        head.add(brand);
        bar.setForeground(GOLD); bar.setBackground(LINE); bar.setBorderPainted(false);
        dim(bar,5); space(head,7); head.add(bar); space(head,9);
        JPanel nav=grid(DARK,3);
        String[] names={"Steg","Finn","Til 99"};
        for (int i=0;i<3;i++) {
            final int k=i;
            tabs[i]=button(names[i],LINE,FG,()->select(k));
            nav.add(tabs[i]);
        }
        head.add(nav); space(head,8);
        bankLabel.setAlignmentX(LEFT_ALIGNMENT);
        head.add(bankLabel);
        search.setToolTipText("Stegnummer, oppdrag, gjenstand, ID, butikk eller monster");
        search.setBackground(TILE); search.setForeground(FG); search.setCaretColor(GOLD);
        search.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),new EmptyBorder(6,6,6,6)));
        search.setFont(font(12,false)); dim(search,31);
        search.getDocument().addDocumentListener(new DocumentListener(){
            void change(){ searchLimit=24; if(tab==1) render(true); }
            public void insertUpdate(DocumentEvent e){change();}
            public void removeUpdate(DocumentEvent e){change();}
            public void changedUpdate(DocumentEvent e){change();}
        });
        search.addActionListener(e->jump());
        filter.add(label("Steg, ting, oppdrag eller monster",MUTED,11,false));space(filter,4);
        filter.add(search);
        pending.setOpaque(false); pending.setFont(font(11,false)); pending.setForeground(MUTED);
        pending.setFocusPainted(false); pending.setAlignmentX(LEFT_ALIGNMENT);
        pending.addActionListener(e->render(true));
        filter.add(pending); filter.setVisible(false);
        JPanel top=column(BG,0,0); top.add(head); top.add(filter);
        add(top,BorderLayout.NORTH);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(BG);
        add(scroll,BorderLayout.CENTER);
        updateView(View.EMPTY);
    }

    private void jump() {
        String q=search.getText().trim();
        if (q.matches("[0-9]{1,3}")) {
            int n=Integer.parseInt(q);
            if (n>=1 && n<=Guide.LAST) go(n);
        }
    }
    private void go(int n) {
        if (view.session==0) return;
        command.apply(view.session,view.progress.step(),n);
        if(((n>0 && n<=Guide.LAST) || n==Target.FIRST) && tab!=0) select(0);
    }
    void select(int n) {
        tab=n; page=0; skill=null;
        filter.setVisible(tab==1);
        render(true);
        if(tab==1) {search.requestFocusInWindow();search.selectAll();}
    }
    void updateView(View v) {
        boolean newSession=v.session!=view.session;
        boolean different=newSession || v.progress.step()!=view.progress.step();
        if(different) { expanded.clear(); sources.clear(); nextFive=false; showTips=false; }
        if(newSession) { pending.setSelected(false); }
        view=v;
        render(different);
    }
    void updateBearing(int session,Target target,String text) {
        if(view.session==session && target==view.target) bearing.setText(text);
    }
    private void navigation() {
        Target t=view.target;
        if(t==null) {
            if(view.paused) {
                root.add(button("Fortsett med kartmål",TILE,GOLD,()->go(Target.RESUME)));
                space(root,7);
            }
            return;
        }
        JPanel tile=card();
        Color c=t.place.dangerous()?RED:GOLD;
        text(tile,(t.manual?"VALGT KARTMÅL":"KARTMÅL")+"   /   "+t.place.kind.toUpperCase(Locale.ROOT),c,10,true);
        text(tile,t.title,FG,14,true);
        text(tile,t.place.label,FG,12,false);
        text(tile,t.place.coordinates(),MUTED,11,false);
        if(t.place.dangerous()) text(tile,"Wilderness · andre spillere kan angripe deg.",RED,11,true);
        bearing.setText(view.bearing);
        dim(bearing,16); tile.add(bearing); space(tile,5);
        JPanel nav=grid(TILE,2);
        nav.add(button("Sentrer",LINE,BLUE,()->go(Target.FOCUS)));
        nav.add(button("Fjern",LINE,FG,()->go(Target.CLEAR)));
        tile.add(nav);
        space(tile,4);
        text(tile,t.place.point.getY()>6400?"Velg riktig etasje eller grotte i verdenskartet."
            :"Åpne verdenskartet og trykk på kompassmerket.",MUTED,11,false);
        addCard(tile);
    }
    private void render(boolean reset) {
        int old=scroll.getVerticalScrollBar().getValue();
        counter.setText(view.session==0 ? "IRONMAN" : view.progress.count()+" / "+Guide.LAST);
        bar.setValue(view.progress.count());
        for(int i=0;i<tabs.length;i++) {
            tabs[i].setBackground(tab==i?GOLD:LINE);
            tabs[i].setForeground(tab==i?DARK:FG);
        }
        String title="Åpne banken for første sjekk";
        Color c=GOLD;
        if(view.session==0){ title="Logg inn for bank og fremgang"; c=MUTED; }
        else if(view.stock.state==Stock.Bank.OPEN){ title="Bank åpen  ·  sjekket "+view.stock.time; c=GREEN; }
        else if(view.stock.state==Stock.Bank.LAST_SEEN){ title="Bank sist sett kl. "+view.stock.time; c=BLUE; }
        bankLabel.setText(title); bankLabel.setForeground(c);
        root.removeAll();
        if(tab==0) route();
        else if(tab==1) find();
        else if(page==0) skills();
        else methods();
        root.revalidate(); root.repaint();
        revalidate(); repaint();
        SwingUtilities.invokeLater(()->scroll.getVerticalScrollBar().setValue(reset ? 0 : old));
    }

    private void firstSupply(JPanel hero,Guide.Step step) {
        Stock.Check first=null;
        for(Guide.Pack pack:step.packs) {
            if(pack.quest!=null && view.quests.get(pack.quest)==QuestState.FINISHED) continue;
            for(Guide.Need need:pack.list) {
                if(need.optional) continue;
                Stock.Check check=view.stock.check(need);
                if(first==null) first=check;
                if(check.status==Stock.Status.HELD) continue;
                Color c=check.status==Stock.Status.BANK ? BLUE:check.status==Stock.Status.MISSING ? RED:GOLD;
                text(hero,need.gear.label+" · "+check.summary(),c,12,true);
                if(check.take>0) text(hero,"Ta ut "+fmt(check.take),BLUE,11,false);
                if(check.status==Stock.Status.MISSING && !need.gear.sources.isEmpty()) {
                    if(view.target!=null && view.target.need!=null && view.target.need.gear==need.gear)
                        text(hero,view.target.place.description(),MUTED,11,false);
                }
                return;
            }
        }
        if(first!=null) text(hero,"Pakket · "+first.need.gear.label+" med deg",GREEN,11,true);
    }
    private void route() {
        int no=view.progress.step();
        Guide.Step step=data.at(no);
        boolean done=view.progress.has(no);
        boolean online=view.session>0;
        JPanel nav=grid(BG,3);
        JButton prev=button("‹ Forrige",TILE,FG,()->go(no-1)),
            next=button("Neste ›",TILE,FG,()->go(no+1));
        prev.setEnabled(online && no>1); next.setEnabled(online && no<Guide.LAST);
        nav.add(prev); nav.add(button(no+" / 102",TILE,GOLD,()->select(1))); nav.add(next);
        root.add(nav); space(root,7);
        if(online) {
            JPanel summary=row(BG);
            summary.add(label(view.progress.verified()+" bekreftet  ·  "+(view.progress.count()-view.progress.verified())+" egne",MUTED,11,false),BorderLayout.WEST);
            root.add(summary); space(root,4);
            if(view.progress.count()<Guide.LAST) {
                root.add(button("Gå til første åpne steg",TILE,BLUE,()->go(Target.FIRST)));
                space(root,6);
            }
        }
        JPanel hero=card();
        String stageLabel=view.progress.auto(no)?"BEKREFTET":done?"EGET MERKE":"STEG";
        text(hero,stageLabel+"   /   "+no,GOLD,10,true);
        text(hero,step.title,FG,15,true);
        if(online) {
            if(!done) firstSupply(hero,step);
            for(Checks.Result result:view.results) {
                text(hero,(result.met?"✓  ":"○  ")+result.label,result.met?GREEN:MUTED,11,false);
            }
            if(view.progress.auto(no)) text(hero,"Målene er registrert tidligere. Beholdningen kan ha endret seg.",GREEN,11,false);
            if(view.clue!=null && (view.target==null || view.target.source!=null)) {
                text(hero,view.clue.title+" · "+view.clue.place.label,GOLD,11,true);
                hero.add(button("Vis oppdragssted",LINE,BLUE,()->go(Target.CLUE)));
                space(hero,4);
            }
        }
        if(!compact) text(hero,step.body,FG,12,false);
        JPanel links=grid(TILE,2);
        links.add(button(compact?"Vis guide":"Skjul guide",LINE,FG,()->{compact=!compact;render(false);}));
        links.add(link(step.wiki,"Wiki ↗")); hero.add(links);
        if(online && !view.progress.auto(no)) {
            space(hero,5);
            hero.add(button(done?"Angre eget merke":"Merk ferdig selv  ›",LINE,done?FG:BLUE,()->go(0)));
        } else if(!online) text(hero,"Logg inn for å følge ruten. Du kan bla i guiden under Finn.",MUTED,11,false);
        if(no==102) {
            text(hero,"Fra Burthorpe går du rundt Warriors’ Guild, vestover mot øya til Mac. Hogg treet, bryt steinen og kjøp Max cape med hood hos Mac.",GOLD,12,false);
            text(hero,"Total level  "+fmt(view.total())+" / 2 376",FG,12,true);
        }
        addCard(hero);
        navigation();
        JPanel packHead=row(BG); packHead.add(label("Pakkeliste",FG,14,true),BorderLayout.WEST);
        JButton tell=button("Si fra nå",TILE,BLUE,()->go(-1));
        tell.setPreferredSize(new Dimension(80,26)); tell.setEnabled(online);
        packHead.add(tell,BorderLayout.EAST);root.add(packHead);space(root,5);
        int idx=0;
        for(Guide.Pack pack:step.packs) {
            int index=idx++;
            boolean complete=pack.quest!=null && view.quests.get(pack.quest)==QuestState.FINISHED;
            JPanel group=card();
            text(group,pack.name,FG,12,true);
            if(pack.quest!=null) {
                QuestState state=view.quests.get(pack.quest);
                String status=complete?"Fullført  ·  ":(state==QuestState.IN_PROGRESS?"Pågår  ·  ":"");
                text(group,status+pack.quest.getName(),complete?GREEN:MUTED,11,false);
            }
            if(complete && !pack.list.isEmpty()) {
                group.add(button(expanded.contains(index)?"Skjul liste":"Vis avsluttet liste",LINE,MUTED,()->{
                    toggle(expanded,index); render(false);
                }));
            }
            if(!complete || expanded.contains(index)) {
                boolean extra=false;
                for(Guide.Need need:pack.list) {
                    if(need.optional && !showExtra) continue;
                    if(need.optional && !extra) {
                        space(group,4);text(group,"FORSLAG  /  VELG VED BEHOV",GOLD,10,true); extra=true;
                    }
                    item(group,need,false);
                }
                if(pack.list.isEmpty()) text(group,"Ingen egne varer ført opp.",MUTED,11,false);
            }
            addCard(group);
        }
        root.add(button(showExtra?"Skjul forslag":"Vis forslag",TILE,MUTED,()->{showExtra=!showExtra;render(false);}));
        space(root,5);
        if(no<Guide.LAST) {
            root.add(button(nextFive?"Skjul neste steg":"Planlegg de neste 5",TILE,BLUE,()->{nextFive=!nextFive;render(false);}));
            if(nextFive) {
                space(root,7);
                for(int n=no+1;n<=Math.min(no+5,Guide.LAST);n++) {
                    if(view.progress.has(n)) continue;
                    Guide.Step other=data.at(n);
                    JPanel p=card();
                    text(p,n+"   "+other.title,GOLD,12,true);
                    boolean any=false;
                    for(Guide.Pack pack:other.packs) for(Guide.Need req:pack.list)
                        if(!req.optional && (pack.quest==null || view.quests.get(pack.quest)!=QuestState.FINISHED)) { item(p,req,false);any=true; }
                    if(!any) text(p,"Ingen faste varer i lista.",MUTED,11,false);
                    p.add(button("Gå til "+n,LINE,FG,()->go(other.no)));
                    addCard(p);
                }
            }
            space(root,5);
        }
        root.add(button(showTips?"Skjul råd":step.note,TILE,GOLD,()->{showTips=!showTips;render(false);}));
        if(showTips) { space(root,6);JPanel p=card(); text(p,step.tip,FG,12,false); addCard(p); }
        JPanel p=card();
        text(p,"Lista gjelder hele steget, også ting du får underveis. Allerede brukte varer kan vises som manglende. Se Wiki for alle delkrav.",MUTED,11,false);
        addCard(p);
    }

    private void item(JPanel p, Guide.Need need, boolean showAlways) {
        Stock.Check r=view.stock.check(need);
        Guide.Gear g=need.gear;
        Color color;
        switch(r.status) {
            case HELD: color=GREEN; break;
            case MISSING: color=need.optional ? GOLD : RED; break;
            case BANK: color=BLUE; break;
            default: color=GOLD;
        }
        rule(p);
        text(p,g.label+"  × "+fmt(need.qty),FG,12,true);
        text(p,r.summary(),color,12,true);
        String details=r.details();
        if(!details.isBlank() && (r.status!=Stock.Status.HELD || r.notes>0 || r.stored>0)) text(p,details,MUTED,11,false);
        boolean auto=showAlways || (!need.optional && r.status==Stock.Status.MISSING);
        boolean opened=auto || sources.contains(g.key);
        if(opened) {
            for (Guide.Source m:g.sources) {
                if(g.sources.size()>1) space(p,2);
                text(p,m.kind.toUpperCase(Locale.ROOT),m.kind.equals("Monster")?GOLD:GREEN,10,true);
                text(p,m.text,FG,12,false);
                boolean active=view.target!=null && view.target.source==m;
                text(p,m.place.description()+" · "+m.place.coordinates(),m.place.dangerous()?RED:MUTED,11,false);
                if(view.session!=0 && (active || r.status==Stock.Status.UNKNOWN || r.status==Stock.Status.MISSING)) {
                    p.add(button(active?"Sentrer markør":m.place.dangerous()?"Vis i Wilderness":"Vis på kart",
                        active?GOLD:LINE,active?DARK:m.place.dangerous()?RED:BLUE,()->go(active?Target.FOCUS:Target.PIN+m.index)));
                    space(p,5);
                }
                if(!m.article.equals(g.wiki) && !m.article.startsWith(g.wiki+"#")) {
                    p.add(link(m.article, m.kind.equals("Monster")?"Se monster ↗":"Se sted / kilde ↗"));
                    space(p,4);
                }
            }
        }
        JPanel commands=grid(TILE,auto?1:2);
        if(!auto) commands.add(button(opened?"Skjul":"Finn her",LINE,FG,()->{toggle(sources,g.key);render(false);}));
        commands.add(link(g.wiki,auto?"Gjenstand og kilder ↗":"Wiki ↗"));p.add(commands);
    }
    private static <T> void toggle(Set<T> set, T key) { if(!set.add(key)) set.remove(key); }

    private void find() {
        navigation();
        String q=Guide.folded(search.getText());
        int count=0;
        if (!q.isBlank()) {
            for (Guide.Gear g:data.catalog.values()) {
                if(!g.matches(q)) continue;
                Guide.Need n=new Guide.Need(g,1,false);
                if(pending.isSelected() && view.stock.check(n).status!=Stock.Status.MISSING && view.stock.check(n).status!=Stock.Status.UNKNOWN) continue;
                if(++count>searchLimit) continue;
                JPanel card=card();
                item(card,n,true);
                List<Guide.Step> used=data.uses.getOrDefault(g.key,List.of());
                if(!used.isEmpty()) {
                    space(card,5); text(card,"BRUKES I STEG",MUTED,10,true);
                    for(int i=0;i<used.size();i+=4) {
                        JPanel row=grid(TILE,4);
                        for(int j=i;j<i+4;j++) {
                            if(j>=used.size()) {row.add(new JLabel());continue;}
                            Guide.Step r=used.get(j);
                            JButton b=button(""+r.no,LINE,FG,()->go(r.no));
                            b.setToolTipText(r.title); b.setEnabled(view.session>0); row.add(b);
                        }
                        card.add(row);space(card,3);
                    }
                }
                addCard(card);
            }
        }
        for(Guide.Step s:data.steps) {
            if(!s.matches(q) || (pending.isSelected() && view.progress.has(s.no))) continue;
            if(++count>searchLimit) continue;
            JPanel card=card();
            boolean done=view.progress.has(s.no);
            text(card,(view.progress.auto(s.no)?"BEKREFTET   ":done?"EGET MERKE   ":"STEG   ")+s.no,done?GREEN:GOLD,10,true);
            text(card,s.title,FG,13,true);
            text(card,s.wiki,MUTED,11,false);
            if(view.session==0) text(card,s.body,FG,11,false);
            JPanel nav=grid(TILE,2);
            JButton jump=button("Gå til "+s.no,LINE,FG,()->go(s.no));jump.setEnabled(view.session>0);
            nav.add(jump);nav.add(link(s.wiki,"Wiki ↗"));card.add(nav);addCard(card);
        }
        if(count>searchLimit) root.add(button("Vis flere ("+(count-searchLimit)+")",LINE,GOLD,()->{searchLimit+=24;render(false);}));
        if(count==0) {
            JPanel card=card();
            text(card,"Ingen lokale treff",FG,13,true);
            text(card,"Prøv engelsk navn, «spade», et stegnummer eller en item-ID. Søk i Wiki åpner nettleseren.",MUTED,12,false);
            if(!q.isEmpty() && q.length()<100) card.add(link("Special:Search/"+search.getText().trim(),"Søk på OSRS Wiki ↗"));
            addCard(card);
        }
    }

    private void skills() {
        JPanel hero=card();
        text(hero,"TOTAL LEVEL",GOLD,10,true);
        text(hero,view.session==0?"24 ferdigheter":fmt(view.total())+" / 2 376",FG,18,true);
        text(hero,"Trykk på en ferdighet for metoder, XP til 99 og aktuelle materialer.",MUTED,12,false);
        hero.add(button("Slayer-oppgaver",LINE,FG,()->article(22,null)));
        space(hero,4);hero.add(button("Penger og prioriteringer",LINE,FG,()->article(41,null)));
        addCard(hero);
        for(Skill s:Skill.values()) {
            int lvl=view.levels.getOrDefault(s,0);
            JButton b=button(s.getName()+"     "+(lvl>0?lvl+" / 99":"›"),TILE,lvl==99?GREEN:FG,()->article(Guide.chapter(s),s));
            b.setHorizontalAlignment(SwingConstants.LEFT); b.setBorder(new EmptyBorder(4,10,4,4));
            root.add(b);space(root,4);
        }
        root.add(button("Siste tur til Mac",LINE,GOLD,()->go(102)));
    }
    private void article(int page,Skill skill) {
        this.page=page;this.skill=skill;render(true);
    }
    private void methods() {
        root.add(button("‹ Alle ferdigheter",LINE,FG,()->select(2)));space(root,7);
        List<Guide.Article> articles=data.chapters.get(page);
        JPanel hero=card();
        text(hero,"GUIDEN    /    SIDE "+page,GOLD,10,true);
        text(hero,articles.get(0).group,FG,15,true);
        if(skill!=null && view.session>0) {
            long xp=view.remaining(skill);
            text(hero,skill.getName()+"   "+view.levels.getOrDefault(skill,0)+" / 99",GREEN,13,true);
            text(hero,fmt(xp)+" XP igjen",FG,12,true);
            if(xp>0) {
                text(hero,"Ved 50 000 XP/t blir det "+String.format(Locale.ROOT,"%.1f",xp/50000.0).replace('.',',')+" timer.",MUTED,11,false);
                for(Guide.Material m:data.materials) {
                    if(m.skill==skill) text(hero,m.name+"   "+fmt(m.units(xp)),BLUE,11,false);
                }
                if(data.materials.stream().anyMatch(m->m.skill==skill))
                    text(hero,"Hver linje er et eget anslag til 99 med én metode. Ressurstid og eventuelle tap kommer i tillegg.",MUTED,11,false);
            }
        }
        addCard(hero);
        for(Guide.Article a:articles) {
            JPanel part=card();
            text(part,a.title,GOLD,13,true);text(part,a.body,FG,12,false);part.add(link(a.wiki,"Wiki ↗"));addCard(part);
        }
        JPanel p=card();text(p,articles.get(0).note,BLUE,12,true);text(p,articles.get(0).tip,FG,12,false);addCard(p);
    }

    private static JPanel column(Color color,int y,int x) {
        JPanel p=new JPanel();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
        p.setAlignmentX(LEFT_ALIGNMENT);p.setBackground(color);
        p.setBorder(new EmptyBorder(y,x,y,x));return p;
    }
    private static JPanel card(){ return column(TILE,9,9); }
    private void addCard(JPanel p) {root.add(p);space(root,7);}
    private static JPanel row(Color color) {
        JPanel p=new JPanel(new BorderLayout(4,0));p.setBackground(color);p.setAlignmentX(LEFT_ALIGNMENT);
        dim(p,26);return p;
    }
    private static JPanel grid(Color color,int n) {
        JPanel p=new JPanel(new GridLayout(1,n,4,0));p.setBackground(color);dim(p,27);return p;
    }
    private static void dim(JComponent c,int height) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMinimumSize(new Dimension(0,height));
        c.setPreferredSize(new Dimension(W,height));
        c.setMaximumSize(new Dimension(1000,height));
    }
    private static Font font(int size,boolean bold){ return new Font("Dialog",bold?Font.BOLD:Font.PLAIN,size); }
    private static JLabel label(String s,Color c,int size,boolean bold) {
        JLabel l=new JLabel(s);l.setFont(font(size,bold));l.setAlignmentX(LEFT_ALIGNMENT);l.setForeground(c);return l;
    }
    private static void text(JPanel p,String s,Color c,int size,boolean bold) {
        JTextArea t=new JTextArea(s);
        t.setEditable(false);t.setFocusable(false);t.setWrapStyleWord(true);t.setLineWrap(true);
        t.setBackground(p.getBackground());t.setForeground(c);t.setBorder(null);
        t.setFont(font(size,bold));t.setMargin(new Insets(0,0,0,0));
        t.setSize(W,Short.MAX_VALUE);
        dim(t,t.getPreferredSize().height+2);
        p.add(t);space(p,4);
    }
    private static void space(JPanel p,int h){p.add(Box.createVerticalStrut(h));}
    private static void rule(JPanel p) {
        space(p,5);JPanel line=new JPanel();line.setBackground(LINE);dim(line,1);p.add(line);space(p,6);
    }
    private static JButton button(String s,Color bg,Color fg,Runnable action) {
        JButton b=new JButton(s);
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setFocusPainted(false);b.setBorder(new EmptyBorder(1,2,1,2));
        b.setBackground(bg);b.setForeground(fg);b.setFont(font(11,true));
        b.setContentAreaFilled(true);b.setOpaque(true);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e->action.run());dim(b,27);
        b.addMouseListener(new MouseAdapter(){
            private Color original, over;
            public void mouseEntered(MouseEvent e) {
                if(b.isEnabled()) { original=b.getBackground();over=original.brighter();b.setBackground(over); }
            }
            public void mouseExited(MouseEvent e) {
                if(over!=null && over.equals(b.getBackground())) b.setBackground(original);
                over=null;
            }
        });
        return b;
    }
    private static JButton link(String wiki,String label) {
        return button(label,LINE,BLUE,()->LinkBrowser.browse(Guide.wiki(wiki)));
    }
    static BufferedImage icon() {
        BufferedImage image=new BufferedImage(18,18,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(1.35f));g.setColor(GOLD);g.drawOval(2,2,14,14);
        g.setColor(GREEN);g.fillPolygon(new int[]{13,10,5,8},new int[]{2,10,16,8},4);
        g.setColor(FG);g.fillOval(7,7,4,4);g.dispose();return image;
    }
}
