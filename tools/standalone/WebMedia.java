package com.my.newproject59;

import java.net.*;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import javax.net.ssl.HttpsURLConnection;

/** Public HTTPS image and preview discovery. Never sends app credentials. */
final class WebMedia {
    static final int LIMIT=20, HTML=768*1024;
    static boolean image(String s){
        return s.split("[?#]",2)[0].toLowerCase(Locale.ROOT).matches(".*[.](jpg|jpeg|webp|gif|png|avif|heic|bmp)");
    }
    static String videoId(String link){
        try{
            URI u=new URI(link);
            String host=u.getHost().toLowerCase(Locale.ROOT);
            String path=u.getPath();
            String id="";
            if(host.equals("youtu.be"))id=path.substring(1);
            else if(YouTubeFormats.matches(link)){
                if(path.matches("/(shorts|embed|live)/.*"))id=path.split("/")[2];
                else if(u.getRawQuery()!=null)for(String pair:u.getRawQuery().split("&"))if(pair.startsWith("v="))id=pair.substring(2);
            }
            if(id.matches("[A-Za-z0-9_-]{11}"))return id;
        }catch(Exception ignored){}
        return null;
    }
    static boolean allowed(URI u){
        String h=u.getHost();
        return "https".equalsIgnoreCase(u.getScheme())&&h!=null&&h.indexOf('.')>0&&u.getRawUserInfo()==null
            &&(u.getPort()==-1||u.getPort()==443)&&u.toString().length()<=8192;
    }
    static boolean reddit(URI u){
        return allowed(u)&&u.getHost().matches("(?i)(?:(?:www|old|m|new)[.])?reddit[.]com");
    }
    static boolean redditPost(String link){
        try{
            URI u=new URI(link);
            return reddit(u)&&u.getPath().matches("/(?:r/[A-Za-z0-9_]+/)?(?:comments|gallery|s)/[A-Za-z0-9]+(?:/.*)?")
                ||allowed(u)&&"redd.it".equalsIgnoreCase(u.getHost())&&u.getPath().matches("/[A-Za-z0-9]+/?");
        }catch(Exception ignored){return false;}
    }
    static String permalink(URI u){
        if(!reddit(u))return null;
        Matcher m=Pattern.compile("^/(?:r/([A-Za-z0-9_]+)/)?comments/([a-z0-9]+)(?:/.*)?$").matcher(u.getPath());
        if(!m.matches())return null;
        return "https://www.reddit.com/"+(m.group(1)==null?"":"r/"+m.group(1)+"/")+"comments/"+m.group(2)+"/";
    }
    static String resolveReddit(String link)throws Exception{
        if(!redditPost(link))return link;
        URI u=new URI(link);
        if("redd.it".equalsIgnoreCase(u.getHost()))return "https://www.reddit.com/comments/"+u.getPath().split("/")[1]+"/";
        if(!u.getPath().contains("/s/")||permalink(u)!=null)return link;
        HttpsURLConnection c=(HttpsURLConnection)u.toURL().openConnection();
        try{
            c.setConnectTimeout(5000);c.setReadTimeout(6500);c.setInstanceFollowRedirects(false);c.setUseCaches(false);
            int code=c.getResponseCode();
            if(code==403||code==429)throw new IOException("HTTP "+code);
            String next=c.getHeaderField("Location");
            if(code>=300&&code<400&&next!=null){
                String result=permalink(u.resolve(next));if(result!=null)return result;
            }
            return link;
        }finally{c.disconnect();}
    }
    static void redditPhotos(String html,URI base,LinkedHashMap<String,String> out){
        Matcher id=Pattern.compile("/(?:comments|gallery)/([a-z0-9]+)(?:/|$)").matcher(base.getPath());
        if(!reddit(base)||!id.find())return;
        String marker="t3_"+id.group(1);
        int start=html.indexOf("<shreddit-post ");
        if(start<0)return;
        int end=html.indexOf('>',start);
        if(end<0||!html.substring(start,end).contains("\""+marker+"\""))return;
        int stop=html.indexOf("</shreddit-post>",end);
        if(stop<0)return;
        String post=html.substring(end,stop);
        int gallery=post.indexOf("<gallery-carousel");
        if(gallery<0)return;
        int finish=post.indexOf("</gallery-carousel>",gallery);
        if(finish<0)return;
        Matcher tags=Pattern.compile("(?i)<img\\b[^>]{0,4096}?\\ssrc=[\"']([^\"']{1,8192})[\"']").matcher(post.substring(gallery,finish));
        LinkedHashMap<String,String> photos=new LinkedHashMap<String,String>();
        HashSet<String> seen=new HashSet<String>();
        while(tags.find()&&photos.size()<LIMIT){
            String url=tags.group(1).replace("&amp;","&");
            try{
                URI u=new URI(url);
                if(allowed(u)&&u.getHost().matches("(?:i|preview)[.]redd[.]it")&&image(url)&&seen.add(u.getPath()))
                    photos.put(url,"Photo  "+(photos.size()+1));
            }catch(Exception ignored){}
        }
        if(photos.size()>out.size()){out.clear();out.putAll(photos);}
    }
    static HttpsURLConnection get(String url)throws Exception{
        URI u=new URI(url);
        for(int i=0;i<4;i++){
            if(SocialPost.login(u))throw new IOException("Facebook login required");
            if(!allowed(u))throw new IOException("Invalid media URL");
            for(InetAddress addr:InetAddress.getAllByName(u.getHost())){
                if(addr.isSiteLocalAddress()||addr.isLoopbackAddress()||addr.isAnyLocalAddress()||addr.isMulticastAddress()
                    ||addr.isLinkLocalAddress()||(addr instanceof Inet6Address&&(addr.getAddress()[0]&254)==252))throw new IOException();
            }
            HttpsURLConnection c=(HttpsURLConnection)u.toURL().openConnection();
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(6500);c.setReadTimeout(10000);
            c.setRequestProperty("Accept-Encoding","identity");c.setUseCaches(false);
            boolean keep=false;
            try{
                int code=c.getResponseCode();
                if(code==200){keep=true;return c;}
                if(code<300||code>399||c.getHeaderField("Location")==null)throw new IOException("HTTP "+code);
                u=u.resolve(c.getHeaderField("Location"));
            }finally{if(!keep)c.disconnect();}
        }
        throw new IOException("Redirect limit");
    }
    static String kind(byte[] data,int n){
        if(n<12)return "";
        if((data[0]&255)==255&&(data[1]&255)==216&&(data[2]&255)==255)return "jpg";
        if(data[0]==-119&&data[1]==80&&data[2]==78&&data[3]==71&&data[4]==13&&data[5]==10&&data[6]==26&&data[7]==10)return "png";
        String h=new String(data,0,12,java.nio.charset.StandardCharsets.US_ASCII);
        if(h.startsWith("GIF89a")||h.startsWith("GIF87a"))return "gif";
        if(h.startsWith("RIFF")&&h.endsWith("WEBP"))return "webp";
        if(h.startsWith("BM"))return "bmp";
        if(h.substring(4,8).equals("ftyp")){
            if(h.endsWith("avif")||h.endsWith("avis"))return "avif";
            if(h.endsWith("heic")||h.endsWith("mif1"))return "heic";
            if(h.substring(8).matches("isom|iso[2-9]|mp4[12]|M4V |avc1|dash|MSNV"))return "mp4";
        }
        return "";
    }
    static final Pattern META=Pattern.compile("(?i)<meta\\s+[^>]{1,10000}>");
    static final Pattern ATTR=Pattern.compile("(?i)\\b(property|name|content)\\s*=\\s*([\"'])(.*?)\\2");
    static void parse(String html,URI base,Map<String,String> out){
        Matcher tag=META.matcher(html);
        while(tag.find()&&out.size()<LIMIT){
            Matcher m=ATTR.matcher(tag.group());String key="",value="";
            while(m.find()){
                if(m.group(1).equalsIgnoreCase("content"))value=m.group(3).replace("&amp;","&").replace("&#38;","&");
                else key=m.group(3).toLowerCase(Locale.ROOT);
            }
            if(!key.matches("og:(image|video)(:secure_url|:url)?|twitter:image(:src)?")||value.isEmpty())continue;
            try{
                URI u=base.resolve(value);
                boolean video=key.startsWith("og:video");
                if(allowed(u)&&(!video||u.getPath().toLowerCase(Locale.ROOT).endsWith(".mp4")))
                    out.put(u.toString(),video?"Video":"Image");
            }catch(Exception ignored){}
        }
    }
    // Read structured public gallery markup without executing page scripts.
    static void structured(String html,URI base,Map<String,String> out){
        String lower=html.toLowerCase(Locale.ROOT);
        int start=0,blocks=0;
        while((start=lower.indexOf("<script",start))>=0&&blocks++<80&&out.size()<LIMIT){
            int head=lower.indexOf('>',start),end=lower.indexOf("</script",head);
            if(head<0||end<0||end>html.length())break;
            if(head-start<512&&end-head<262144&&lower.substring(start,head).contains("application/ld+json")){
                try(android.util.JsonReader reader=new android.util.JsonReader(new StringReader(html.substring(head+1,end)))){
                    walk(reader,base,out,0,"");
                }catch(Exception ignored){}
            }
            start=end+8;
        }
    }
    static void walk(android.util.JsonReader r,URI base,Map<String,String> out,int depth,String field)throws Exception{
        if(depth>18||out.size()>=LIMIT)throw new IOException();
        android.util.JsonToken token=r.peek();
        if(token==android.util.JsonToken.BEGIN_ARRAY){
            r.beginArray();while(r.hasNext())walk(r,base,out,depth+1,field);r.endArray();
        }else if(token==android.util.JsonToken.BEGIN_OBJECT){
            r.beginObject();
            while(r.hasNext()){
                String k=r.nextName();
                if("publisher".equals(k)||"author".equals(k)||"logo".equals(k))r.skipValue();
                else walk(r,base,out,depth+1,"image".equals(field)&&"url".equals(k)?"image":k);
            }
            r.endObject();
        }else if(token==android.util.JsonToken.STRING&&("image".equals(field)||"thumbnailUrl".equals(field)||"contentUrl".equals(field))){
            String value=r.nextString();
            if(value.isEmpty()||value.length()>8192)return;
            try{
                URI u=base.resolve(value);
                if(!allowed(u))return;
                if(u.getPath().toLowerCase(Locale.ROOT).endsWith(".mp4"))out.put(u.toString(),"Video");
                else if(image(u.toString())||!"contentUrl".equals(field))out.put(u.toString(),"Image");
            }catch(IllegalArgumentException ignored){}
        }else r.skipValue();
    }
    static LinkedHashMap<String,String> inspect(String link)throws Exception{
        LinkedHashMap<String,String> out=new LinkedHashMap<String,String>();
        String community=SocialPost.youtube(link);
        if(community!=null)return SocialPost.load(community);
        String post=InstagramPost.code(link);
        if(post!=null){
            try{
                LinkedHashMap<String,String> slides=InstagramPost.load(post);
                if(!slides.isEmpty())return slides;
            }catch(Exception ignored){}
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
        }
        String id=videoId(link);
        if(id!=null){
            for(String size:new String[]{"maxresdefault","sddefault","hqdefault","mqdefault"}){
                String address="https://i.ytimg.com/vi/"+id+"/"+size+".jpg";
                try{
                    HttpsURLConnection c=get(address);
                    try{if(String.valueOf(c.getContentType()).startsWith("image/"))out.put(address,"Thumbnail · "+size.replace("default","").toUpperCase(Locale.ROOT));}
                    finally{c.disconnect();}
                }catch(IOException ignored){}
                if(Thread.currentThread().isInterrupted())break;
            }
            return out;
        }
        HttpsURLConnection c=get(link);
        try{
            String type=String.valueOf(c.getContentType()).toLowerCase(Locale.ROOT);
            if(type.startsWith("image/")||image(link)&&type.startsWith("application/octet-stream"))out.put(link,"Image");
            else if(type.startsWith("video/mp4"))out.put(link,"Video");
            else if(type.contains("html")){
                try(InputStream in=c.getInputStream()){
                    byte[] b=new byte[HTML];int n,p=0;
                    while(p<b.length&&(n=in.read(b,p,b.length-p))>0)p+=n;
                    String html=new String(b,0,p,"UTF-8");
                    if(SocialPost.fbPost(link)&&html.contains("id=\"login_form\"")&&!html.contains("og:image"))throw new IOException("Facebook login required");
                    parse(html,c.getURL().toURI(),out);structured(html,c.getURL().toURI(),out);
                    if(SocialPost.fbPost(link))SocialPost.facebookPhotos(html,out);
                    if(redditPost(link)){
                        if(html.contains("js_challenge"))throw new IOException("Reddit verification required");
                        redditPhotos(html,c.getURL().toURI(),out);
                    }
                }
            }
        }finally{c.disconnect();}
        return out;
    }
}
