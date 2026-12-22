package com.my.newproject59;

import android.content.Context;
import android.system.Os;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;

final class MediaRuntime {
    private final File root,bin;
    private final Context context;
    private static volatile Process current;
    private static final Pattern progress=Pattern.compile("\\[download\\]\\s+([0-9]+(?:[.][0-9]+)?)%");
    private static MediaRuntime instance;
    static synchronized MediaRuntime open(Context c)throws Exception {
        if(instance==null)instance=new MediaRuntime(c.getApplicationContext());
        return instance;
    }
    private MediaRuntime(Context c) throws Exception {
        context=c;
        File[] previous=c.getCacheDir().listFiles();
        if(previous!=null)for(File f:previous)if(f.getName().startsWith("review-")&&f.getName().endsWith(".json"))f.delete();
        bin=new File(c.getApplicationInfo().nativeLibraryDir);
        root=new File(c.getNoBackupFilesDir(),android.os.Process.is64Bit()?"media-v15":"media-v15-32");
        for(String name:new String[]{"libpython.so","libffmpeg.so","libffprobe.so","libqjs.so"})
            if(!new File(bin,name).canExecute())throw new Exception("Missing native runtime");
        if(!new File(root,"ready").isFile()){
            if(!root.isDirectory()&&!root.mkdirs())throw new IOException();
            unpack("python");unpack("ffmpeg");
            try(InputStream in=c.getAssets().open("media.pyz")){copy(in,new File(root,"media.pyz"));}
            if(!new File(root,"ready").createNewFile())throw new IOException();
        }
    }
    private void copy(InputStream in,File dst)throws IOException{
        try(OutputStream out=new BufferedOutputStream(new FileOutputStream(dst))){
            byte[] buf=new byte[32768];int n;
            while((n=in.read(buf))!=-1)out.write(buf,0,n);
        }
    }
    private void unpack(String id)throws Exception{
        File dir=new File(root,id);
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
        String prefix=dir.getCanonicalPath()+"/";
        Set<String> aliases=new HashSet<String>();
        try(BufferedReader r=new BufferedReader(new InputStreamReader(context.getAssets().open(id+".links"),"UTF-8"))){
            String line;
            while((line=r.readLine())!=null)aliases.add(line);
        }
        try(ZipInputStream z=new ZipInputStream(new BufferedInputStream(context.getAssets().open(id+".zip")))){
            ZipEntry e;
            while((e=z.getNextEntry())!=null){
                if(Transfer.cancelled)throw new InterruptedException();
                if(e.isDirectory())continue;
                File dst=new File(dir,e.getName());
                if(!dst.getCanonicalPath().startsWith(prefix))throw new IOException();
                File parent=dst.getParentFile();
                if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException();
                if(aliases.contains(e.getName())){
                    ByteArrayOutputStream b=new ByteArrayOutputStream();int ch;
                    while((ch=z.read())!=-1)b.write(ch);
                    String target=b.toString("UTF-8");
                    if(!new File(parent,target).getCanonicalPath().startsWith(prefix))throw new IOException();
                    dst.delete();
                    Os.symlink(target,dst.getPath());
                }else copy(z,dst);
            }
        }
    }
    static void cancel(){Process p=current;if(p!=null)p.destroy();}
    static class Request {
        final String url;
        final List<String> args=new ArrayList<String>();
        Request(String link){url=link;}
        Request addOption(String... values){Collections.addAll(args,values);return this;}
    }
    interface Listener {void update(String title,int percent,String detail);}
    static final class Scan extends Request implements Runnable {
        volatile boolean stopped;
        private volatile Process child;
        Scan(String link){super(link);}
        public void run(){
            stopped=true;
            Process p=child;
            if(p!=null)p.destroyForcibly();
        }
        void attach(Process p){
            child=p;
            if(stopped)run();
        }
    }
    private volatile String lastLink,metadata;
    private volatile long expires;
    private boolean valid(String url){
        return metadata!=null&&url.equals(lastLink)&&android.os.SystemClock.elapsedRealtime()<expires;
    }
    synchronized String probe(Scan req)throws Exception{
        if(valid(req.url))return metadata;
        req.addOption("--no-playlist","--playlist-items","1","--dump-json","--no-update","--socket-timeout","10","--retries","0","--extractor-retries","0");
        String json=execute(req,null,null);
        if(!req.stopped&&json.length()>2&&json.length()<3000000){
            org.json.JSONObject data=new org.json.JSONObject(json);
            if(data.optJSONArray("formats")!=null&&!data.optBoolean("is_live",false)&&"video".equals(data.optString("_type","video"))){
                metadata=json;lastLink=req.url;expires=android.os.SystemClock.elapsedRealtime()+90000;
                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable(){
                    public void run(){if(android.os.SystemClock.elapsedRealtime()>=expires){metadata=null;lastLink=null;}}
                },91000);
            }
        }
        return json;
    }
    synchronized String run(Request request,Listener listener)throws Exception{
        android.content.SharedPreferences prefs=context.getSharedPreferences("save",0);
        int cap=prefs.getInt("rate",0);
        if(cap>0)request.addOption("--limit-rate",cap+"K");
        android.net.ConnectivityManager cm=(android.net.ConnectivityManager)context.getSystemService("connectivity");
        int workers=prefs.getInt(cm.isActiveNetworkMetered()?"mobile":"wifi",cm.isActiveNetworkMetered()?2:4);
        request.addOption("--concurrent-fragments",String.valueOf(Math.max(1,Math.min(6,workers))));
        if(!valid(request.url))return execute(request,listener,null);
        File f=File.createTempFile("review-",".json",context.getCacheDir());
        try{
            String json=metadata;
            if(json==null)return execute(request,listener,null);
            metadata=null;lastLink=null;
            try(OutputStream os=new FileOutputStream(f)){os.write(json.getBytes("UTF-8"));}
            listener.update("Opening selected format",-1,"Using recently checked media details");
            return execute(request,listener,f);
        }finally{f.delete();}
    }
    private String execute(Request request,Listener listener,File snapshot)throws Exception{
        boolean scan=listener==null;
        String result="";
        List<String> args=new ArrayList<String>();
        Collections.addAll(args,bin+"/libpython.so",root+"/media.pyz","--ignore-config","--cache-dir",new File(context.getCacheDir(),"media-tools").getAbsolutePath(),"--newline",
            "--js-runtimes","quickjs:"+bin+"/libqjs.so","--ffmpeg-location",bin+"/libffmpeg.so");
        args.addAll(request.args);
        if(snapshot==null){args.add("--");args.add(request.url);}
        else{args.add("--load-info-json");args.add(snapshot.getAbsolutePath());}
        ProcessBuilder builder=new ProcessBuilder(args).redirectErrorStream(true);
        Map<String,String> env=builder.environment();
        env.put("LD_LIBRARY_PATH",root+"/python/usr/lib:"+root+"/ffmpeg/usr/lib");
        env.put("SSL_CERT_FILE",root+"/python/usr/etc/tls/cert.pem");
        env.put("PYTHONHOME",root+"/python/usr");
        env.put("HOME",root.toString());env.put("TMPDIR",context.getCacheDir().toString());
        env.put("PATH",env.get("PATH")+":"+bin);
        if(Transfer.cancelled)throw new InterruptedException();
        Scan job=scan?(Scan)request:null;
        if(scan&&(job.stopped||Transfer.busy))throw new InterruptedException();
        Process p=builder.start();
        current=p;if(scan)job.attach(p);
        String error="";
        try(BufferedReader lines=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"))){
            if(Transfer.cancelled)throw new InterruptedException();
            String line;
            while((line=lines.readLine())!=null){
                if(Transfer.cancelled)throw new InterruptedException();
                if(scan&&line.startsWith("{")&&line.endsWith("}")&&line.length()<3000000)result=line;
                if(!scan)event(line,listener);
                if(line.startsWith("ERROR:"))error=line;
            }
            if(p.waitFor()!=0)throw new Exception(error);
            return result;
        }finally{if(scan)job.child=null;current=null;p.destroy();}
    }
    static void event(String line,Listener listener){
        Matcher m=progress.matcher(line);
        if(m.find()){
            int n=Math.min(100,Math.round(Float.parseFloat(m.group(1))));
            String stats=line.substring(m.end()).trim();
            listener.update("Downloading track",n,stats.matches("[0-9a-zA-Z .:/~%()_-]{1,90}")?stats:"Receiving media data");
        }else if(line.startsWith("[Merger]"))listener.update("Combining video and audio",-1,"Creating one playable file");
        else if(line.startsWith("[ExtractAudio]"))listener.update("Processing audio",-1,"Preparing the audio file on this device");
        else if(line.startsWith("[VideoConvertor]")||line.startsWith("[VideoRemuxer]"))listener.update("Processing video",-1,"Preparing the video file on this device");
        else if(line.startsWith("[download] Destination:"))listener.update("Starting transfer",-1,"Waiting for the first bytes of this track");
        else if(line.startsWith("[info]")&&line.contains("Downloading"))listener.update("Opening media stream",-1,"Connecting to the selected format");
        else if(line.startsWith("[youtube]")&&line.contains("Downloading"))listener.update("Finding media streams",-1,"Looking up video quality and audio on YouTube");
        else if(line.contains("Retrying"))listener.update("Retrying connection",-1,"The source did not respond. Trying again.");
    }
}
