package com.my.newproject59;

import android.app.*;
import android.content.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        new Home(this).show();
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
            final String[] options={"Best available","Up to 1080p","Up to 720p","Up to 480p","MP3 audio","M4A audio"};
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
            // END FORMAT
            action("Download   ↓",mint).setOnClickListener(new android.view.View.OnClickListener(){
                public void onClick(android.view.View v){
                String link=input.getText().toString().trim();
                try{
                    begin(android.text.TextUtils.join("\n",Links.parse(link)));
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
            a.startForegroundService(new Intent(a,Transfer.class).putExtra("url",link).putExtra("mode",mode));
            info.setText("Starting…");
        }
    }
}
