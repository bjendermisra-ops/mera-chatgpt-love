    static volatile long started;
    static volatile String source="",details="";
    static volatile int percent=-1;
    void stage(String title,int value,String detail){
        boolean changed=!title.equals(message);
        percent=value;details=detail;message=title;
        long now=SystemClock.elapsedRealtime();
        if(changed||now-last>=1000){
            last=now;
            manager.notify(12,note(title+(value>=0?"   "+value+"%":""),true));
        }
    }
