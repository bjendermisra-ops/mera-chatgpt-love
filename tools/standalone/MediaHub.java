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
    String link="";
    LinkedHashMap<String,String> found=new LinkedHashMap<String,String>();
    MediaHub(FlowActivity.Home home){h=home;a=h.a;}
    void leave(){generation++;if(job!=null)job.cancel(true);}
    boolean current(int token){return token==generation&&!a.isFinishing()&&!a.isDestroyed();}
    TextView hint(String s){return h.label(h.stack,s,14,h.muted,12);}
    void action(String s,boolean primary,Runnable r){h.add(h.stack,h.button(s,primary,r),12);}
    void picker(boolean folder){
        try{
            Intent i=new Intent(folder?Intent.ACTION_OPEN_DOCUMENT_TREE:Intent.ACTION_OPEN_DOCUMENT);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            if(folder){
                String app=account==0?"com.whatsapp/WhatsApp":"com.whatsapp.w4b/WhatsApp Business";
                i.putExtra(DocumentsContract.EXTRA_INITIAL_URI,DocumentsContract.buildDocumentUri("com.android.externalstorage.documents","primary:Android/media/"+app+"/Media"));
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
                h.page(3);leave();display(files,true);return;
            }
            account=code-51;offset=0;
            Uri u=data.getData();
            if(u==null||!DocumentsContract.isTreeUri(u))throw new IOException();
            String id=DocumentsContract.getTreeDocumentId(u);
            if(!id.endsWith("/.Statuses")&&!id.endsWith("/Media")){
                h.toast("Choose WhatsApp Media or .Statuses");return;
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
        LinearLayout bar=h.row();h.add(h.stack,bar,14);
        for(int j=0;j<2;j++){
            final int k=j;h.flex(bar,h.button(j==0?"WhatsApp":"Business",account==j,new Runnable(){public void run(){account=k;filter=offset=0;h.page(3);}}));
        }
        hint("Choose "+(account==0?"WhatsApp":"WhatsApp Business")+" / Media or .Statuses. Only accessible files appear here.");
        final String folder=h.prefs.getString("statuses"+account,"");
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
                Uri u=Uri.parse(folder);String id=DocumentsContract.getTreeDocumentId(u);
                if(id.endsWith("/Media"))id+="/.Statuses";
                final LinkedHashMap<String,String> files=new LinkedHashMap<String,String>();
                Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(u,id);
                try(Cursor c=a.getContentResolver().query(children,new String[]{"document_id","_display_name","mime_type"},null,null,null)){
                    if(c==null)throw new IOException();
                    while(c.moveToNext()&&files.size()<120&&!Thread.currentThread().isInterrupted()){
                        String mime=c.getString(2),name=c.getString(1);
                        if(mime==null||name==null||name.startsWith("."))continue;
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
        if(!link.isEmpty())h.option("Audio & video formats","Open the regular download sheet",new Runnable(){public void run(){String s=link;h.tab=0;h.page(0);h.input.setText(s);h.reviewFormats(s);}});
        if(!found.isEmpty())display(found,false);
        h.option("Status saver","WhatsApp and Business",new Runnable(){public void run(){h.page(3);}});
    }
    void inspect(String raw){
        try{link=Links.parse(raw).get(0);}catch(Exception e){h.toast("Paste a public HTTPS link");return;}
        found.clear();h.page(4);
        final int token=generation;
        final String target=link;
        final TextView state=hint("Checking public media…");
        job=work.submit(new Runnable(){public void run(){
            try{
                final LinkedHashMap<String,String> results=WebMedia.inspect(target);
                a.runOnUiThread(new Runnable(){public void run(){
                    if(!current(token))return;
                    if(results.isEmpty()){state.setText("No public files found. Try a direct image link or the audio & video option.");return;}
                    found=results;h.page(4);
                }});
            }catch(Exception e){a.runOnUiThread(new Runnable(){public void run(){if(current(token))state.setText("Unable to read this source. Check the link or use audio & video formats.");}});}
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
        final LinkedHashSet<String> chosen=new LinkedHashSet<String>();
        final LinearLayout rows=h.col();
        final TextView save=h.button("Save selected",true,new Runnable(){public void run(){
            if(chosen.isEmpty()){h.toast("Select at least one item");return;}
            h.saveMedia(new ArrayList<String>(chosen));
        }});
        h.label(h.stack,keys.size()+" "+(keys.size()==1?items.get(keys.get(0)).split(" · ")[0]:"items")+" found",19,h.white,18);
        h.add(h.stack,save,12);
        final ArrayList<CheckBox> checks=new ArrayList<CheckBox>();
        if(keys.size()>1)action(keys.size()>20?"Select first 20 / Clear":"Select all / Clear",false,new Runnable(){public void run(){
            boolean on=chosen.size()!=Math.min(20,keys.size());
            for(CheckBox b:checks)b.setChecked(false);
            if(on)for(int i=0;i<Math.min(20,checks.size());i++)checks.get(i).setChecked(true);
        }});
        h.add(h.stack,rows,8);
        for(final String src:keys){
            final Uri u=Uri.parse(src);
            LinearLayout row=h.row();h.add(rows,row,9);
            final ImageView photo=new ImageView(a);photo.setImageResource(android.R.drawable.ic_menu_gallery);
            photo.setScaleType(ImageView.ScaleType.CENTER_CROP);photo.setBackground(h.box(h.card,14));photo.setClipToOutline(true);
            photo.setContentDescription("Preview "+items.get(src));row.addView(photo,h.dp(76),h.dp(68));
            if(local){
                h.thumbnail(u,photo);
                h.tap(photo,new Runnable(){public void run(){h.openFile(u,false,false);}});
            }else if(!"Video".equals(items.get(src))){
                h.images.execute(new Runnable(){public void run(){if(current(token))h.loadArt(src,photo,new MediaRuntime.Scan(src));}});
                h.tap(photo,new Runnable(){public void run(){ImageView big=new ImageView(a);big.setImageDrawable(photo.getDrawable());big.setAdjustViewBounds(true);h.alert().setView(big).setPositiveButton("Close",null).show();}});
            }
            CheckBox pick=new CheckBox(a);pick.setText(items.get(src));pick.setTextColor(h.white);pick.setTextSize(14);pick.setMaxLines(2);pick.setMinHeight(h.dp(58));
            pick.setButtonTintList(android.content.res.ColorStateList.valueOf(h.accent));
            h.flex(row,pick);checks.add(pick);
            pick.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton b,boolean on){
                if(on&&chosen.size()>=20){b.setChecked(false);h.toast("Save up to 20 at once");return;}
                if(on)chosen.add(src);else chosen.remove(src);
                save.setText("Save selected   ·   "+chosen.size());
            }});
            if(keys.size()==1||keys.size()<=20&&checks.size()==1&&items.get(src).startsWith("Thumbnail"))pick.setChecked(true);
        }
    }
}
