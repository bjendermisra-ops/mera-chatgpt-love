package com.my.newproject59;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** Only use the public, post-specific embed. Do not treat its cover as another slide. */
final class InstagramPost {
    static final class Slides extends LinkedHashMap<String,String>{
        final Map<String,String> previews=new HashMap<String,String>();
        void preview(String original,JSONObject node){
            JSONArray resources=node.optJSONArray("display_resources");
            int best=Integer.MAX_VALUE;
            for(int i=0;resources!=null&&i<resources.length();i++){
                JSONObject version=resources.optJSONObject(i);
                if(version==null)continue;
                int width=version.optInt("config_width"),height=version.optInt("config_height");
                if(width<220||width>640||height<1||height>1280)continue;
                int score=Math.abs(width-320)+(width==height?100:0);
                String url=version.optString("src","");
                if(score<best&&media(url)){best=score;previews.put(original,url);}
            }
        }
    }
    static final int MAX=1536*1024;
    static final Pattern CONTEXT=Pattern.compile("\"contextJSON\"\\s*:\\s*");
    static String code(String raw){
        try{
            URI u=new URI(raw);
            if(!WebMedia.allowed(u)||!u.getHost().matches("(?i)(www[.]|m[.])?instagram[.]com"))return null;
            Matcher m=Pattern.compile("^/p/([A-Za-z0-9_-]{5,32})/?$").matcher(u.getPath());
            if(m.matches())return m.group(1);
        }catch(Exception ignored){}
        return null;
    }
    static boolean media(String s){
        try{
            URI u=new URI(s);return WebMedia.allowed(u)&&u.getHost().toLowerCase(Locale.ROOT).matches(".+[.](cdninstagram[.]com|fbcdn[.]net|instagram[.]com)");
        }catch(Exception e){return false;}
    }
    static boolean bounded(String json){
        int depth=0;boolean quote=false;
        for(int i=0;i<json.length();i++){
            char c=json.charAt(i);
            if(quote&&c=='\\'){i++;continue;}
            if(c=='"')quote=!quote;
            if(!quote){
                if(c=='{'||c=='['){if(++depth>32)return false;}
                if(c=='}'||c==']'){if(--depth<0)return false;}
            }
        }
        return !quote&&depth==0;
    }
    static LinkedHashMap<String,String> parse(String html,String code){
        Slides out=new Slides();
        Matcher match=CONTEXT.matcher(html);
        for(int tries=0;tries<4&&match.find();tries++){
            try{
                int start=match.end();
                if(html.charAt(start)!='"')continue;
                String json=(String)new JSONTokener(html.substring(start,Math.min(html.length(),start+800000))).nextValue();
                if(json.length()>700000||!bounded(json))continue;
                JSONObject root=new JSONObject(json);
                JSONObject context=root.optJSONObject("context");
                if(context!=null&&context.optBoolean("copyright_blocked",false))continue;
                JSONObject post=root.getJSONObject("gql_data").getJSONObject("shortcode_media");
                if(!code.equals(post.optString("shortcode")))continue;
                JSONArray edges=post.getJSONObject("edge_sidecar_to_children").getJSONArray("edges");
                for(int i=0;i<edges.length()&&out.size()<WebMedia.LIMIT;i++){
                    JSONObject edge=edges.optJSONObject(i);
                    JSONObject node=edge==null?null:edge.optJSONObject("node");
                    if(node==null||node.optBoolean("copyright_blocked",false))continue;
                    boolean video=node.optBoolean("is_video",false);
                    String url=node.optString(video?"video_url":"display_url","");
                    if(!video&&!media(url)){
                        JSONArray versions=node.optJSONArray("display_resources");
                        int width=0;
                        for(int j=0;versions!=null&&j<versions.length();j++){
                            JSONObject item=versions.optJSONObject(j);
                            if(item!=null&&item.optInt("config_width")>=width&&media(item.optString("src"))){
                                width=item.optInt("config_width");url=item.optString("src");
                            }
                        }
                    }
                    if(media(url)&&!out.containsKey(url)){
                        out.put(url,(video?"Video":"Photo")+"  "+(i+1)+" / "+edges.length());
                        if(!video)out.preview(url,node);
                    }
                }
                if(!out.isEmpty())break;
            }catch(Exception ignored){}
        }
        return out;
    }
    static LinkedHashMap<String,String> load(String code)throws Exception{
        HttpsURLConnection c=WebMedia.get("https://www.instagram.com/p/"+code+"/embed/");
        try(InputStream in=c.getInputStream()){
            if(!String.valueOf(c.getContentType()).toLowerCase(Locale.ROOT).contains("html"))throw new IOException();
            ByteArrayOutputStream raw=new ByteArrayOutputStream(32768);byte[] buf=new byte[16384];int n;
            while((n=in.read(buf))!=-1){
                if(Thread.currentThread().isInterrupted()||raw.size()+n>MAX)throw new InterruptedIOException();
                raw.write(buf,0,n);
            }
            return parse(raw.toString("UTF-8"),code);
        }finally{c.disconnect();}
    }
}
