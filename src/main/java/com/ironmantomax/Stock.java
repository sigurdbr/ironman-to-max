package com.ironmantomax;

import java.util.*;
import java.util.function.IntFunction;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import static com.ironmantomax.Guide.fmt;

final class Stock {
    enum Bank { UNKNOWN, OPEN, LAST_SEEN }
    enum Status { HELD, BANK, NOTE, UNKNOWN, MISSING }

    // Every object passed to Swing is immutable. A null bank is different from an empty bank.
    static final class Bag {
        static final Bag EMPTY = new Bag(Map.of(), Map.of());
        final Map<Integer,Long> usable, notes;
        Bag(Map<Integer,Long> usable, Map<Integer,Long> notes) {
            this.usable = Map.copyOf(usable);
            this.notes = Map.copyOf(notes);
        }
        static Bag read(Item[] items, IntFunction<ItemComposition> definitions) {
            Map<Integer,Long> u = new HashMap<>(), n = new HashMap<>();
            for (Item item: items) {
                if (item == null || item.getId() <= 0 || item.getQuantity() <= 0) continue;
                int id = item.getId();
                ItemComposition def = definitions.apply(id);
                if (def == null || def.getPlaceholderTemplateId() != -1) continue;
                boolean note = def.getNote() != -1;
                if (note) id = def.getLinkedNoteId();
                if (id > 0) (note ? n : u).merge(id, (long)item.getQuantity(), Long::sum);
            }
            return new Bag(u,n);
        }
        long count(Guide.Gear gear, boolean noted) {
            long total = 0;
            Map<Integer,Long> map = noted ? notes : usable;
            for (int id : gear.ids) total += map.getOrDefault(id,0L);
            return total;
        }
        @Override public boolean equals(Object o) {
            if (!(o instanceof Bag)) return false;
            Bag b=(Bag)o;
            return usable.equals(b.usable) && notes.equals(b.notes);
        }
        @Override public int hashCode() { return Objects.hash(usable, notes); }
    }

    static final Stock NONE = new Stock(Bag.EMPTY,Bag.EMPTY,null,false,"");
    final Bag bag, equipment, bank;
    final Bank state;
    final String time;
    Stock(Bag bag, Bag equipment, Bag bank, boolean open, String time) {
        this.bag = bag; this.equipment = equipment; this.bank = bank; this.time = time;
        state = bank==null ? Bank.UNKNOWN : (open ? Bank.OPEN : Bank.LAST_SEEN);
    }

    static final class Check {
        final Guide.Need need;
        final Bank state;
        final Status status;
        final long inventory, worn, notes, stored, take, missing;
        Check(Guide.Need n, Stock stock) {
            need=n;
            state=stock.state;
            inventory=stock.bag.count(n.gear,false);
            worn=stock.equipment.count(n.gear,false);
            notes=stock.bag.count(n.gear,true);
            stored=stock.bank==null ? 0 : stock.bank.count(n.gear,false);
            long want = Math.max(0,n.qty-inventory-worn);
            take=Math.min(stored,want);
            missing=Math.max(0,want-stored-notes);
            status = want==0 ? Status.HELD
                : take==want ? Status.BANK
                : missing==0 ? Status.NOTE
                : state==Bank.UNKNOWN ? Status.UNKNOWN : Status.MISSING;
        }
        String summary() {
            switch (status) {
                case HELD: return (worn==0?"In inventory":inventory==0?"Equipped":"On hand") + " · " + fmt(inventory+worn);
                case BANK: return (state==Bank.OPEN?"In bank":"Last seen in bank") + " · " + fmt(stored);
                case NOTE: return "Unnote at a bank";
                case UNKNOWN: return "Open your bank to check";
                default: return "Missing " + fmt(missing) + (state==Bank.LAST_SEEN?" at last check":"");
            }
        }
        String details() {
            List<String> parts = new ArrayList<>();
            if (inventory>0) parts.add("Inventory " + fmt(inventory));
            if (worn>0) parts.add("Equipped " + fmt(worn));
            if (stored>0 && status!=Status.BANK) parts.add((state==Bank.OPEN?"Bank ":"Last bank count ")+fmt(stored));
            if (take>0) parts.add("Withdraw " + fmt(take));
            if (notes>0) parts.add("Noted " + fmt(notes) + " (unnote first)");
            return String.join("  ·  ",parts);
        }
        String message() {
            String text = need.gear.label + " – " + summary();
            if (status==Status.HELD && stored>0)
                text += (state==Bank.OPEN ? ". In bank " : ". Last seen in bank ") + fmt(stored);
            if (take>0) text += ". Withdraw " + fmt(take);
            if (notes>0 && status!=Status.HELD) text += ". Noted " + fmt(notes);
            if (status==Status.MISSING) {
                text += ". " + need.gear.hint;
                for (Guide.Source s:need.gear.sources) {
                    if (!s.kind.equals("Monster") || s.article.equals(need.gear.wiki) ||
                        s.article.contains("#") || Guide.folded(text).contains(Guide.folded(s.article))) continue;
                    String extra=" Dropped by " + s.article + ".";
                    if (text.length()+extra.length()<=205) text+=extra;
                    break;
                }
            }
            return text;
        }
    }

    Check check(Guide.Need need) { return new Check(need,this); }

    // Prioritise the first current packing instruction. Suppress groups linked to finished quests.
    String advice(Guide.Step step, Map<Quest,QuestState> quests, boolean leaving) {
        Check selected=null, first=null, spare=null;
        int pending=0;
        for (Guide.Pack p:step.packs) {
            if (p.quest!=null && quests.get(p.quest)==QuestState.FINISHED) continue;
            for (Guide.Need n:p.list) {
                Check check = check(n);
                if (n.optional) {
                    if (spare==null) spare=check;
                    continue;
                }
                if (first==null) first=check;
                if (check.status==Status.HELD) continue;
                pending++;
                if (selected==null || (leaving && check.take>0 && selected.take==0)) selected=check;
            }
        }
        if (leaving && (selected==null || (selected.take==0 && selected.notes==0))) return "";
        if (first==null) return spare==null ? "" : "Optional · " + spare.message();
        if (selected==null) return "Packed · " + first.message();
        return selected.message() + (pending>1 ? "  (+"+(pending-1)+" more on list)" : "");
    }
}
