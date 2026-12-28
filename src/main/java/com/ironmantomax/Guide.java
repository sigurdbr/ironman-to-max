package com.ironmantomax;

import net.runelite.api.Quest;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import java.io.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Data is shipped in the jar. No account data and no network are needed to build a list. */
final class Guide {
    static final class Material {
        final Skill skill;
        final String name;
        final double rate;
        final int batch;
        Material(Skill s,String n,double r) { this(s,n,r,1); }
        Material(Skill s,String n,double r,int b) { skill=s; name=n; rate=r; batch=b; }
        long units(long xp) { return (long)Math.ceil(xp / (rate * batch)) * batch; }
    }
    final List<Material> materials=List.of(
        new Material(Skill.PRAYER,"Dragon bones at the Chaos Altar (avg.)",504),
        new Material(Skill.PRAYER,"Dragon bones, sunfire wine",348),
        new Material(Skill.HERBLORE,"Prayer potions",87.5),
        new Material(Skill.HERBLORE,"Saradomin brews",180),
        new Material(Skill.CRAFTING,"Golems with dark kebbit fur",2700),
        new Material(Skill.CRAFTING,"Empty light orbs from glass",70),
        new Material(Skill.COOKING,"Successful jugs of wine",200),
        new Material(Skill.COOKING,"Cooked karambwan",190),
        new Material(Skill.SMITHING,"Gold with goldsmith gauntlets",56.2),
        new Material(Skill.FLETCHING,"Broad arrows, including feathers",11,15),
        new Material(Skill.CONSTRUCTION,"Mounted mythical capes",370),
        new Material(Skill.CONSTRUCTION,"Teak garden benches",540),
        new Material(Skill.CONSTRUCTION,"Gnome benches",840),
        new Material(Skill.CONSTRUCTION,"Teak planks at Mahogany Homes (avg.)",280.35));

    static final int LAST = 102, MAX_XP = 13_034_431;
    final Map<String, Gear> catalog = new LinkedHashMap<>();
    final List<Step> steps = new ArrayList<>();
    final Map<Integer, List<Article>> chapters = new LinkedHashMap<>();
    final Map<String, List<Step>> uses = new HashMap<>();

    static String folded(String s) {
        return s.replace('’', '\'').toLowerCase(Locale.ROOT).trim();
    }
    static String wiki(String name) {
        int hash = name.indexOf('#');
        if (hash>0) return wiki(name.substring(0,hash))+"#"+URLEncoder.encode(name.substring(hash+1),StandardCharsets.UTF_8);
        return "https://oldschool.runescape.wiki/w/" + URLEncoder.encode(
            name.replace(' ', '_'), StandardCharsets.UTF_8).replace("%2F", "/").replace("%3A", ":");
    }
    static String fmt(long n) { return String.format(Locale.US, "%,d", n); }

    final Map<String,Place> places=new LinkedHashMap<>();
    final List<Source> locations=new ArrayList<>();

    static final class Place {
        final String key,kind,label,npc;
        final WorldPoint point;
        Place(String[] v) {
            key=v[0]; kind=v[1]; label=v[5]; npc=v[6];
            point=new WorldPoint(Integer.parseInt(v[2]),Integer.parseInt(v[3]),Integer.parseInt(v[4]));
        }
        boolean dangerous() { return kind.equals("Danger"); }
        String description() { return kind+" · "+label; }
        String coordinates() {
            return point.getX()+", "+point.getY()+(point.getPlane()==0?"":" · plane "+point.getPlane());
        }
    }
    static final class Source {
        final Place place;
        final Gear gear;
        final int index;
        final String kind, text, article;
        Source(String[] v,Gear g,Place p,int id) {
            kind=v[1]; text=v[2]; article=v[3]; gear=g; place=p; index=id;
        }
    }
    static final class Gear {
        final List<Source> sources = new ArrayList<>();
        final String key, label, hint, wiki;
        final int[] ids;
        Gear(String[] v) {
            key = v[0]; label = v[1]; hint = v[3]; wiki = v[4];
            ids = Arrays.stream(v[2].split(",")).mapToInt(Integer::parseInt).distinct().toArray();
            if (ids.length == 0 || hint.isBlank()) throw new IllegalArgumentException(key);
        }
        boolean matches(String q) {
            return folded(label + " " + wiki).contains(q)
                || sources.stream().anyMatch(m -> folded(m.article+" "+m.place.label+" "+m.place.npc).contains(q)
                    || (q.length()>=3 && (m.kind.equals("Monster") || m.kind.equals("Shop"))
                        && folded(m.text).contains(q)))
                || Arrays.stream(ids).anyMatch(i -> Integer.toString(i).equals(q));
        }
    }
    static final class Need {
        final Gear gear;
        final int qty;
        final boolean optional;
        Need(Gear gear, int qty, boolean optional) {
            this.gear = Objects.requireNonNull(gear);
            if (qty < 1) throw new IllegalArgumentException(gear.label);
            this.qty = qty;
            this.optional = optional;
        }
    }
    static final class Pack {
        final Quest quest;
        final String name;
        final List<Need> list = new ArrayList<>();
        Pack(Quest quest, String name) { this.quest = quest; this.name = name; }
    }
    static final class Step {
        final int no, page;
        final String chapter, title, wiki, body, note, tip;
        final List<Pack> packs = new ArrayList<>();
        Step(String[] v) {
            no = Integer.parseInt(v[0]); page = Integer.parseInt(v[1]); chapter = v[2];
            title = v[3]; wiki = v[4]; body = v[5]; note = v[6]; tip = v[7];
        }
        boolean matches(String q) {
            if (Integer.toString(no).equals(q) || folded(title+" "+wiki+" "+chapter).contains(q)) return true;
            for (Pack p : packs)
                if (folded(p.name + " " + (p.quest == null ? "" : p.quest.getName())).contains(q)) return true;
            return false;
        }
    }
    static final class Article {
        final String group, title, wiki, body, note, tip;
        Article(String[] v) {
            group=v[1]; title=v[2]; wiki=v[3]; body=v[4]; note=v[5]; tip=v[6];
        }
    }
    Guide() {
        for (String[] v : rows("items",5)) {
            if (catalog.put(v[0], new Gear(v)) != null) throw new IllegalArgumentException(v[0]);
        }
        for (String[] v : rows("places",7)) {
            if(places.put(v[0],new Place(v))!=null) throw new IllegalArgumentException(v[0]);
        }
        for (String[] v : rows("sources",5)) {
            Gear gear=Objects.requireNonNull(catalog.get(v[0]),v[0]);
            Source source=new Source(v,gear,Objects.requireNonNull(places.get(v[4]),v[4]),locations.size());
            gear.sources.add(source);
            locations.add(source);
        }
        for (String[] v : rows("route",8)) {
            Step step = new Step(v);
            if (step.no != steps.size()+1) throw new IllegalArgumentException(v[0]);
            steps.add(step);
        }
        if (steps.size() != LAST) throw new IllegalStateException("Unexpected step count");
        for (String[] v : rows("packs",5)) {
            Step step = at(Integer.parseInt(v[0]));
            Pack pack = new Pack(v[1].isEmpty() ? null : Quest.valueOf(v[1]), v[2]);
            for (int i=3; i<=4; i++) {
                if (v[i].isBlank()) continue;
                for (String entry : v[i].split(" +")) {
                    String[] parts = entry.split(":");
                    Gear gear = Objects.requireNonNull(catalog.get(parts[0]), entry);
                    pack.list.add(new Need(gear, parts.length == 1 ? 1 : Integer.parseInt(parts[1]), i==4));
                    List<Step> refs = uses.computeIfAbsent(gear.key, k -> new ArrayList<>());
                    if (!refs.contains(step)) refs.add(step);
                }
            }
            step.packs.add(pack);
        }
        for (String[] v : rows("book",7))
            chapters.computeIfAbsent(Integer.valueOf(v[0]), k -> new ArrayList<>()).add(new Article(v));
    }
    // Never change a destination for a partial match or for an ambiguous item ID.
    Gear exact(String phrase) {
        String query=folded(phrase);
        if(query.isEmpty()) return null;
        Gear hit=null;
        for(Gear gear:catalog.values()) {
            if(!folded(gear.label).equals(query)
                && Arrays.stream(gear.ids).noneMatch(id->Integer.toString(id).equals(query))) continue;
            if(hit!=null) return null;
            hit=gear;
        }
        return hit;
    }
    Step at(int no) { return steps.get(no-1); }

    static int chapter(Skill skill) {
        switch (skill) {
            case SLAYER: return 21;
            case ATTACK: case STRENGTH: return 23;
            case DEFENCE: case HITPOINTS: return 24;
            case MAGIC: case RANGED: return 25;
            case PRAYER: return 26;
            case FARMING: return 27;
            case HERBLORE: return 28;
            case HUNTER: return 29;
            case CRAFTING: return 30;
            case FISHING: case COOKING: return 31;
            case MINING: case SMITHING: return 32;
            case WOODCUTTING: case FIREMAKING: return 33;
            case THIEVING: case FLETCHING: return 34;
            case AGILITY: return 35;
            case RUNECRAFT: return 36;
            case CONSTRUCTION: return 37;
            case SAILING: return 38;
            default: return 41;
        }
    }
    private static List<String[]> rows(String name, int columns) {
        InputStream stream = Guide.class.getResourceAsStream("/com/ironmantomax/" + name + ".tsv");
        if (stream == null) throw new IllegalStateException("Missing " + name);
        try (BufferedReader in = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            List<String[]> result = new ArrayList<>();
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] v = line.split("\t",-1);
                if (v.length != columns) throw new IOException("Unexpected column count in " + name);
                result.add(v);
            }
            return result;
        } catch (IOException e) {
            throw new IllegalStateException(name, e);
        }
    }
}
