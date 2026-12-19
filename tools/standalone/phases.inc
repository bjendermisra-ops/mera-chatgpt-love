    static volatile long started;
    static volatile String source="",details="";
    static volatile int percent=-1;
    private long linkStart,firstTrack,processing;
    String timings(){
        if(firstTrack==0)return "";
        long end=SystemClock.elapsedRealtime();
        long finish=processing==0?end:processing;
        return String.format(Locale.ROOT,"Setup %.1fs  ·  Transfer %.1fs  ·  Finish %.1fs%n",
            (firstTrack-linkStart)/1000.0,(finish-firstTrack)/1000.0,(end-finish)/1000.0);
    }
    void stage(String title,int value,String detail){
        boolean changed=!title.equals(message);
        percent=value;details=detail;message=title;
        long now=SystemClock.elapsedRealtime();
        if(firstTrack==0&&(value>=0||title.equals("Starting transfer")))firstTrack=now;
        if(firstTrack!=0&&processing==0&&(title.startsWith("Processing")||title.startsWith("Combining")||title.startsWith("Verifying")))processing=now;
        if(changed||now-last>=1000){
            last=now;
            manager.notify(12,note(title+(value>=0?"   "+value+"%":""),true));
        }
    }
