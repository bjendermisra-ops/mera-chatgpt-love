package com.my.newproject59;

import java.net.URI;
import java.util.*;
import org.json.*;

final class YouTubeFormats {
    static boolean matches(String link){
        String host=URI.create(link).getHost();
        if(host==null)return false;
        host=host.toLowerCase(Locale.ROOT);
        return host.equals("youtu.be")||host.equals("youtube.com")||host.endsWith(".youtube.com")
            ||host.equals("youtube-nocookie.com")||host.endsWith(".youtube-nocookie.com");
    }
    static SortedMap<Integer,Integer> sizes(String json)throws JSONException{
        return fromFormats(new JSONArray(json));
    }
    static SortedMap<Integer,Integer> fromFormats(JSONArray formats)throws JSONException{
        SortedMap<Integer,Integer> out=new TreeMap<Integer,Integer>(Collections.reverseOrder());

        for(int i=0;i<formats.length();i++){
            JSONObject f=formats.getJSONObject(i);
            int h=f.optInt("height",0),w=f.optInt("width",0);
            if(h<1||w<1||h>16384||w>16384||"none".equals(f.optString("vcodec"))
                ||"mhtml".equals(f.optString("ext"))||f.optBoolean("has_drm",false))continue;
            int edge=Math.min(h,w);
            if(!out.containsKey(edge)||out.get(edge)<h)out.put(edge,h);
        }
        return out;
    }
    static int cap(int mode){
        return mode>=1&&mode<=3?new int[]{0,1080,720,480}[mode]:0;
    }
    static String selector(int mode,int exact){
        if(mode==7||mode==5)return "ba[ext=m4a]/ba/b";
        if(mode==4)return "ba/b";
        String filter="";
        if(exact>0)filter="[height="+exact+"]";

        return "bv"+filter+"+ba[ext=m4a]/bv"+filter+"+ba/b"+filter;
    }
    static void apply(MediaRuntime.Request req,int mode,int exact){

        req.addOption("-f",selector(mode,exact));
        if(mode==4||mode==5||mode==7){
            req.addOption("-x").addOption("--audio-format",mode==5?"m4a":"mp3");
            if(mode==7)req.addOption("--audio-quality","160K","--postprocessor-args","ExtractAudio+ffmpeg_o:-compression_level 7");
            if(mode==4)req.addOption("--audio-quality","0");
        }else{
            int limit=exact>0?0:cap(mode);
            req.addOption("-S",(limit>0?"res:"+limit:"res")+",fps,vcodec:h264,acodec:aac");
            req.addOption("--merge-output-format","mp4").addOption("--recode-video","mp4");
        }
    }
}
