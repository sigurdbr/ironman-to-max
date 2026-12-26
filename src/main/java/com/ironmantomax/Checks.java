package com.ironmantomax;

import java.util.*;
import net.runelite.api.Client;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import static net.runelite.api.Quest.*;
import static net.runelite.api.Skill.*;
import static net.runelite.api.gameval.VarbitID.*;
import net.runelite.api.gameval.VarPlayerID;

/** Each check describes the milestone it can prove. The route's methods are suggestions. */
final class Checks {
    static final class Result {
        final boolean met;
        final String label;
        Result(boolean met,String label) { this.met=met; this.label=label; }
    }
    static final class Facts {
        final Map<Quest,QuestState> quests;
        final Map<Skill,Integer> levels;
        final Stock stock;
        final Map<Integer,Integer> values;
        Facts(Map<Quest,QuestState> q,Map<Skill,Integer> l,Stock stock,Map<Integer,Integer> values) {
            this.quests=q; this.levels=l; this.stock=stock; this.values=values;
        }
        int read(int id) { return values.getOrDefault(id,0); }
    }
    interface Rule { Result apply(Facts f); }
    private final Map<Integer,List<Rule>> rules=new LinkedHashMap<>();
    private final Set<Integer> varbits=new LinkedHashSet<>();
    final Map<Integer,Set<Quest>> active=new LinkedHashMap<>();
    final List<Quest> scan;
    private final Guide guide;
    private int cursor;
    Checks(Guide guide) {
        this.guide=guide;
        for(Guide.Step step:guide.steps) {
            Set<Quest> set=EnumSet.noneOf(Quest.class);
            for(Guide.Pack p:step.packs) if(p.quest!=null) set.add(p.quest);
            active.put(step.no,set);
        }
        define();
        if(rules.size()!=Guide.LAST) throw new IllegalStateException("Incomplete route");
        Set<Quest> unique=new LinkedHashSet<>();
        for(Set<Quest> qs:active.values()) unique.addAll(qs);
        scan=List.copyOf(unique);
    }
    private Checks at(int id) {
        if(id!=rules.size()+1) throw new IllegalArgumentException("Step "+id);
        rules.put(id,new ArrayList<>()); cursor=id;
        return this;
    }
    private Checks add(Rule rule) { rules.get(cursor).add(rule); return this; }
    private Checks quests(Quest... list) {
        for(Quest q:list) quest(q,false);
        return this;
    }
    private Checks start(Quest q) { return quest(q,true); }
    private Checks quest(Quest q,boolean start) {
        active.get(cursor).add(q);
        return add(f->{
            QuestState state=f.quests.get(q);
            String status=state==null?" · checking…":state==QuestState.IN_PROGRESS?" · in progress":"";
            return new Result(state==QuestState.FINISHED || (start && state==QuestState.IN_PROGRESS),
                (start?"Start ":"")+q.getName()+status);
        });
    }
    private Checks level(Skill s,int goal) { return add(f->count(s.getName(),f.levels.getOrDefault(s,0),goal)); }
    private static Result count(String label,long got,int goal) {
        return new Result(got>=goal,label+"  "+Guide.fmt(got)+" / "+Guide.fmt(goal));
    }
    private Checks flag(int id,String label) { return value(id,label,1); }
    private Checks value(int id,String label,int min) {
        varbits.add(id);
        return add(f->min==1 ? new Result(f.read(id)>=min,label) : count(label,f.read(id),min));
    }
    private Checks qp(int goal) { return add(f->count("Quest points",f.read(-VarPlayerID.QP_TOTAL),goal)); }
    static final int HERB_CROP=-100001, SEA_CROP=-100002, BIRD_RUN=-100003;
    private Checks item(String key,int qty,Quest... consumedBy) {
        Guide.Gear g=Objects.requireNonNull(guide.catalog.get(key),key);
        active.get(cursor).addAll(Arrays.asList(consumedBy));
        Guide.Need n=new Guide.Need(g,qty,false);
        return add(f->{
            for(Quest q:consumedBy) if(f.quests.get(q)==QuestState.FINISHED)
                return new Result(true,g.label+" · quest complete");
            Stock.Check c=f.stock.check(n);
            return new Result(c.inventory+c.worn+c.stored>=qty,g.label+" × "+qty+" · "+c.summary());
        });
    }
    private Checks maxed() {
        return add(f->count("Skills at 99",Arrays.stream(Skill.values())
            .filter(s->f.levels.getOrDefault(s,0)>=99).count(),Skill.values().length));
    }
    private static final int[] HOUSES={VarPlayerID.BIRDHOUSE_TRANSMIT_A,VarPlayerID.BIRDHOUSE_TRANSMIT_B,
        VarPlayerID.BIRDHOUSE_TRANSMIT_C,VarPlayerID.BIRDHOUSE_TRANSMIT_D};
    // Varp and varbit identifiers overlap. Negative keys are reserved for varps.
    Map<Integer,Integer> read(Client client) {
        Map<Integer,Integer> values=new HashMap<>();
        for(int id:varbits) values.put(id,client.getVarbitValue(id));
        values.put(CLUEQUEST,client.getVarbitValue(CLUEQUEST));
        values.put(-VarPlayerID.QP_TOTAL,client.getVarpValue(VarPlayerID.QP_TOTAL));
        for(int id:HOUSES) values.put(-id,client.getVarpValue(id));
        return values;
    }
    List<Result> report(int n,Facts f) {
        List<Result> out=new ArrayList<>();
        for(Rule rule:rules.get(n)) out.add(rule.apply(f));
        return List.copyOf(out);
    }
    boolean met(int n,Facts f) {
        for(Rule rule:rules.get(n)) if(!rule.apply(f).met) return false;
        return !rules.get(n).isEmpty();
    }
    void verify(Progress p,Facts f,boolean follow) {
        boolean already=p.has(p.step());
        for(int n=1;n<=Guide.LAST;n++) if(!p.auto(n) && met(n,f)) p.verify(n);
        if(follow && !already && p.auto(p.step())) p.advance();
    }
    private boolean owns(Stock stock,String key,int exclude) {
        for(int id:guide.catalog.get(key).ids) {
            if(id!=exclude && (stock.bag.usable.containsKey(id) || stock.equipment.usable.containsKey(id)
                || (stock.bank!=null && stock.bank.usable.containsKey(id)))) return true;
        }
        return false;
    }
    private void define() {
        at(1).flag(IRONMAN,"Ironman account").quests(LEARNING_THE_ROPES);
        at(2).start(COOKS_ASSISTANT).start(RUNE_MYSTERIES).start(THE_RESTLESS_GHOST)
            .item("egg",1,COOKS_ASSISTANT).item("milk",1,COOKS_ASSISTANT).item("flour",1,COOKS_ASSISTANT)
            .item("chicken",1,DRUIDIC_RITUAL).item("beef",1,DRUIDIC_RITUAL).item("rat",1,DRUIDIC_RITUAL);
        at(3).quests(SHEEP_SHEARER,COOKS_ASSISTANT).start(X_MARKS_THE_SPOT);
        at(4).quests(THE_RESTLESS_GHOST).start(RUNE_MYSTERIES).item("spade",1,X_MARKS_THE_SPOT);
        at(5).quests(X_MARKS_THE_SPOT);
        at(6).flag(VM_NATHIS_REWARD_GIVEN,"Reward from Orlando Smith");
        at(7).flag(SOS_EMOTE_FLAP,"Floor 1 · Flap").flag(SOS_EMOTE_DOH,"Floor 2 · Slap Head")
            .flag(SOS_EMOTE_IDEA,"Floor 3 · Idea");
        at(8).quests(DADDYS_HOME);
        at(9).quests(GERTRUDES_CAT,DEMON_SLAYER,ROMEO__JULIET,RUNE_MYSTERIES);
        at(10).quests(DORICS_QUEST);
        at(11).quests(DRUIDIC_RITUAL);
        at(12).quests(WITCHS_HOUSE).level(HITPOINTS,24);
        at(13).quests(THE_KNIGHTS_SWORD).level(SMITHING,29);
        at(14).quests(WITCHS_POTION,PANDEMONIUM);
        at(15).quests(THE_TOURIST_TRAP).level(AGILITY,26);
        at(16).quests(WATERFALL_QUEST);
        at(17).quests(FIGHT_ARENA,TREE_GNOME_VILLAGE);
        at(18).quests(THE_GRAND_TREE);
        at(19).level(THIEVING,5).item("cake",10);
        at(20).quests(MONKS_FRIEND,SEA_SLUG).level(FISHING,24);
        at(21).quests(PLAGUE_CITY,BIOHAZARD,FISHING_CONTEST);
        at(22).flag(ARDOUGNE_DIARY_EASY_COMPLETE,"Ardougne Easy");
        at(23).quests(THE_FEUD).level(THIEVING,45);
        at(24).quests(CHILDREN_OF_THE_SUN,CLIENT_OF_KOUREND);
        at(25).quests(PRIEST_IN_PERIL,NATURE_SPIRIT);
        at(26).quests(GOBLIN_DIPLOMACY,LOST_CITY,MURDER_MYSTERY,MISTHALIN_MYSTERY);
        at(27).quests(FAIRYTALE_I__GROWING_PAINS);
        at(28).start(FAIRYTALE_II__CURE_A_QUEEN).flag(FAIRYRING_PERMISSION,"Fairy ring access");
        at(29).quests(RECIPE_FOR_DISASTER__ANOTHER_COOKS_QUEST,RECIPE_FOR_DISASTER__WARTFACE__BENTNOZE);
        at(30).quests(THE_GARDEN_OF_DEATH);
        at(31).quests(BLACK_KNIGHTS_FORTRESS,JUNGLE_POTION,RECRUITMENT_DRIVE).level(HERBLORE,10);
        at(32).quests(THE_DIG_SITE);
        at(33).flag(VM_DIGSITE_SYMBOL_ANC,"Ancient symbol").flag(VM_DIGSITE_SYMBOL_OLD,"Old symbol")
            .flag(VM_DIGSITE_COIN_SENN,"Senntisten coin").flag(VM_DIGSITE_COIN_SARA,"Saradomin coin")
            .flag(VM_DIGSITE_POTTERY,"Pottery");
        at(34).quests(MERLINS_CRYSTAL,MAKING_HISTORY,SHIELD_OF_ARRAV).value(VM_KUDOS,"Kudos",100);
        at(35).quests(BONE_VOYAGE);
        at(36).level(CONSTRUCTION,25).level(CRAFTING,8).add(f->count("Seeded birdhouses",
            Arrays.stream(HOUSES).map(id->f.read(-id)).filter(n->n>0 && n<=27 && n%3==0).count(),4));
        at(37).item("compost",1);
        at(38).level(FARMING,9).add(f->new Result(f.read(HERB_CROP)>0,"Herbs planted at Falador, Catherby, Ardougne or Hosidius"));
        at(39).level(FARMING,23).add(f->new Result(f.read(BIRD_RUN)>0,"Four birdhouses recorded"))
            .add(f->new Result(f.read(SEA_CROP)>0,"Both seaweed patches planted at Fossil Island"));
        at(40).quests(GARDEN_OF_TRANQUILLITY,CREATURE_OF_FENKENSTRAIN).level(FARMING,34);
        at(41).level(FARMING,45).flag(FARMGUILD_CONTRACT_COUNT,"One or more contracts completed");
        at(42).level(FARMING,65);
        at(43).quests(HOLY_GRAIL);
        at(44).quests(DRAGON_SLAYER_I);
        at(45).level(PRAYER,43);
        at(46).quests(THE_LOST_TRIBE).level(RANGED,28);
        at(47).quests(MONKEY_MADNESS_I);
        at(48).level(ATTACK,60);
        at(49).level(FISHING,53).level(COOKING,53);
        at(50).quests(ELEMENTAL_WORKSHOP_I,Quest.SLEEPING_GIANTS,ELEMENTAL_WORKSHOP_II).level(MINING,50).level(SMITHING,40);
        at(51).level(FIREMAKING,50).level(AGILITY,48);
        at(52).level(MAGIC,55);
        at(53).quests(ANIMAL_MAGNETISM,ERNEST_THE_CHICKEN,A_PORCINE_OF_INTEREST,RECIPE_FOR_DISASTER__MOUNTAIN_DWARF);
        at(54).level(THIEVING,53).level(CRAFTING,42).level(HERBLORE,25);
        at(55).quests(RECIPE_FOR_DISASTER__PIRATE_PETE);
        at(56).quests(BIG_CHOMPY_BIRD_HUNTING,RECIPE_FOR_DISASTER__LUMBRIDGE_GUIDE);
        at(57).quests(SHADOW_OF_THE_STORM,RECIPE_FOR_DISASTER__EVIL_DAVE,RECIPE_FOR_DISASTER__SKRACH_UGLOGWEE,THE_GOLEM);
        at(58).quests(RECIPE_FOR_DISASTER__KING_AWOWOGEI);
        at(59).quests(HEROES_QUEST,FAMILY_CREST,UNDERGROUND_PASS,SHILO_VILLAGE).start(LEGENDS_QUEST);
        at(60).quests(RECIPE_FOR_DISASTER__SIR_AMIK_VARZE);
        at(61).quests(TROLL_STRONGHOLD,TEMPLE_OF_IKOV,DEATH_PLATEAU);
        at(62).quests(DESERT_TREASURE_I);
        at(63).quests(ALFRED_GRIMHANDS_BARCRAWL,HORROR_FROM_THE_DEEP);
        at(64).qp(175);
        at(65).quests(RECIPE_FOR_DISASTER__CULINAROMANCER);
        at(66).item("barrows",1);
        at(67).quests(ENTER_THE_ABYSS,TEMPLE_OF_THE_EYE).level(RUNECRAFT,47);
        at(68).level(CRAFTING,60).level(MINING,53);
        at(69).level(CONSTRUCTION,47);
        at(70).level(SAILING,62);
        at(71).quests(FALLEN_FROM_GRACE);
        at(72).quests(LUNAR_DIPLOMACY);
        at(73).item("dragonD",1);
        at(74).level(SLAYER,50).value(SLAYER_TASKS_COMPLETED,"Task streak",10);
        at(75).quests(SINS_OF_THE_FATHER);
        at(76).quests(CABIN_FEVER).level(SLAYER,58).add(f->new Result(owns(f.stock,"mask",0)
            || owns(f.stock,"facemask",4164),"Black mask or slayer helmet"));
        at(77).quests(DESERT_TREASURE_I).level(MAGIC,70);
        at(78).quests(KINGS_RANSOM).level(PRAYER,70).level(DEFENCE,70).value(KR_KNIGHTWAVES_STATE,"Knight Waves",8);
        at(79).quests(REGICIDE,ROVING_ELVES);
        at(80).quests(MOURNINGS_END_PART_II,MOURNINGS_END_PART_I);
        at(81).level(FARMING,70).level(HERBLORE,70);
        at(82).level(AGILITY,70).level(HUNTER,70);
        at(83).level(MINING,70).level(SMITHING,70).level(WOODCUTTING,70).level(CONSTRUCTION,70);
        at(84).quests(SONG_OF_THE_ELVES);
        at(85).quests(MONKEY_MADNESS_II);
        at(86).level(RANGED,85);
        at(87).quests(DRAGON_SLAYER_II);
        at(88).flag(COLLECTION_BOSSES_GAUNTLET_COMPLETED,"One or more Gauntlet completions");
        at(89).level(CONSTRUCTION,83);
        at(90).flag(LUMBRIDGE_DIARY_MEDIUM_COMPLETE,"Lumbridge Medium")
            .flag(ARDOUGNE_DIARY_MEDIUM_COMPLETE,"Ardougne Medium").flag(KOUREND_DIARY_HARD_COMPLETE,"Kourend Hard")
            .flag(MORYTANIA_DIARY_HARD_COMPLETE,"Morytania Hard");
        at(91).level(FARMING,85).level(HERBLORE,81);
        at(92).level(SLAYER,93);
        at(93).level(FISHING,99);
        at(94).level(HUNTER,99);
        at(95).level(RUNECRAFT,85);
        at(96).level(SAILING,72).level(AGILITY,87);
        at(97).level(SLAYER,99);
        at(98).level(PRAYER,99);
        at(99).level(CRAFTING,99).level(SMITHING,99).level(CONSTRUCTION,99);
        at(100).level(HERBLORE,99).level(FARMING,99).level(FLETCHING,99);
        at(101).maxed();
        at(102).maxed().item("max",1);
    }
}
