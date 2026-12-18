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
        manager=getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel("files","Transfers",NotificationManager.IMPORTANCE_LOW));
        message="Preparing download…";
        startForeground(12,note(message,true));
        new Thread(()->{
            String result;
            File folder=new File(getCacheDir(),"transfer");
            try{
                clear(folder);
                if(!folder.mkdir())throw new IOException();
                YoutubeDL dl=YoutubeDL.getInstance();
                dl.init(getApplicationContext());
                FFmpeg.getInstance().init(getApplicationContext());
                int mode=intent.getIntExtra("mode",0);
                YoutubeDLRequest req=new YoutubeDLRequest(intent.getStringExtra("url"));
                req.addOption("--no-playlist").addOption("--playlist-items","1")
                    .addOption("--socket-timeout","20").addOption("--retries","2")
                    .addOption("--no-update").addOption("--restrict-filenames")
                    .addOption("-o",new File(folder,"%(title).80s-%(id).36s.%(ext)s").getPath());
                if(mode>=4) req.addOption("-f","ba/b").addOption("-x").addOption("--audio-format",mode==4?"mp3":"m4a");
                else {
                    String cap=mode==0?"":"[height<=?"+new int[]{0,1080,720,480}[mode]+"]";
                    req.addOption("-f","bv*"+cap+"+ba/b"+cap);
                }
                message="Checking source…";
                dl.execute(req,"file",false,(progress,eta,line)->{
                    if(progress>=0&&SystemClock.elapsedRealtime()-last>1000){
                        last=SystemClock.elapsedRealtime();
                        message="Downloading  "+Math.round(progress)+"%";
                        manager.notify(12,note(message,true));
                    }
                    return kotlin.Unit.INSTANCE;
                });
                File[] files=folder.listFiles(f->f.isFile()&&f.length()>0&&f.getName().toLowerCase(Locale.ROOT)
                    .matches(".+\\.(mp4|mkv|webm|mp3|m4a|ogg|opus|flac|mov|avi|wav|aac|m4v|ts|flv|3gp|ogv)"));
                if(files==null||files.length!=1)throw new IOException();
                message="Saving to Downloads…";
                publish(files[0]);
                result="Saved in Downloads / FlowSave · "+files[0].getName();
            }catch(Exception e){
                result=e instanceof IOException?"Cannot save. Check storage and media format.":"Download failed. Check connection, access or try another quality.";
            }finally{clear(folder);}
            final String status=result;
            new Handler(getMainLooper()).post(()->{
                message=status;busy=false;stopForeground(true);manager.notify(13,note(status,false));stopSelf();
            });
        },"media-worker").start();
        return START_NOT_STICKY;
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
        Uri uri=cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
        if(uri==null)throw new IOException();
        try{
            try(InputStream in=new FileInputStream(f);OutputStream out=cr.openOutputStream(uri)){
                if(out==null)throw new IOException();
                byte[] block=new byte[65536];int n;
                while((n=in.read(block))!=-1)out.write(block,0,n);
            }
            values.clear();values.put("is_pending",0);
            if(cr.update(uri,values,null,null)!=1)throw new IOException();
        }catch(Exception e){cr.delete(uri,null,null);throw new IOException(e);}
    }
}
