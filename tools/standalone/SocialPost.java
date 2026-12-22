package com.my.newproject59;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;
import javax.net.ssl.HttpsURLConnection;

final class SocialPost {
    static boolean facebook(URI u){
        String h=u.getHost();
        return h!=null&&h.matches("(?i)([a-z0-9-]+[.])*facebook[.]com");
    }
    static boolean login(URI u){
        return facebook(u)&&u.getPath().matches("(?i)^/(login([.]php)?|checkpoint|recover)(/.*)?$");
    }
    static boolean fbPost(String s){
        try{
            URI u=new URI(s);
            return WebMedia.allowed(u)&&facebook(u)&&u.getPath().matches("(?i)^/(share/p/[^/]+/?|story[.]php|permalink[.]php|photo([.]php|/.*)?|[^/]+/(posts|photos)/.+|groups/[^/]+/(posts|permalink)/.+)$");
        }catch(Exception e){return false;}
    }
    static String youtube(String s){
        try{
            URI u=new URI(s);
            if(!WebMedia.allowed(u)||!u.getHost().matches("(?i)(www[.]|m[.])?youtube[.]com"))return null;
            Matcher m=Pattern.compile("^/post/([A-Za-z0-9_-]{10,90})/?$").matcher(u.getPath());
            if(m.matches())return m.group(1);
            if(u.getRawQuery()!=null&&u.getPath().matches("/.*community/?")){
                for(String part:u.getRawQuery().split("&"))if(part.matches("lb=[A-Za-z0-9_-]{10,90}"))return part.substring(3);
            }
        }catch(Exception ignored){}
        return null;
    }
    static boolean gallery(String s){return youtube(s)!=null||fbPost(s)||InstagramPost.code(s)!=null;}
    static String name(String link){
        return youtube(link)!=null?"YouTube":fbPost(link)?"Facebook":InstagramPost.code(link)!=null?"Instagram":"Source";
    }
    static String image(JSONObject item){
        if(item==null)return null;
        String s=item.optString("url","");
        try{
            URI u=new URI(s);
            if(WebMedia.allowed(u)&&u.getHost().matches("(?i)([a-z0-9-]+[.])+(ggpht[.]com|googleusercontent[.]com|ytimg[.]com)"))return s;
        }catch(Exception ignored){}
        return null;
    }
    static void add(InstagramPost.Slides result,JSONObject renderer,int index,int total){
        JSONObject pic=renderer==null?null:renderer.optJSONObject("image");
        JSONArray sizes=pic==null?null:pic.optJSONArray("thumbnails");
        String full=null,small=null;int best=0,diff=Integer.MAX_VALUE;
        for(int i=0;sizes!=null&&i<sizes.length();i++){
            JSONObject item=sizes.optJSONObject(i);String url=image(item);
            if(url==null)continue;
            int width=item.optInt("width",1);
            if(width>best){full=url;best=width;}
            if(width>0&&Math.abs(width-320)<diff){small=url;diff=Math.abs(width-320);}
        }
        if(full!=null&&!result.containsKey(full)){
            result.put(full,"Photo  "+index+" / "+total+"  ·  "+best+" px");
            if(small!=null&&!small.equals(full))result.previews.put(full,small);
        }
    }
    static int end(String s,int start){
        int depth=0;boolean quote=false;
        for(int i=start;i<s.length()&&i-start<384*1024;i++){
            char c=s.charAt(i);
            if(quote&&c=='\\'){i++;continue;}
            if(c=='"')quote=!quote;
            if(!quote){
                if((c=='{'||c=='[')&&++depth>40)return -1;
                if((c=='}'||c==']')&&--depth==0)return i+1;
            }
        }
        return -1;
    }
    static final Pattern POST=Pattern.compile("\"backstagePostRenderer\"\\s*:\\s*\\{");
    static InstagramPost.Slides parse(String html,String id){
        InstagramPost.Slides out=new InstagramPost.Slides();
        Matcher m=POST.matcher(html);
        for(int attempt=0;attempt<20&&m.find();attempt++)try{
            int pos=m.end()-1,limit=end(html,pos);
            if(limit<0)continue;
            JSONObject post=new JSONObject(html.substring(pos,limit));
            if(!id.equals(post.optString("postId")))continue;
            JSONObject attachment=post.optJSONObject("backstageAttachment");
            if(attachment==null)continue;
            JSONObject group=attachment.optJSONObject("postMultiImageRenderer");
            JSONArray list=group==null?null:group.optJSONArray("images");
            if(list==null)add(out,attachment.optJSONObject("backstageImageRenderer"),1,1);
            else for(int i=0;i<Math.min(WebMedia.LIMIT,list.length());i++){
                JSONObject slide=list.optJSONObject(i);
                if(slide!=null)add(out,slide.optJSONObject("backstageImageRenderer"),i+1,list.length());
            }
            if(!out.isEmpty())break;
        }catch(JSONException ignored){}
        return out;
    }
    // Keep only a rolling window, including when a renderer spans two buffers.
    static InstagramPost.Slides read(Reader reader,String id)throws IOException{
        char[] block=new char[32768];StringBuilder window=new StringBuilder();
        int n,read=0;
        while(read<3072*1024&&(n=reader.read(block))!=-1){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            window.append(block,0,n);read+=n;
            if(window.indexOf(id)>=0&&window.indexOf("backstageAttachment")>=0){
                InstagramPost.Slides result=parse(window.toString(),id);
                if(!result.isEmpty())return result;
            }
            if(window.length()>448*1024)window.delete(0,65536);
        }
        return parse(window.toString(),id);
    }
    static InstagramPost.Slides load(String id)throws Exception{
        HttpsURLConnection c=WebMedia.get("https://www.youtube.com/post/"+id);
        try(Reader reader=new InputStreamReader(c.getInputStream(),"UTF-8")){
            return read(reader,id);
        }finally{c.disconnect();}
    }
}
