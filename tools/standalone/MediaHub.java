package com.my.newproject59;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

final class MediaHub {
    final FlowActivity.Home h;
    final FlowActivity a;
    final ExecutorService work=Executors.newSingleThreadExecutor();
    volatile int generation;
    int account,filter,offset;
    Future<?> job;
    static final class Session {
        String link;
        boolean loading;
        LinkedHashMap<String,String> found;
        LinkedHashSet<String> selection;
    }
    boolean loading;
    LinkedHashSet<String> selection=new LinkedHashSet<String>();
    Session snapshot(){
        Session s=new Session();s.link=link;s.loading=loading;s.found=found;
        s.selection=new LinkedHashSet<String>(selection);return s;
    }
    void restore(Session s){link=s.link;loading=s.loading;found=s.found;selection=s.selection;}
    String link="";
    LinkedHashMap<String,String> found=new LinkedHashMap<String,String>();
    MediaHub(FlowActivity.Home home){h=home;a=h.a;}
    void leave(){generation++;if(h.page==4)loading=false;if(job!=null)job.cancel(true);}
    boolean current(int token){return token==generation&&!a.isFinishing()&&!a.isDestroyed();}
    TextView hint(String s){return h.label(h.stack,s,14,h.muted,12);}
    void action(String s,boolean primary,Runnable r){h.add(h.stack,h.button(s,primary,r),12);}
    boolean refresh;int lastMask=-1;
    int installed(){
        int mask=0;
        for(int j=0;j<2;j++)try{
            android.content.pm.ApplicationInfo info=a.getPackageManager().getApplicationInfo(StatusSource.PKG[j],0);
            if(info.enabled&&(info.flags&android.content.pm.ApplicationInfo.FLAG_INSTALLED)!=0)mask|=1<<j;
        }catch(Exception ignored){}
        return mask;
    }
    int owner(String raw){
        try{
            Uri u=Uri.parse(raw);
            if(!"content".equals(u.getScheme())||!DocumentsContract.isTreeUri(u))return -1;
            return StatusSource.owner(u.getAuthority(),DocumentsContract.getTreeDocumentId(u));
        }catch(Exception e){return -1;}
    }
    String[] folders(){
        String[] old={h.prefs.getString("statuses0",""),h.prefs.getString("statuses1","")};
        String[] next=StatusSource.route(old,new int[]{owner(old[0]),owner(old[1])});
        if(!Arrays.equals(old,next))h.prefs.edit().putString("statuses0",next[0]).putString("statuses1",next[1]).apply();
        return next;
    }
    void picker(boolean folder){
        try{
            Intent i=new Intent(folder?Intent.ACTION_OPEN_DOCUMENT_TREE:Intent.ACTION_OPEN_DOCUMENT);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            if(folder){
                String app=StatusSource.path(account);
                i.putExtra(DocumentsContract.EXTRA_INITIAL_URI,DocumentsContract.buildDocumentUri("com.android.externalstorage.documents","primary:"+app));
            }else{
                i.setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true)
                    .putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/mp4"});
            }
            a.startActivityForResult(i,folder?51+account:53);
        }catch(Exception e){h.toast("System file picker unavailable");}
    }
    void result(int code,Intent data){
        try{
            if(code==53){
                LinkedHashMap<String,String> files=new LinkedHashMap<String,String>();
                ClipData clip=data.getClipData();
                int total=clip==null?1:clip.getItemCount();
                if(total>20){h.toast("Select up to 20 files");return;}
                for(int i=0;i<total;i++){
                    Uri u=clip==null?data.getData():clip.getItemAt(i).getUri();
                    if(u!=null&&"content".equals(u.getScheme()))files.put(u.toString(),"Selected file "+(i+1));
                }
                if(files.isEmpty()){h.toast("No readable files");return;}
                link="";found=new LinkedHashMap<String,String>();h.page(4);h.title("Manual selection");display(files,true);return;
            }
            account=code-51;offset=0;
            Uri u=data.getData();
            if(u==null||!DocumentsContract.isTreeUri(u))throw new IOException();
            if(owner(u.toString())!=account||(installed()&(1<<account))==0){
                h.toast("Wrong folder. Choose "+StatusSource.NAME[account]+" / Media or .Statuses");h.page(3);return;
            }
            ContentResolver cr=a.getContentResolver();
            cr.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);
            String key="statuses"+account,old=h.prefs.getString(key,"");
            h.prefs.edit().putString(key,u.toString()).apply();
            if(!old.isEmpty()&&!old.equals(u.toString())&&!old.equals(h.prefs.getString("statuses"+(1-account),""))&&!old.equals(h.prefs.getString("tree","")))
                try{cr.releasePersistableUriPermission(Uri.parse(old),1);}catch(Exception ignored){}
            h.page(3);
        }catch(Exception e){h.toast("Folder unavailable. Try selecting individual files.");}
    }
    void status(){
        h.title(h.tr("Status saver","स्टेटस सेव करें"));
        lastMask=installed();
        String[] routes=folders();
        int selected=StatusSource.choose(lastMask,h.prefs.getInt("activeStatus",0));
        if(selected!=account){offset=filter=0;account=selected;}
        if(account<0){
            hint("No enabled WhatsApp app detected in this Android profile.");
            action("Pick local files",false,new Runnable(){public void run(){picker(false);}});
            return;
        }
        if(lastMask==3){
            LinearLayout bar=h.row();h.add(h.stack,bar,14);
            for(int j=0;j<2;j++){
                final int k=j;
                h.flex(bar,h.button(j==0?"WhatsApp":"Business",account==j,new Runnable(){public void run(){
                    h.prefs.edit().putInt("activeStatus",k).apply();account=k;filter=offset=0;h.page(3);
                }}));
            }
        }else h.label(h.stack,StatusSource.NAME[account],20,h.white,14);
        final int source=account;
        final String folder=routes[source];
        hint(folder.isEmpty()?"Choose "+StatusSource.NAME[source]+" / Media or .Statuses.":"Connected to "+StatusSource.NAME[source]+" · .Statuses");
        h.option("Open "+StatusSource.NAME[source],"View updates, then return to refresh",new Runnable(){public void run(){
            try{
                Intent open=a.getPackageManager().getLaunchIntentForPackage(StatusSource.PKG[source]);
                if(open==null)throw new IOException();
                refresh=true;a.startActivity(open);
            }catch(Exception e){h.toast("App unavailable in this profile");}
        }});
        action(folder.isEmpty()?"Choose folder":"Change folder",folder.isEmpty(),new Runnable(){public void run(){picker(true);}});
        h.option("Pick files manually","Use this if the status folder is hidden",new Runnable(){public void run(){picker(false);}});
        if(folder.isEmpty())return;
        LinearLayout filters=h.row();h.add(h.stack,filters,12);
        for(int j=0;j<3;j++){
            final int k=j;h.flex(filters,h.button(new String[]{"All","Images","Videos"}[j],filter==j,new Runnable(){public void run(){filter=k;offset=0;h.page(3);}}));
        }
        final TextView state=hint("Reading local files…");
        final int token=generation,choice=filter;
        job=work.submit(new Runnable(){public void run(){
            try{
                if(owner(folder)!=source)throw new IOException();
                Uri u=Uri.parse(folder);String id=DocumentsContract.getTreeDocumentId(u);
                if(id.endsWith("/Media"))id+="/.Statuses";
                final LinkedHashMap<String,String> files=new LinkedHashMap<String,String>();
                Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(u,id);
                try(Cursor c=a.getContentResolver().query(children,new String[]{"document_id","_display_name","mime_type"},null,null,null)){
                    if(c==null)throw new IOException();
                    while(c.moveToNext()&&files.size()<120&&!Thread.currentThread().isInterrupted()){
                        String mime=c.getString(2),name=c.getString(1);
                        if(!StatusSource.child(id,c.getString(0))||mime==null||name==null||name.startsWith("."))continue;
                        boolean pic=mime.startsWith("image/");
                        if(!pic&&!"video/mp4".equals(mime)||choice==1&&!pic||choice==2&&pic)continue;
                        files.put(DocumentsContract.buildDocumentUriUsingTree(u,c.getString(0)).toString(),(pic?"Image":"Video")+" · "+name);
                    }
                }
                a.runOnUiThread(new Runnable(){public void run(){
                    if(!current(token))return;
                    state.setText(files.isEmpty()?"No accessible statuses. View a status first or pick files manually.":"Up to 120 local files · tap a preview to open");
                    display(files,true);
                }});
            }catch(Exception e){a.runOnUiThread(new Runnable(){public void run(){if(current(token))state.setText("Access unavailable. Choose the folder again or pick files manually.");}});}
        }});
    }
    void tools(){
        h.title(h.tr("Media tools","मीडिया टूल्स"));
        hint("Find public images, post covers, MP4 links and YouTube thumbnails. Only media exposed by the source is listed.");
        final EditText field=new EditText(a);field.setTextColor(h.white);field.setHintTextColor(h.muted);
        field.setHint("Paste an HTTPS link");field.setText(link);field.setMaxLines(3);field.setTextSize(15);
        field.setBackground(h.box(h.card,18));field.setPadding(h.dp(15),h.dp(15),h.dp(15),h.dp(15));h.add(h.stack,field,18);
        action("Find media",true,new Runnable(){public void run(){inspect(field.getText().toString());}});
        if(SocialPost.gallery(link))h.option("Open "+SocialPost.name(link),"View the original post",new Runnable(){public void run(){h.launch(link);}});
        if(!link.isEmpty()&&SocialPost.youtube(link)==null)h.option("Audio & video formats","Open the regular download sheet",new Runnable(){public void run(){String s=link;h.tab=0;h.page(0);h.input.setText(s);h.reviewFormats(s);}});
        if(!found.isEmpty()){
            if(WebMedia.redditPost(link))hint("Reddit may expose only a cover or a partial gallery. Use Audio & video formats for video posts.");
            if(SocialPost.fbPost(link)&&found.size()>1)hint("Public Facebook previews only. Open Facebook to see whether the album has more photos.");
            if((InstagramPost.code(link)!=null||SocialPost.fbPost(link))&&found.size()==1)hint("Only a public preview is available. This may not be the full post.");
            display(found,false);
        }
        h.option("Status saver","WhatsApp and Business",new Runnable(){public void run(){h.page(3);}});
    }
    void inspect(String raw){
        try{
            if(h.chooseSource(raw,true))return;
            link=Links.parse(raw).get(0);
        }catch(Exception e){h.toast("Paste a public HTTPS link");return;}
        found=new LinkedHashMap<String,String>();selection.clear();h.page(4);loading=true;
        final int token=generation;
        final String target=link;
        final TextView state=hint(SocialPost.youtube(target)!=null?"Finding photos in this YouTube post…":SocialPost.fbPost(target)?"Checking public access to this Facebook post…":"Checking public media…");
        job=work.submit(new Runnable(){public void run(){
            try{
                final LinkedHashMap<String,String> results=WebMedia.inspect(target);
                a.runOnUiThread(new Runnable(){public void run(){
                    if(!current(token))return;
                    loading=false;if(results.isEmpty()){state.setText(SocialPost.youtube(target)!=null?"No public photos were available. Open YouTube to check the post.":SocialPost.fbPost(target)?"No public media was returned. Open Facebook to check access.":"No public files found. Try a direct image link or the audio & video option.");return;}
                    found=results;h.page(4);
                }});
            }catch(Exception e){
                final String reason="Reddit verification required".equals(e.getMessage())?"Reddit requires verification. Open the original post in Reddit.":Links.failure(e);
                a.runOnUiThread(new Runnable(){public void run(){if(current(token)){
                    loading=false;
                    state.setText(SocialPost.fbPost(target)&&(reason.contains("login")||reason.contains("403"))?
                        "Facebook requires access for this post. FlowSave cannot use your browser login. Open Facebook to view it.":reason);
                    state.setTextColor(h.white);state.setBackground(h.box(h.card,14));state.setPadding(h.dp(14),h.dp(14),h.dp(14),h.dp(14));
                    h.stack.removeView(state);h.stack.addView(state,4);
                }}});
            }
        }});
    }
    void display(final LinkedHashMap<String,String> items,boolean local){
        if(items.isEmpty())return;
        if(local&&items.size()>20){
            if(offset>=items.size())offset=0;
            LinkedHashMap<String,String> section=new LinkedHashMap<String,String>();
            int pos=0;
            for(String key:items.keySet()){
                if(pos>=offset&&pos<offset+20)section.put(key,items.get(key));
                pos++;
            }
            hint((offset+1)+"–"+(offset+section.size())+" of "+items.size()+" · selection applies to this page");
            if(offset>0)action("Previous 20",false,new Runnable(){public void run(){offset-=20;h.page(3);}});
            display(section,true);
            if(offset+20<items.size())action("Next files",false,new Runnable(){public void run(){offset+=20;h.page(3);}});
            return;
        }
        final int token=generation;
        final ArrayList<String> keys=new ArrayList<String>(items.keySet());
        final LinkedHashSet<String> chosen=local?new LinkedHashSet<String>():selection;
        final LinearLayout rows=h.col();
        final Runnable submit=new Runnable(){public void run(){
            if(chosen.isEmpty()){h.toast("Select at least one item");return;}
            ArrayList<String> ordered=new ArrayList<String>(keys);ordered.retainAll(chosen);h.saveMedia(ordered);
        }};
        final TextView save=h.button("Save selected",true,submit);
        final TextView bottom=keys.size()>5?h.button("Save selected",true,submit):null;
        h.label(h.stack,keys.size()+" "+(keys.size()==1?"item":"items")+" found",19,h.white,18);
        h.add(h.stack,save,12);
        final ArrayList<CheckBox> checks=new ArrayList<CheckBox>();
        if(keys.size()>1)action(keys.size()>20?"Select first 20 / Clear":"Select all / Clear",false,new Runnable(){public void run(){
            boolean on=chosen.size()!=Math.min(20,keys.size());
            for(CheckBox b:checks)b.setChecked(false);
            if(on)for(int i=0;i<Math.min(20,checks.size());i++)checks.get(i).setChecked(true);
        }});
        h.add(h.stack,rows,8);if(bottom!=null)h.add(h.stack,bottom,16);
        for(final String src:keys){
            final Uri u=Uri.parse(src);
            LinearLayout row=h.row();h.add(rows,row,9);
            final ImageView photo=new ImageView(a);photo.setImageResource(items.get(src).startsWith("Video")?android.R.drawable.ic_media_play:android.R.drawable.ic_menu_gallery);
            photo.setScaleType(ImageView.ScaleType.CENTER_CROP);photo.setBackground(h.box(h.card,14));photo.setClipToOutline(true);
            photo.setContentDescription("Preview "+items.get(src));row.addView(photo,h.dp(76),h.dp(68));
            if(local){
                h.thumbnail(u,photo);
                h.tap(photo,new Runnable(){public void run(){h.openFile(u,false,false);}});
            }else if(!items.get(src).startsWith("Video")){
                final String small=items instanceof InstagramPost.Slides?((InstagramPost.Slides)items).previews.get(src):null;
                h.images.execute(new Runnable(){public void run(){
                    if(!current(token))return;
                    String request=small==null?src:small;
                    h.loadArt(request,photo,new MediaRuntime.Scan(request));
                    if(small!=null&&current(token)&&h.cache.get(request)==null)h.loadArt(src,photo,new MediaRuntime.Scan(src));
                }});
                h.tap(photo,new Runnable(){public void run(){ImageView big=new ImageView(a);big.setImageDrawable(photo.getDrawable());big.setAdjustViewBounds(true);h.alert().setView(big).setPositiveButton("Close",null).show();}});
            }
            CheckBox pick=new CheckBox(a);pick.setText(items.get(src));pick.setTextColor(h.white);pick.setTextSize(14);pick.setMaxLines(2);pick.setMinHeight(h.dp(58));
            pick.setButtonTintList(android.content.res.ColorStateList.valueOf(h.accent));
            h.flex(row,pick);checks.add(pick);
            pick.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton b,boolean on){
                if(on&&!chosen.contains(src)&&chosen.size()>=20){b.setChecked(false);h.toast("Save up to 20 at once");return;}
                if(on)chosen.add(src);else chosen.remove(src);
                save.setText("Save selected   ·   "+chosen.size());if(bottom!=null)bottom.setText(save.getText());
            }});
            if(chosen.contains(src)||keys.size()==1||chosen.isEmpty()&&keys.size()<=20&&checks.size()==1&&items.get(src).startsWith("Thumbnail"))pick.setChecked(true);
        }
    }
}
