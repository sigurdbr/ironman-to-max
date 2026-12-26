package com.ironmantomax;

import java.util.BitSet;

/** Separate manual choices and observed milestones, including across profile changes. */
final class Progress {
    private int current=1;
    private final BitSet manual=new BitSet(Guide.LAST), verified=new BitSet(Guide.LAST);
    int step() { return current; }
    boolean has(int n) { return manual.get(n-1) || auto(n); }
    boolean auto(int n) { return verified.get(n-1); }
    int verified() { return verified.cardinality(); }
    int count() { return manual.cardinality()+verified(); }
    void go(int n) { current=Math.max(1,Math.min(Guide.LAST,n)); }
    void verify(int n) { verified.set(n-1); manual.clear(n-1); }
    void firstOpen() { moveFrom(1); }
    void advance() { moveFrom(current+1); }
    private void moveFrom(int first) {
        for(int i=0;i<Guide.LAST;i++) {
            int n=(first-1+i)%Guide.LAST+1;
            if(!has(n)) { go(n); return; }
        }
        go(Guide.LAST);
    }
    void toggle() {
        if(auto(current)) return;
        manual.flip(current-1);
        if(has(current)) advance();
    }
    String encode() {
        StringBuilder s=new StringBuilder("2:"+current+":");
        for(int n=1;n<=Guide.LAST;n++) s.append(auto(n)?'2':has(n)?'1':'0');
        return s.toString();
    }
    static Progress parse(String value) {
        Progress p=new Progress();
        if(value==null || !value.matches("(1:[0-9]{1,3}:[01]{102}|2:[0-9]{1,3}:[012]{102})")) return p;
        String[] s=value.split(":");
        p.go(Integer.parseInt(s[1]));
        for(int i=0;i<s[2].length();i++) {
            if(s[2].charAt(i)=='1') p.manual.set(i);
            if(s[2].charAt(i)=='2') p.verified.set(i);
        }
        return p;
    }
}
