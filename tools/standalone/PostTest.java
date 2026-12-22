package com.my.newproject59;
import java.io.*;
import java.util.*;

public class PostTest {
    static int count;
    static void check(boolean ok){if(!ok)throw new AssertionError("Failure at "+(count+1));count++;}
    public static void main(String[] args)throws Exception{
        String id="UgkxKo0zKowqBKWrSFJcaBSqfljWmm09fASE";
        check(id.equals(SocialPost.youtube("https://youtube.com/post/"+id+"?si=example")));
        check(id.equals(SocialPost.youtube("https://www.youtube.com/@name/community?lb="+id)));
        check(SocialPost.youtube("https://otheryoutube.com/post/"+id)==null);
        check(SocialPost.youtube("https://www.youtube.com/watch?v=a")==null);
        check(SocialPost.fbPost("https://www.facebook.com/share/p/18uF9e9mHa/"));
        check(!SocialPost.fbPost("https://www.facebook.com/reel/123"));
        check(SocialPost.login(java.net.URI.create("https://www.facebook.com/login/?next=example")));
        check(!SocialPost.login(java.net.URI.create("https://otherfacebook.com/login/")));
        check(SocialPost.parse("{\"backstagePostRenderer\":{\"postId\":\"abc\"",id).isEmpty());
        check(SocialPost.unquote("\\x22postId\\x22").equals("\"postId\""));
        String path="https://scontent.xx.fbcdn.net/v/t39.30808-6/";
        LinkedHashMap<String,String> album=new LinkedHashMap<String,String>();
        album.put(path+"a.jpg","Image");
        String html="<img src='"+path+"a.jpg?size=60'><img src='"+path+"b.jpg'></article><img src='"+path+"other.jpg'>";
        SocialPost.facebookPhotos(html,album);
        check(album.size()==2&&album.containsKey(path+"b.jpg"));
        album.clear();album.put(path+"different.jpg","Image");
        SocialPost.facebookPhotos(html,album);
        check(album.size()==1);
        if(args.length>0){
            InstagramPost.Slides slides;
            try(Reader reader=new InputStreamReader(new FileInputStream(args[0]),"UTF-8")){slides=SocialPost.read(reader,id);}
            check(slides.size()==10);check(slides.previews.size()==10);
            int n=0;
            for(String url:slides.keySet()){
                check(slides.get(url).startsWith("Photo  "+(++n)+" / 10"));
                check(!url.equals(slides.previews.get(url)));
            }
            try(Reader reader=new InputStreamReader(new FileInputStream(args[0]),"UTF-8")){check(SocialPost.read(reader,"different").isEmpty());}
        }
        System.out.println(count+" post checks passed");
    }
}
