package com.my.newproject59;

import android.app.*;
import android.content.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
    Home home;
    static final int TREE=44;
    void selectTree(){
        try{
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),TREE);
        }catch(Exception e){home.info.setText("Folder picker unavailable. Use Downloads.");}
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code!=TREE||result!=RESULT_OK||data==null||data.getData()==null)return;
        try{
            android.net.Uri uri=data.getData();
            getContentResolver().takePersistableUriPermission(uri, data.getFlags() &
                (Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION));
            home.destination(uri.toString());
            home.info.setText("Folder selected. Review before downloading.");
        }catch(Exception e){home.info.setText("Access not granted. Choose a writable subfolder.");}
    }
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        home=new Home(this);home.show();
    }
    static class Home {
        final Activity a;
        final LinearLayout stack;
        final int mint=0xff70f5ca, white=0xfff3f6ff, muted=0xffabbcd0, ink=0xff0d1420;
        EditText input;
        TextView info;
        int mode=0;
        Home(Activity activity) { a=activity; stack=new LinearLayout(a); }
        int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
        GradientDrawable box(int c){
            GradientDrawable g=new GradientDrawable();
            g.setColor(c);g.setCornerRadius(dp(16));return g;
        }
        TextView label(String text,int size,int color,int gap){
            TextView t=new TextView(a);t.setTextSize(size);t.setTextColor(color);t.setText(text);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
            p.topMargin=dp(gap);stack.addView(t,p);return t;
        }
        TextView action(String name,int color){
            TextView t=label(name,16,color==mint?ink:white,12);
            t.setGravity(Gravity.CENTER);t.setBackground(box(color));t.setPadding(16,dp(15),16,dp(15));
            t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            return t;
        }
        void fill(String raw){
            try {input.setText(android.text.TextUtils.join("\n",Links.parse(raw)));}
            catch(IllegalArgumentException e){info.setText(e.getMessage());}
        }
        TextView folder;
        String location(){
            String uri=a.getSharedPreferences("save",0).getString("tree","");
            if(uri.length()==0)return "Downloads / FlowSave";
            String part=android.net.Uri.parse(uri).getLastPathSegment();
            return part==null?"Chosen folder":part;
        }
        // FOLDER
        void destination(String next){
            android.content.SharedPreferences prefs=a.getSharedPreferences("save",0);
            String prev=prefs.getString("tree","");
            prefs.edit().putString("tree",next).apply();
            if(!prev.isEmpty()&&!prev.equals(next)&&!Transfer.busy){
                try{a.getContentResolver().releasePersistableUriPermission(android.net.Uri.parse(prev),3);}catch(Exception ignored){}
            }
            folder.setText("Save to   /   "+location());
        }
        void pick(){
            if(Transfer.busy){info.setText("Change folder after this batch.");return;}
            new android.app.AlertDialog.Builder(a).setTitle("Where should files go?")
                .setMessage("Downloads / FlowSave works without extra storage access. To use another folder, select a subfolder and allow access to it in Android.")
                .setPositiveButton("Choose folder",(dialog,which)->((MainActivity)a).selectTree())
                .setNeutralButton("Use Downloads",(dialog,which)->destination(""))
                .setNegativeButton("Cancel",null).show();
        }
        // END FOLDER
        void review(final String batch,final String[] choices,final TextView format){
            final java.util.ArrayList<String> links=Links.parse(batch);
            final android.app.Dialog sheet=new android.app.Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
            final LinearLayout panel=new LinearLayout(a);
            panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(22),dp(20),dp(22),dp(26));
            panel.setBackground(box(0xff142235));
            ScrollView sc=new ScrollView(a);sc.addView(panel);sheet.setContentView(sc);
            TextView name=new TextView(a);name.setTextColor(white);name.setTextSize(21);
            name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            name.setText(links.size()==1?android.net.Uri.parse(links.get(0)).getHost():links.size()+" links selected");
            panel.addView(name);
            final TextView meta=new TextView(a);meta.setTextColor(muted);meta.setTextSize(14);
            meta.setPadding(0,dp(8),0,dp(6));panel.addView(meta);
            meta.setText("Save to "+location());
            final RadioGroup group=new RadioGroup(a);
            for(int n:new int[]{0,6,4,5,1,2,3}){
                RadioButton btn=new RadioButton(a);btn.setId(100+n);btn.setText(choices[n]);
                btn.setTextColor(white);btn.setMinHeight(dp(46));group.addView(btn);
            }
            group.check(100+mode);panel.addView(group);
            final TextView confirm=new TextView(a);confirm.setText("Download");confirm.setTextSize(17);
            confirm.setTextColor(ink);confirm.setGravity(Gravity.CENTER);confirm.setBackground(box(mint));
            confirm.setPadding(0,dp(15),0,dp(15));panel.addView(confirm,-1,-2);
            confirm.setOnClickListener(new android.view.View.OnClickListener(){
                public void onClick(android.view.View v){
                    mode=group.getCheckedRadioButtonId()-100;
                    format.setText(choices[mode]+"   ▾");
                    sheet.dismiss();
                    try{begin(batch);}catch(Exception e){info.setText("Cannot start. Check storage and try again.");}
                }
            });
            TextView close=new TextView(a);close.setText("Cancel");close.setGravity(Gravity.CENTER);
            close.setTextColor(white);close.setMinHeight(dp(48));panel.addView(close,-1,-2);
            close.setOnClickListener(new android.view.View.OnClickListener(){public void onClick(android.view.View v){sheet.dismiss();}});
            sheet.show();
            android.view.Window w=sheet.getWindow();
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            w.setGravity(Gravity.BOTTOM);w.setLayout(-1,-2);
            if(links.size()!=1)return;
            final String link=links.get(0);
            final String path=android.net.Uri.parse(link).getPath();
            if(path==null||!path.toLowerCase(java.util.Locale.ROOT).matches(".+\\.(mp4|webm|mp3|m4a|ogg|wav|mov|flac|mkv|aac|ogv|opus|m4v|3gp)"))return;
            meta.setText("Checking original size...\nSave to "+location());
            new Thread(new Runnable(){
                public void run(){
                    javax.net.ssl.HttpsURLConnection c=null;
                    long size=-1;
                    try{
                        c=(javax.net.ssl.HttpsURLConnection)new java.net.URL(link).openConnection();
                        c.setRequestMethod("HEAD");c.setConnectTimeout(4500);c.setReadTimeout(4500);
                        c.setInstanceFollowRedirects(false);
                        if(c.getResponseCode()==200&&c.getContentType()!=null&&c.getContentType().matches("(?i)(video/.*|audio/.*|application/(ogg|octet-stream).*)"))
                            size=c.getContentLengthLong();
                    }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
                    final long bytes=size;
                    a.runOnUiThread(new Runnable(){public void run(){
                        if(sheet.isShowing()&&!a.isDestroyed()){
                            meta.setText((bytes>0?"Original: "+android.text.format.Formatter.formatFileSize(a,bytes):"Original size unavailable")+"\nSave to "+location());
                        }
                    }});
                }
            },"media-size").start();
        }
        void show(){
            ScrollView scroll=new ScrollView(a);scroll.setBackgroundColor(ink);
            scroll.setOnApplyWindowInsetsListener(new android.view.View.OnApplyWindowInsetsListener(){
                public android.view.WindowInsets onApplyWindowInsets(android.view.View v,android.view.WindowInsets i){
                v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;}
            });
            stack.setOrientation(LinearLayout.VERTICAL);stack.setPadding(dp(23),dp(28),dp(23),dp(32));
            scroll.addView(stack);a.setContentView(scroll);
            label("↓   F L O W S A V E",14,mint,4);
            label("Save for later",34,white,27).setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            label("Up to 10 links  ·  One format per batch",15,muted,5);
            input=new EditText(a);input.setHint("Paste an https:// link");input.setHintTextColor(muted);
            input.setTextColor(white);input.setTextSize(16);input.setMinLines(2);input.setMaxLines(5);
            input.setInputType(0x20011);input.setBackground(box(0xff1b2a3c));input.setPadding(dp(16),dp(18),dp(16),dp(18));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(26);stack.addView(input,p);
            action("Paste links",0xff23354b).setOnClickListener(new android.view.View.OnClickListener(){
                public void onClick(android.view.View v){
                android.content.ClipData c=((android.content.ClipboardManager)a.getSystemService("clipboard")).getPrimaryClip();
                if(c!=null&&c.getItemCount()>0)fill(String.valueOf(c.getItemAt(0).getText()));
                else info.setText("Clipboard is empty.");
                }
            });
            // FORMAT
            final String[] options={"Best available","Up to 1080p","Up to 720p","Up to 480p","Classic MP3","M4A audio","MP4 video"};
            if(Intent.ACTION_SEND.equals(a.getIntent().getAction())){
                int requested=a.getIntent().getIntExtra("flow_format",0);
                if(requested>=0 && requested<options.length)mode=requested;
            }
            final TextView format=action(options[mode]+"   ▾",0xff23354b);
            format.setOnClickListener(new android.view.View.OnClickListener(){
                public void onClick(android.view.View v){
                    new android.app.AlertDialog.Builder(a).setTitle("Output preference")
                        .setSingleChoiceItems(options,mode,new android.content.DialogInterface.OnClickListener(){
                            public void onClick(android.content.DialogInterface dialog,int n){
                                mode=n;
                                format.setText(options[n]+"   ▾");
                                dialog.dismiss();
                            }
                        }).show();
                }
            });
            // FOLDER
            folder=action("Save to   /   "+location(),0xff23354b);
            folder.setOnClickListener(v->pick());
            // END FOLDER
            // END FORMAT
            action("Review download   ↓",mint).setOnClickListener(new android.view.View.OnClickListener(){
                public void onClick(android.view.View v){
                String link=input.getText().toString().trim();
                try{
                    review(android.text.TextUtils.join("\n",Links.parse(link)),options,format);
                }catch(IllegalArgumentException e){info.setText(e.getMessage());}
                catch(Exception e){info.setText("Open the app and try again.");}
                }
            });
            info=label("Ready",15,mint,20);info.setAccessibilityLiveRegion(1);
            action("Open Downloads",0xff1c293b).setOnClickListener(new android.view.View.OnClickListener(){
                public void onClick(android.view.View v){
                try{a.startActivity(new Intent("android.intent.action.VIEW_DOWNLOADS"));}
                catch(Exception e){info.setText("Open Files → Downloads.");}
                }
            });
            label("TRY A SAMPLE",12,muted,26);
            action("Flower  ·  CC0 video",0xff1c293b).setOnClickListener(new android.view.View.OnClickListener(){
                public void onClick(android.view.View v){input.setText("https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4");}
            });
            action("Test 2 sources  ·  MP4 + OGG",0xff1c293b).setOnClickListener(new android.view.View.OnClickListener(){
                public void onClick(android.view.View v){input.setText("https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4\nhttps://upload.wikimedia.org/wikipedia/commons/c/c8/Example.ogg");}
            });
            label("Use only media you have permission to save. Private and protected links are unsupported.",13,muted,18);
            if(Intent.ACTION_SEND.equals(a.getIntent().getAction()))fill(String.valueOf(a.getIntent().getStringExtra(Intent.EXTRA_TEXT)));
            // STATUS
            final TextView stop=action("Cancel remaining downloads",0xff372834);
            stop.setOnClickListener(new android.view.View.OnClickListener(){
                public void onClick(android.view.View v){Transfer.cancel();}
            });
            final TextView report=label("",14,white,14);
            report.setTextIsSelectable(true);
            Runnable watch=new Runnable(){
                String last="";
                public void run(){
                    if(a.isDestroyed()||a.isFinishing())return;
                    stop.setVisibility(Transfer.busy?View.VISIBLE:View.GONE);
                    if(!report.getText().toString().equals(Transfer.report))report.setText(Transfer.report);
                    String msg=Transfer.message;
                    if(!msg.equals(last)){last=msg;info.setText(msg);}
                    info.postDelayed(this,900);
                }
            };
            watch.run();
            // END STATUS
        }
        void begin(String link){
            if(Transfer.busy){info.setText("Wait for the current download.");return;}
            if(Build.VERSION.SDK_INT>=33&&a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0
                &&!a.getPreferences(0).getBoolean("asked",false)){
                a.getPreferences(0).edit().putBoolean("asked",true).apply();
                a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
            }
            a.startForegroundService(new Intent(a,Transfer.class).putExtra("url",link).putExtra("mode",mode).putExtra("tree",a.getSharedPreferences("save",0).getString("tree","")));
            info.setText("Starting…");
        }
    }
}
