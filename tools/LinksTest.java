package com.my.newproject59;
public class LinksTest {
    static void reject(String s){
        try{ Links.parse(s); throw new AssertionError("expected rejection"); }
        catch(IllegalArgumentException ok){}
    }
    public static void main(String[] args){
        String first="https://example.org/a?b=2&c=3";
        String second="https://example.org/b";
        assert Links.parse("Share ("+first+")\n"+second+" "+first).equals(java.util.Arrays.asList(first,second));
        reject("http://example.org/");
        reject("https://user:secret@example.org/");
        reject("");
        String many="";
        for(int i=0;i<10;i++)many+=second+i+"\n";
        assert Links.parse(many).size()==10;
        reject(many+first);
        assert Links.failure(new Exception("HTTP Error 403")).contains("403");
        assert Links.failure(new Exception("requires login")).contains("login");
        assert Links.failure(new Exception("Unsupported URL")).contains("Unsupported");
        System.out.println("9 checks passed");
    }
}
