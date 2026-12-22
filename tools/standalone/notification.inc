    static volatile String failureReason="",failedSource;
    static volatile boolean hasSaved;
    private String format, savedName;
    private long savedBytes;
    private int count,total;
    Notification note(String text,boolean running){
        boolean success=count>0;
        int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        Intent screen=new Intent(this,FlowActivity.class).setAction(!running&&success?"flowsave.library":"flowsave.download")
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent open=PendingIntent.getActivity(this,running?201:202,screen,flags);
        String title=running?text:cancelled?"Download stopped":!success?"Download failed":
            count<total?count+" of "+total+" saved":count==1?"Download complete":count+" downloads complete";
        String body=running?details:!cancelled&&!success&&!failureReason.isEmpty()?failureReason:success&&total==1?savedName.replace('_',' '):text;
        String extra=running?source:success&&total==1?android.text.format.Formatter.formatFileSize(this,savedBytes)
            +"  ·  "+(tree.isEmpty()?"Downloads / FlowSave":"Selected folder"):success?"View saved files":cancelled?"Transfer cancelled":"Tap to view details";
        Notification.Builder b=new Notification.Builder(this,"files").setContentTitle(title)
            .setCategory(running?Notification.CATEGORY_PROGRESS:success?Notification.CATEGORY_STATUS:Notification.CATEGORY_ERROR)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setColor(success&&!running?0xff008566:0xffb87900)
            .setSmallIcon(running?android.R.drawable.stat_sys_download:success?android.R.drawable.stat_sys_download_done:android.R.drawable.stat_notify_error)
            .setContentText(body).setSubText(format).setStyle(new Notification.BigTextStyle().bigText(body+"\n"+extra))
            .setContentIntent(open).setOngoing(running).setAutoCancel(!running).setOnlyAlertOnce(true);
        if(running){
            Intent stop=new Intent(this,Transfer.class).setAction("stop").putExtra("job",started);
            b.setProgress(100,Math.max(0,percent),percent<0).setUsesChronometer(true)
                .setWhen(System.currentTimeMillis()-(SystemClock.elapsedRealtime()-started))
                .addAction(android.R.drawable.ic_delete,"Cancel",PendingIntent.getService(this,203,stop,flags));
            if(Build.VERSION.SDK_INT>=31)b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }else if(success)b.addAction(android.R.drawable.ic_menu_view,"Open library",open);
        return b.build();
    }
