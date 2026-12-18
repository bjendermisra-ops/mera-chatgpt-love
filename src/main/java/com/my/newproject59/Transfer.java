package com.my.newproject59;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import java.io.*;
import java.util.Locale;
import com.yausername.youtubedl_android.*;
import com.yausername.ffmpeg.FFmpeg;

public class Transfer extends Service {
    static volatile boolean busy;
    static volatile String message="Ready";
    private NotificationManager manager;
    private long last;
    private String tree="";
    static volatile String report="";
    static volatile boolean cancelled;
    static volatile String active;
    static void cancel(){
        cancelled=true;
        final String id=active;
        if(id!=null)new Thread(()->{
            try{YoutubeDL.getInstance().destroyProcessById(id);}catch(Exception ignored){}
        }).start();
    }
    @Override public void onTimeout(int startId,int type){
        cancel();stopForeground(true);stopSelf();
    }
    public IBinder onBind(Intent i){return null;}
    Notification note(String text,boolean running){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,"files").setContentTitle("FlowSave")
            .setSmallIcon(android.R.drawable.stat_sys_download).setContentText(text).setContentIntent(open)
            .setOngoing(running).setAutoCancel(!running).setOnlyAlertOnce(true).build();
    }
    public int onStartCommand(Intent intent,int flags,int id){
        if(busy)return START_NOT_STICKY;
        busy=true;
        tree=intent.getStringExtra("tree");
        if(tree==null)tree="";
        manager=getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel("files","Transfers",NotificationManager.IMPORTANCE_LOW));
        message="Preparing download…";
        startForeground(12,note(message,true));
        cancelled=false;report="";
        new Thread(()->{
            int saved=0;
            String summary;
            File folder=new File(getCacheDir(),"transfer");
            try{
                java.util.ArrayList<String> urls=Links.parse(intent.getStringExtra("url"));
                int mode=intent.getIntExtra("mode",0);
                YoutubeDL dl=YoutubeDL.getInstance();
                // The library caches its bundled script across APK upgrades.
                File cached=new File(getNoBackupFilesDir(),"youtubedl-android/yt-dlp/yt-dlp");
                if(!getSharedPreferences("engine",0).getBoolean("v3",false)){
                    if(cached.exists()&&!cached.delete())throw new IOException();
                }
                dl.init(getApplicationContext());
                getSharedPreferences("engine",0).edit().putBoolean("v3",true).apply();
                FFmpeg.getInstance().init(getApplicationContext());
                for(int i=0;i<urls.size()&&!cancelled;i++){
                    String link=urls.get(i);
                    String prefix=(i+1)+"/"+urls.size()+"  "+java.net.URI.create(link).getHost();
                    active=java.util.UUID.randomUUID().toString();
                    try{
                        clear(folder);
                        if(!folder.mkdir())throw new IOException();
                        String name=download(dl,folder,mode,link,prefix,active);
                        report+=prefix+"  ✓  "+name+"\n";
                        saved++;
                    }catch(Exception e){
                        report+=prefix+"  ·  "+(cancelled?"Cancelled":Links.failure(e))+"\n";
                    }finally{active=null;clear(folder);}
                }
                summary=(cancelled?"Stopped · ":"")+saved+"/"+urls.size()+" saved in "+(tree.isEmpty()?"Downloads / FlowSave":"chosen folder");
            }catch(Exception e){summary="Cannot start · "+Links.failure(e);}
            final String status=summary;
            new Handler(getMainLooper()).post(()->{
                message=status;busy=false;stopForeground(true);manager.notify(13,note(status,false));stopSelf();
            });
        },"media-worker").start();
        return START_NOT_STICKY;
    }
    String download(YoutubeDL dl,File folder,int mode,String link,String prefix,String id)throws Exception {
        YoutubeDLRequest req=new YoutubeDLRequest(link);
        req.addOption("--no-playlist").addOption("--playlist-items","1")
            .addOption("--socket-timeout","20").addOption("--retries","2")
            .addOption("--no-update").addOption("--restrict-filenames")
            .addOption("-o",new File(folder,"%(title).80s-%(id).36s.%(ext)s").getPath());
        if(mode==6) req.addOption("-f","bv*[ext=mp4]+ba[ext=m4a]/b[ext=mp4]/bv*+ba/b").addOption("--recode-video","mp4");
        else if(mode>=4) req.addOption("-f","ba/b").addOption("-x").addOption("--audio-format",mode==4?"mp3":"m4a");
        else {
            String cap=mode==0?"":"[height<=?"+new int[]{0,1080,720,480}[mode]+"]";
            req.addOption("-f","bv*"+cap+"+ba/b"+cap+"/ba");
        }
        message=prefix+"  ·  Checking…";
        manager.notify(12,note(message,true));
        if(cancelled)throw new InterruptedException();
        dl.execute(req,id,false,(progress,eta,line)->{
            if(progress>=0&&SystemClock.elapsedRealtime()-last>1000){
                last=SystemClock.elapsedRealtime();
                message=prefix+"  ·  "+Math.round(progress)+"%";
                manager.notify(12,note(message,true));
            }
            return kotlin.Unit.INSTANCE;
        });
        if(cancelled)throw new InterruptedException();
        File[] files=folder.listFiles(f->f.isFile()&&f.length()>0&&f.getName().toLowerCase(Locale.ROOT)
            .matches(".+\\.(mp4|mkv|webm|mp3|m4a|ogg|opus|flac|mov|avi|wav|aac|m4v|ts|flv|3gp|ogv)"));
        if(files==null||files.length!=1)throw new IOException();
        if(mode==6&&!files[0].getName().toLowerCase(Locale.ROOT).endsWith(".mp4"))throw new IOException();
        message="Saving file…";
        publish(files[0]);
        return files[0].getName();
    }
    void clear(File dir){
        File[] files=dir.listFiles();
        if(files!=null)for(File f:files)f.delete();
        dir.delete();
    }
    void publish(File f)throws IOException{
        ContentResolver cr=getContentResolver();
        ContentValues values=new ContentValues();
        values.put("_display_name",f.getName());
        String mime=android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.getName().substring(f.getName().lastIndexOf('.')+1));
        values.put("mime_type",mime==null?"application/octet-stream":mime);
        values.put("relative_path","Download/FlowSave");
        values.put("is_pending",1);
        Uri uri;
        if(tree.isEmpty())uri=cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
        else{
            Uri root=Uri.parse(tree);
            Uri parent=android.provider.DocumentsContract.buildDocumentUriUsingTree(root,android.provider.DocumentsContract.getTreeDocumentId(root));
            uri=android.provider.DocumentsContract.createDocument(cr,parent,values.getAsString("mime_type"),f.getName());
        }
        if(uri==null)throw new IOException();
        try{
            try(InputStream in=new FileInputStream(f);OutputStream out=cr.openOutputStream(uri)){
                if(out==null)throw new IOException();
                byte[] block=new byte[65536];int n;
                while((n=in.read(block))!=-1)out.write(block,0,n);
            }
            if(!tree.isEmpty())return;
            values.clear();values.put("is_pending",0);
            if(cr.update(uri,values,null,null)!=1)throw new IOException();
        }catch(Exception e){try{if(tree.isEmpty())cr.delete(uri,null,null);else android.provider.DocumentsContract.deleteDocument(cr,uri);}catch(Exception ignored){}throw new IOException(e);}
    }
}
