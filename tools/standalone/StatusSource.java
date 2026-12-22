package com.my.newproject59;

/** Resolve storage document IDs by exact path, independent of the active tab. */
final class StatusSource {
    static final String[] PKG={"com.whatsapp","com.whatsapp.w4b"};
    static final String[] NAME={"WhatsApp","WhatsApp Business"};
    static final String AUTH="com.android.externalstorage.documents";
    static String path(int account){
        return "Android/media/"+PKG[account]+"/"+NAME[account]+"/Media";
    }
    static int choose(int mask,int preferred){
        if(mask==3)return preferred==1?1:0;
        return mask==1?0:mask==2?1:-1;
    }
    static int owner(String authority,String id){
        if(!AUTH.equals(authority)||id==null)return -1;
        int colon=id.indexOf(':');
        if(colon<=0||!id.substring(0,colon).matches("[A-Za-z0-9_-]+"))return -1;
        String p=id.substring(colon+1);
        if(p.endsWith("/.Statuses"))p=p.substring(0,p.length()-10);
        for(int i=0;i<2;i++)if(p.equals(path(i))||p.equals(NAME[i]+"/Media"))return i;
        return -1;
    }
    static boolean child(String parent,String document){
        if(document==null||!document.startsWith(parent+"/"))return false;
        String name=document.substring(parent.length()+1);
        return !name.isEmpty()&&!name.startsWith(".")&&!name.contains("/")&&!name.contains("\\");
    }
    static String[] route(String[] old,int[] owner){
        String[] next={"",""};
        for(int i=0;i<2;i++)if(owner[i]==i)next[i]=old[i];
        for(int i=0;i<2;i++)if(owner[i]==1-i&&next[1-i].isEmpty())next[1-i]=old[i];
        return next;
    }
}
