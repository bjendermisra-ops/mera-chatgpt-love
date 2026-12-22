    static volatile Intent retry;
    static volatile long retryUntil;
    static Intent retryIntent(){
        if(SystemClock.elapsedRealtime()>retryUntil)return null;
        Intent i=retry;
        return i==null?null:new Intent(i);
    }
    static boolean transientFailure(Exception e){
        return e instanceof java.net.SocketTimeoutException||e instanceof java.net.SocketException||
            e instanceof java.net.UnknownHostException||e instanceof java.io.EOFException||
            String.valueOf(e.getMessage()).matches("HTTP (408|500|502|503|504)|Incomplete file");
    }
    private String fetch(String link,File folder,String prefix)throws Exception{
        try{return importMedia(link,folder,prefix);}
        catch(Exception e){
            if(cancelled||!link.startsWith("https://")||!transientFailure(e))throw e;
            stage("Retrying connection",-1,"One more attempt after a network interruption");
            for(int j=0;j<8;j++){if(cancelled)throw new InterruptedException();Thread.sleep(120);}
            clear(folder);
            if(!folder.mkdir())throw new IOException();
            return importMedia(link,folder,prefix);
        }
    }
    void failedItems(Intent original,boolean importing,java.util.ArrayList<String> failed){
        if(failed.isEmpty()||cancelled)return;
        final Intent request=new Intent(original);
        if(importing)request.putStringArrayListExtra("media",new java.util.ArrayList<String>(failed));
        else request.putExtra("url",android.text.TextUtils.join("\n",failed));
        retryUntil=SystemClock.elapsedRealtime()+300000;
        retry=request;
        new Handler(getMainLooper()).postDelayed(new Runnable(){public void run(){
            if(retry==request)retry=null;
        }},300000);
    }
    void notifySafe(int id,String title,boolean running){
        try{manager.notify(id,note(title,running));}catch(RuntimeException ignored){}
    }
