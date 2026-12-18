package com.my.newproject59;

import java.net.URI;
import java.util.*;
import java.util.regex.*;

final class Links {
    static final Pattern URL=Pattern.compile("(?i)https://[^\\s<>\"“”]+");
    static ArrayList<String> parse(String text){
        if(text==null || text.length()>65536)throw new IllegalArgumentException("Paste up to 64 KB of text.");
        LinkedHashSet<String> found=new LinkedHashSet<>();
        Matcher m=URL.matcher(text);
        while(m.find()){
            String value=m.group().replaceFirst("[.,।]+$","");
            if(value.endsWith(")")&&!value.contains("(")) value=value.substring(0,value.length()-1);
            try{
                URI u=new URI(value);
                if(u.getHost()==null||u.getUserInfo()!=null||value.length()>8192)throw new Exception();
            }catch(Exception e){throw new IllegalArgumentException("Check link "+(found.size()+1)+" and try again.");}
            found.add(value);
            if(found.size()>10)throw new IllegalArgumentException("Use at most 10 distinct links at once.");
        }
        if(found.isEmpty())throw new IllegalArgumentException("Paste a public HTTPS link.");
        return new ArrayList<>(found);
    }
    static String failure(Exception e){
        String s=String.valueOf(e.getMessage()).toLowerCase(Locale.ROOT);
        if(s.contains("403"))return "Source refused access (403)";
        if(s.contains("429"))return "Rate limited · try later";
        if(s.contains("404"))return "Link not found";
        if(s.contains("login")||s.contains("logged-in")||s.contains("sign in")||s.contains("private"))return "Restricted or login required";
        if(s.contains("drm"))return "Protected media";
        if(s.contains("unsupported url"))return "Unsupported link";
        if(s.contains("timed out"))return "Connection timed out";
        if(s.contains("format is not available"))return "Try Best available";
        if(s.contains("certificate"))return "Certificate check failed";
        if(s.contains("no space"))return "Storage full";
        if(e instanceof java.io.IOException)return "Check storage or file format";
        return "Could not process this source";
    }
}
