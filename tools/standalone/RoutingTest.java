package com.my.newproject59;
import java.util.*;
import org.json.*;

/** Host-side regression tests. Optional first argument is public embed HTML for the recorded post. */
public class RoutingTest {
    static int passed;
    static void check(boolean ok){
        if(!ok)throw new AssertionError("Case "+(passed+1));passed++;
    }
    public static void main(String[] args)throws Exception{
        String auth=StatusSource.AUTH;
        for(int p=0;p<=1;p++){
            check(StatusSource.choose(0,p)==-1);
            check(StatusSource.choose(1,p)==0);
            check(StatusSource.choose(2,p)==1);
            check(StatusSource.choose(3,p)==p);
            for(String vol:new String[]{"primary:","0BB3-A544:"})for(String suffix:new String[]{"","/.Statuses"}){
                String path=vol+StatusSource.path(p)+suffix;
                check(StatusSource.owner(auth,path)==p);
                check(StatusSource.owner(auth,vol+StatusSource.NAME[p]+"/Media"+suffix)==p);
                check(StatusSource.owner(auth,path+"/archive")==-1);
                check(StatusSource.owner("other",path)==-1);
            }
        }
        for(String path:new String[]{"primary:Android/media/com.whatsapp/WhatsApp Business/Media","primary:Android/media/com.whatsapp.w4b/WhatsApp/Media","primary:Other/Media","primary:Android/media/com.whatsapp/WhatsApp/Media/../Media","primary:.Statuses"})
            check(StatusSource.owner(auth,path)==-1);
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
            String[] old={"a","b"};int[] owners={i,j};
            String[] next=StatusSource.route(old,owners);
            for(int k=0;k<=1;k++){
                check(next[k].isEmpty()?(i!=k&&j!=k):owners[next[k].equals("a")?0:1]==k);
                if(owners[k]==k)check(next[k].equals(old[k]));
            }
        }
        String parent="primary:"+StatusSource.path(1)+"/.Statuses";
        check(StatusSource.child(parent,parent+"/pic.jpg"));
        for(String doc:new String[]{parent+"/../a",parent+"/.nomedia",parent+"/folder/a",parent+"2/a","primary:"+StatusSource.path(0)+"/.Statuses/pic.jpg"})check(!StatusSource.child(parent,doc));
        String code="DhQDq5SkTb-";
        check(code.equals(InstagramPost.code("https://www.instagram.com/p/"+code+"/?img_index=12")));
        check(InstagramPost.code("https://fakeinstagram.com/p/"+code)==null);
        check(InstagramPost.code("https://instagram.com/reel/"+code)==null);
        JSONArray edges=new JSONArray();
        for(int i=1;i<=15;i++){
            JSONObject node=new JSONObject().put("is_video",i==5).put(i==5?"video_url":"display_url","https://s.cdninstagram.com/"+i+(i==5?".mp4":".jpg"));
            edges.put(new JSONObject().put("node",node));
        }
        JSONObject post=new JSONObject().put("shortcode",code).put("edge_sidecar_to_children",new JSONObject().put("edges",edges));
        JSONObject root=new JSONObject().put("gql_data",new JSONObject().put("shortcode_media",post));
        String text=new JSONObject().put("contextJSON",root.toString()).toString();
        Map<String,String> list=InstagramPost.parse(text,code);
        check(list.size()==15);check("Video  5 / 15".equals(list.get("https://s.cdninstagram.com/5.mp4")));
        check(InstagramPost.parse(text,"other").isEmpty());
        check(InstagramPost.parse(text.substring(0,90),code).isEmpty());
        check(!InstagramPost.media("https://cdninstagram.com.example.net/1.jpg"));
        check(!InstagramPost.media("http://img.cdninstagram.com/1.jpg"));
        check(!InstagramPost.bounded(new String(new char[40]).replace((char)0,'[')));
        if(args.length>0){
            String html=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[0])),"UTF-8");
            Map<String,String> real=InstagramPost.parse(html,code);
            check(real.size()==15);int i=0;
            for(String value:real.values())check(value.equals("Photo  "+(++i)+" / 15"));
        }
        System.out.println(passed+" checks passed");
    }
}
