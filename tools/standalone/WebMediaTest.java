package com.my.newproject59;
import java.util.*;
import java.net.*;
import java.io.*;
public class WebMediaTest {
    static int checks;
    static void check(boolean b){if(!b)throw new AssertionError("Case "+(checks+1));checks++;}
    public static void main(String[] args)throws Exception{
        check(WebMedia.image("https://cdn.example/path/photo.JPG?key=x"));
        check(WebMedia.image("https://x.io/abc.webp#x"));
        check(!WebMedia.image("https://x.io/a.jpg.html"));
        check(!WebMedia.image("https://x.io/a.mp4"));
        String id="Nkmwkje7z50";
        for(String s:new String[]{"https://youtu.be/"+id+"?t=20","https://youtube.com/shorts/"+id+"?si=Z","https://www.youtube.com/watch?t=1&v="+id,"https://m.youtube.com/embed/"+id})
            check(id.equals(WebMedia.videoId(s)));
        check(WebMedia.videoId("https://notyoutube.com/watch?v="+id)==null);
        check(WebMedia.videoId("https://youtu.be/a")==null);
        for(String s:new String[]{"file:///tmp/x","javascript:alert(1)","https://example.net:888/a","http://example.com","https://x:y@example.com/a","https://localhost/path"})check(!WebMedia.allowed(new URI(s)));
        check(WebMedia.allowed(new URI("https://example.com/x.jpg")));
        Map<String,String> m=new LinkedHashMap<String,String>();
        URI base=new URI("https://example.com/post/");
        WebMedia.parse("<meta property='og:image' content='/a.png?x=1&amp;y=2'><META CONTENT='b.jpg' property='og:image'><meta property='og:video' content='c.mp4'><meta property='og:image' content='b.jpg'><meta property='og:image' content='file:///tmp/fake'>",base,m);
        check(m.size()==3);
        check(m.containsKey("https://example.com/a.png?x=1&y=2"));
        check("Video".equals(m.get("https://example.com/post/c.mp4")));
        for(int i=0;i<35;i++)WebMedia.parse("<meta name='twitter:image' content='/image"+i+"'>",base,m);
        check(m.size()==20);
        check(!WebMedia.image("https://www.example.com/share?file=image.jpg"));
        m.clear();
        WebMedia.structured("<script type='application/ld+json'>{\"image\":[\"/photo1.jpg\",\"/photo2.png\"],\"video\":{\"contentUrl\":\"/movie.mp4\"},\"publisher\":{\"image\":\"/logo.png\"}}</script>",base,m);
        check(m.size()==3);
        check("Video".equals(m.get("https://example.com/movie.mp4")));
        WebMedia.structured("<script type='application/ld+json'>[invalid</script>",base,m);
        check(m.size()==3);
        check(WebMedia.kind(new byte[5],5).equals(""));
        for(String[] pair:new String[][]{{"GIF89a000000","gif"},{"RIFF0000WEBP","webp"},{"0000ftypmp42","mp4"},{"0000ftypheic","heic"},{"0000ftypavif","avif"},{"<html>denied",""},{"0000ftypM4A ",""}})
            check(pair[1].equals(WebMedia.kind(pair[0].getBytes("UTF-8"),12)));
        for(String s:args){
            if(s.startsWith("https://")){
                try{System.out.println(s+" => "+WebMedia.inspect(s));}catch(Exception e){System.out.println(e.toString());}
            }else{
                byte[] b=new byte[12];
                try(DataInputStream input=new DataInputStream(new FileInputStream(s))){input.readFully(b);}
                check(s.endsWith("."+WebMedia.kind(b,12)));
            }
        }
        System.out.println("Passed "+checks+" checks");
    }
}
