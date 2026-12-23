package com.my.newproject59;

import android.app.*;
import com.unity3d.ads.*;
import com.unity3d.services.banners.BannerView;
import com.unity3d.services.banners.UnityBannerSize;
import com.unity3d.services.banners.BannerErrorInfo;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.net.Uri;
import org.json.*;
import java.util.Locale;

public class FlowActivity extends Activity {
    Home home;
    static final int TREE=44;
    void selectTree(){
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(3|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),TREE);}
        catch(Exception e){home.toast("Folder picker unavailable");}
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code>=51&&code<=53&&result==RESULT_OK&&data!=null){home.hub.result(code,data);return;}
        if(code==TREE&&result==RESULT_OK&&data!=null&&data.getData()!=null)try{
            Uri u=data.getData();
            getContentResolver().takePersistableUriPermission(u,data.getFlags()&3);
            home.destination(u.toString());
        }catch(Exception e){home.toast("Folder access unavailable");}
    }
    protected void onCreate(Bundle state){
        super.onCreate(state);
        home=new Home(this);
        Object retained=getLastNonConfigurationInstance();
        if(retained instanceof MediaHub.Session)home.hub.restore((MediaHub.Session)retained);
        home.show();
        if(state!=null){
            home.input.setText(state.getString("draft",""));home.tab=state.getInt("tab");home.libraryQuery=state.getString("libraryQuery","");home.filter=state.getInt("filter");home.historyPage=state.getInt("historyPage");home.page(state.getInt("page"));if(home.page==4&&home.hub.loading&&!home.hub.link.isEmpty())home.hub.inspect(home.hub.link);
        }
        if(state==null&&"flowsave.library".equals(getIntent().getAction()))home.page(1);
        if(state==null&&Intent.ACTION_SEND.equals(getIntent().getAction())){
            final String text=getIntent().getStringExtra(Intent.EXTRA_TEXT);
            if(text!=null)home.root.post(new Runnable(){public void run(){if(!isDestroyed()&&!isFinishing())home.paste(text);}});
        }
    }
    protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);setIntent(intent);
        if(home.sheet!=null)home.sheet.dismiss();
        home.tab=0;home.page("flowsave.library".equals(intent.getAction())?1:0);
        if(Intent.ACTION_SEND.equals(intent.getAction())&&intent.getStringExtra(Intent.EXTRA_TEXT)!=null)home.paste(intent.getStringExtra(Intent.EXTRA_TEXT));
    }
    public Object onRetainNonConfigurationInstance(){return home.hub.snapshot();}
    protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putString("libraryQuery",home.libraryQuery);out.putInt("filter",home.filter);out.putInt("historyPage",home.historyPage);out.putInt("page",home.page);out.putInt("tab",home.tab);
        out.putString("draft",home.input==null?home.draft:home.input.getText().toString());
    }
    public void onBackPressed(){
        if(home.page==5){home.page(2);return;}
        if(home.page!=0||home.tab!=0){home.tab=0;home.page(0);}else super.onBackPressed();
    }
    protected void onResume(){super.onResume();if(home!=null){home.paused=false;if(home.page==3&&(home.hub.refresh||home.hub.installed()!=home.hub.lastMask)){home.hub.refresh=false;home.page(3);};home.watch.run();}}
    protected void onPause(){if(home!=null){home.paused=true;home.offerEligible=false;if(home.playback!=null)home.playback.pause();home.root.removeCallbacks(home.watch);}super.onPause();}
    public void onTrimMemory(int level){
        super.onTrimMemory(level);if(home!=null&&level>=10)home.cache.evictAll();
    }
    protected void onDestroy(){
        if(home!=null){
            home.disposed=true;if(home.liveInfo!=null)home.liveInfo.dismiss();home.adHandler.removeCallbacksAndMessages(null);home.dropBanner();home.root.removeCallbacks(home.watch);home.releasePlacement();
            if(home.viewer!=null)home.viewer.dismiss();
            if(home.guide!=null)home.guide.dismiss();
            if(home.sheet!=null)home.sheet.dismiss();
            home.hub.leave();home.hub.work.shutdownNow();home.images.shutdownNow();home.cache.evictAll();
        }
        super.onDestroy();
    }
    static class Home {
        final FlowActivity a;final MediaHub hub;
        final SharedPreferences prefs;
        final LinearLayout root,stack,nav;
        final ScrollView scroll;
        final int mint=0xffffd137,black=0xff211d11,white,muted,ink,card,line,accent;
        final boolean dark,hi;
        final java.util.concurrent.ThreadPoolExecutor images;
        final android.util.LruCache<String,Bitmap> cache=new android.util.LruCache<String,Bitmap>(2048){protected int sizeOf(String key,Bitmap b){return 1+b.getAllocationByteCount()/1024;}};
        final String[] sites={"YouTube","Instagram","Facebook","TikTok","Pinterest","SoundCloud","Dailymotion","Vimeo","Snapchat","X","JioSaavn","Reddit"};
        final String[] urls={"www.youtube.com","www.instagram.com","www.facebook.com","www.tiktok.com","www.pinterest.com","soundcloud.com","www.dailymotion.com","vimeo.com","www.snapchat.com","x.com","www.jiosaavn.com","www.reddit.com"};
        final int[] colors={0xffde2221,0xffbe3078,0xff1769e0,0xff10161c,0xffc51931,0xffe15015,0xff1438c3,0xff0679af,0xffffd137,0xff121212,0xff087c74,0xffe44312};
        TextView info,phase,detail,cancel;
        EditText input;
        LinearLayout progress;
        ProgressBar meter;
        Dialog sheet;
        int page,tab,mode,filter,historyPage;
        String draft="";
        long pending;
        boolean active,offerEligible;
        Home(FlowActivity activity){
            a=activity;
            ActivityManager am=(ActivityManager)a.getSystemService(Context.ACTIVITY_SERVICE);
            int threads=am==null||am.isLowRamDevice()||am.getMemoryClass()<192?1:2;
            images=new java.util.concurrent.ThreadPoolExecutor(threads,threads,15,java.util.concurrent.TimeUnit.SECONDS,
                new java.util.concurrent.ArrayBlockingQueue<Runnable>(32),new java.util.concurrent.ThreadPoolExecutor.DiscardOldestPolicy());
            images.allowCoreThreadTimeOut(true);
            hub=new MediaHub(this);prefs=a.getSharedPreferences("save",0);
            dark=prefs.getBoolean("dark",false);hi=prefs.getBoolean("hi",false);
            white=dark?0xfffafafa:0xff181922;muted=dark?0xffb6bac6:0xff626575;
            ink=dark?0xff101115:0xffffffff;card=dark?0xff1e2028:0xfff5f6f9;line=dark?0xff333640:0xffe8e9ee;
            accent=dark?mint:0xff855400;
            mode=Math.max(0,Math.min(7,prefs.getInt("format",0)));
            root=col();stack=col();nav=row();scroll=new ScrollView(a);
        }
        String tr(String en,String hindi){return hi?hindi:en;}
        int dp(int i){return Math.round(i*a.getResources().getDisplayMetrics().density);}
        void toast(String s){Toast.makeText(a,s,Toast.LENGTH_SHORT).show();}
        LinearLayout col(){LinearLayout l=new LinearLayout(a);l.setOrientation(1);return l;}
        LinearLayout row(){LinearLayout l=new LinearLayout(a);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
        void add(LinearLayout p,View v,int gap){LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.topMargin=dp(gap);p.addView(v,l);}
        void flex(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
        GradientDrawable box(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
        TextView text(String s,int n,int c,boolean bold){
            TextView t=new TextView(a);t.setText(s);t.setTextColor(c);t.setTextSize(n);t.setIncludeFontPadding(false);
            if(bold)t.setTypeface(Typeface.create("sans-serif-medium",0));return t;
        }
        TextView inside(LinearLayout p,int n,int c){TextView t=text("",n,c,false);add(p,t,0);return t;}
        TextView label(LinearLayout p,String s,int size,int color,int gap){TextView t=text(s,size,color,size>=17);add(p,t,gap);return t;}
        void tap(View v,final Runnable task){
            v.setOnClickListener(new View.OnClickListener(){public void onClick(View x){task.run();}});
        }
        TextView button(String s,boolean primary,Runnable task){
            TextView t=text(s,15,primary?black:white,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(9),dp(12),dp(9),dp(12));t.setMinHeight(dp(50));
            t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x28888888),box(primary?mint:card,26),null));tap(t,task);return t;
        }
        void title(String s){TextView t=label(stack,s,28,white,14);t.setTypeface(Typeface.DEFAULT_BOLD);t.setLetterSpacing(-.035f);}
        void divider(LinearLayout p){View v=new View(a);v.setBackgroundColor(line);p.addView(v,-1,Math.max(1,dp(1)));}
        int theme(){return dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert;}
        AlertDialog.Builder alert(){return new AlertDialog.Builder(a,theme());}
        void choose(String title,String[] values,int selected,final android.content.DialogInterface.OnClickListener pick){
            alert().setTitle(title).setSingleChoiceItems(values,selected,new DialogInterface.OnClickListener(){
                public void onClick(DialogInterface d,int n){d.dismiss();pick.onClick(d,n);}
            }).setNegativeButton(android.R.string.cancel,null).show();
        }
        void show(){
            a.getWindow().setStatusBarColor(ink);a.getWindow().setNavigationBarColor(ink);
            a.getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            root.setBackgroundColor(ink);
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener(){
                public WindowInsets onApplyWindowInsets(View v,WindowInsets i){
                    v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
                }
            });
            root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
            scroll.setVerticalScrollBarEnabled(false);scroll.addView(stack);
            stack.setPadding(dp(18),dp(6),dp(18),dp(24));
            divider(root);nav.setPadding(dp(8),dp(2),dp(8),dp(2));nav.setBaselineAligned(false);root.addView(nav,-1,-2);
            a.setContentView(root);
            page(0);

        }
        View icon(final int k,final int color){
            return new View(a){
                Paint p=new Paint(1);
                protected void onDraw(Canvas c){
                    c.translate(getWidth()/2f,getHeight()/2f);c.scale(dp(24)/24f,dp(24)/24f);
                    p.setStrokeWidth(2);p.setColor(color);p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);
                    if(k==0){c.drawLine(0,-9,0,4,p);c.drawLine(-5,-1,0,4,p);c.drawLine(5,-1,0,4,p);c.drawLine(-8,9,8,9,p);}
                    if(k==1){c.drawRoundRect(-10,-8,10,8,4,4,p);Path q=new Path();q.moveTo(-2,-4);q.lineTo(5,0);q.lineTo(-2,4);q.close();p.setStyle(Paint.Style.FILL);c.drawPath(q,p);}
                    if(k==3){c.drawArc(new RectF(-9,-9,9,9),-65,280,false,p);c.drawCircle(0,0,4,p);p.setStyle(Paint.Style.FILL);c.drawCircle(-2,-9,1.6f,p);}
                    if(k==4){for(int x=-9;x<=2;x+=11)for(int y=-9;y<=2;y+=11)c.drawRoundRect(x,y,x+7,y+7,2,2,p);}
                    if(k==2){c.drawCircle(0,0,7,p);c.drawCircle(0,0,2.3f,p);for(int j=0;j<8;j++){c.drawLine(0,7,0,9.5f,p);c.rotate(45);}}
                }
            };
        }
        void page(int next){
            if(input!=null){draft=input.getText().toString();input=null;}
            dropBanner();bannerFrame=null;releasePlacement();hub.leave();images.getQueue().clear();page=next;stack.removeAllViews();nav.removeAllViews();progress=null;
            String[] items={tr("Home","होम"),tr("Library","लाइब्रेरी"),tr("Settings","सेटिंग्स"),tr("Status","स्टेटस"),tr("Tools","टूल्स")};
            for(int j:new int[]{0,3,1,4,2}){
                final int n=j;LinearLayout tile=col();tile.setGravity(Gravity.CENTER);tile.setPadding(0,dp(7),0,dp(8));
                boolean selected=j==page||page==5&&j==2;View ic=icon(j,selected?black:muted);if(selected)ic.setBackground(box(mint,18));tile.addView(ic,dp(48),dp(31));
                TextView t=text(items[j],12,selected?white:muted,true);t.setGravity(Gravity.CENTER);t.setSingleLine(true);t.setIncludeFontPadding(true);
                t.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
                tile.addView(t,-1,dp(24));tile.setSelected(selected);
                tap(tile,new Runnable(){public void run(){if(n==0)tab=0;page(n);}});flex(nav,tile);
            }
            if(page==0)home();else if(page==1)library();else if(page==3)hub.status();else if(page==4)hub.tools();else if(page==5)privacy();else settings();
            scroll.scrollTo(0,0);
        }
        void tabs(){
            LinearLayout strip=row();String[] names={tr("Search","खोज"),"YouTube",tr("Music","संगीत"),tr("More","और")};
            for(int i=0;i<4;i++){
                final int n=i;LinearLayout slot=col();slot.setGravity(Gravity.CENTER);
                TextView t=text(names[i],15,tab==i?white:muted,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(46));t.setMaxLines(1);
                t.setAutoSizeTextTypeUniformWithConfiguration(11,16,1,android.util.TypedValue.COMPLEX_UNIT_SP);
                slot.addView(t,-1,-2);View bar=new View(a);bar.setBackground(box(tab==i?mint:ink,2));slot.addView(bar,dp(32),dp(3));
                tap(slot,new Runnable(){public void run(){tab=n;page(0);}});flex(strip,slot);
            }
            add(stack,strip,0);
        }
        View artwork(){
            return new View(a){
                Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
                void tile(Canvas c,float x,float y,float angle,int color,String mark){
                    c.save();c.translate(x,y);c.rotate(angle);p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRoundRect(-24,-24,24,24,14,14,p);
                    p.setColor(Color.WHITE);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(23);p.setTextAlign(Paint.Align.CENTER);c.drawText(mark,0,8,p);c.restore();
                }
                protected void onDraw(Canvas c){
                    c.translate(getWidth()/2f,getHeight()/2f);float k=Math.min(getWidth()/335f,getHeight()/128f);c.scale(k,k);
                    p.setColor(dark?0xff25252a:0xfffff6d9);c.drawOval(-151,-39,151,47,p);
                    tile(c,-110,0,-18,0xff9671fa,"♫");tile(c,110,1,18,0xff2887f6,"▶");
                    tile(c,-64,9,-12,0xffff5864,"▶");tile(c,65,10,13,0xff24bca0,"♪");
                    p.setColor(mint);c.drawRoundRect(-41,-46,41,36,25,25,p);p.setColor(black);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(7);p.setStrokeCap(Paint.Cap.ROUND);
                    c.drawLine(0,-27,0,2,p);c.drawLine(-12,-9,0,3,p);c.drawLine(12,-9,0,3,p);c.drawLine(-16,16,16,16,p);
                    p.setStyle(Paint.Style.FILL);p.setColor(mint);c.drawCircle(145,-38,4,p);c.drawCircle(-58,-43,3,p);
                }
            };
        }
        // SPONSORED_OFFER
        void home(){
            tabs();
            progress=col();progress.setBackground(box(card,20));progress.setPadding(dp(16),dp(13),dp(16),dp(12));add(stack,progress,12);
            phase=label(progress,"",17,white,0);meter=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
            meter.setProgressTintList(android.content.res.ColorStateList.valueOf(mint));meter.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(mint));progress.addView(meter,-1,dp(16));
            detail=label(progress,"",13,muted,3);
            cancel=button(tr("Cancel download","डाउनलोड रोकें"),false,new Runnable(){public void run(){Transfer.cancel();}});
            add(progress,cancel,4);progress.setVisibility(View.GONE);
            if(tab==0){
                stack.addView(artwork(),-1,dp(128));
                TextView logo=text("FlowSave",34,white,true);logo.setTypeface(Typeface.DEFAULT_BOLD);logo.setLetterSpacing(-.045f);logo.setGravity(Gravity.CENTER);add(stack,logo,0);
            }else title(tab==1?"YouTube":tab==2?tr("Music","संगीत"):tr("All sources","सभी स्रोत"));
            if(tab==3){for(int i=0;i<sites.length;i++)site(i);return;}
            LinearLayout field=row();field.setBackground(box(card,24));field.setPadding(dp(14),dp(6),dp(6),dp(6));add(stack,field,20);
            input=new EditText(a);input.setBackgroundColor(0);input.setTextColor(white);input.setHintTextColor(muted);input.setTextSize(15);
            input.setHint(tab==2?tr("Song name or link","गाने का नाम या लिंक"):tr("Search or paste a link","खोजें या लिंक पेस्ट करें"));input.setMaxLines(3);input.setInputType(0x20001);
            input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(65536)});input.setText(draft);input.setSelection(input.length());flex(field,input);
            TextView go=button("→",true,new Runnable(){public void run(){submit(false);}});go.setContentDescription(tr("Search or review","खोजें"));go.setTextSize(21);go.setPadding(0,0,0,0);field.addView(go,dp(46),dp(46));
            LinearLayout actions=row();add(stack,actions,12);
            flex(actions,button(tr("Paste link","पेस्ट करें"),false,new Runnable(){public void run(){clipboard();}}));
            actions.addView(new View(a),dp(10),1);
            final TextView fast=button("",true,new Runnable(){public void run(){submit(true);}});
            flex(actions,fast);
            fast.setText(tr("Download ↓","डाउनलोड ↓"));
            label(stack,tr("Quick save","सीधे सेव करें")+"  ·  "+formats()[tab==2?(mode==4||mode==5?mode:7):mode],13,muted,9);
            if(tab==0){
                homeSlot();
                label(stack,shortcutTitle(),19,white,22);
                LinearLayout icons=row();add(stack,icons,12);
                for(int i:new int[]{0,1,2,3}){final int n=i;LinearLayout item=col();item.setGravity(Gravity.CENTER);item.addView(symbol(i),dp(46),dp(46));TextView t=text(sites[i],12,white,false);t.setPadding(0,dp(6),0,0);t.setGravity(Gravity.CENTER);t.setSingleLine(true);t.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,android.util.TypedValue.COMPLEX_UNIT_SP);item.addView(t);flex(icons,item);tap(item,new Runnable(){public void run(){openSite(n);}});}
                recent(2);
            }else if(tab==1){
                label(stack,tr("Search opens YouTube. Share a video back to FlowSave to see its formats.","खोज YouTube में खुलेगी। वीडियो को FlowSave पर शेयर करें।"),15,muted,20);site(0);
            }else{label(stack,tr("Search opens YouTube Music. Download uses MP3.","खोज YouTube Music में खुलेगी। गाने MP3 में सेव होंगे।"),15,muted,18);site(5);site(10);recent(3);}
            label(stack,tr("Save only media you own or have permission to download.","केवल अपनी या अनुमति वाली मीडिया सेव करें।"),12,muted,16);
        }
        Bitmap brands;
        View symbol(int i){
            ImageView icon=new ImageView(a);
            icon.setContentDescription(sites[i]);
            icon.setBackground(box(colors[i],13));icon.setClipToOutline(true);
            try{
                if(brands==null)try(java.io.InputStream stream=a.getAssets().open("brands.png")){brands=BitmapFactory.decodeStream(stream);}
                int size=brands.getHeight();
                icon.setImageBitmap(Bitmap.createBitmap(brands,size*i,0,size,size));
            }catch(Exception missing){icon.setImageResource(android.R.drawable.ic_menu_share);}
            return icon;
        }
        final String[] types={"Videos, Shorts, Community photos","Posts, Reels, carousels","Public photo previews, videos","Public videos","Video Pins","Public tracks","Videos","Public videos","Spotlight videos","Video posts","Song links","Hosted videos"};
        void launch(String url){try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("No browser available");}}
        void openSite(int i){launch("https://"+urls[i]+"/");}
        void site(final int i){
            LinearLayout l=row();l.setPadding(0,dp(14),0,dp(14));l.addView(symbol(i),dp(46),dp(46));
            TextView name=text(sites[i],16,white,true);LinearLayout details=col();details.setPadding(dp(10),0,dp(4),0);details.addView(name);
            TextView kind=text(types[i],12,muted,false);kind.setPadding(0,dp(3),0,0);details.addView(kind);flex(l,details);
            l.addView(button(tr("How to save","तरीका"),false,new Runnable(){public void run(){
                alert().setTitle(sites[i]).setMessage(types[i]+"\n\n"+tr("1. Open the public post or track.\n\n2. Tap Share and choose FlowSave.\n\n3. Choose an available format and tap Download. Only publicly available media can be detected. Some posts expose previews only or require login.","1. सार्वजनिक पोस्ट या गाना खोलें।\n\n2. शेयर करके FlowSave चुनें।\n\n3. फॉर्मेट चुनकर डाउनलोड करें। कुछ लिंक काम नहीं कर सकते।"))
                .setNeutralButton(tr("Paste link","लिंक पेस्ट करें"),new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){tab=0;page(0);clipboard();}}).setPositiveButton(tr("Open ","खोलें ")+sites[i],new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){openSite(i);}}).setNegativeButton(android.R.string.cancel,null).show();
            }}));tap(l,new Runnable(){public void run(){openSite(i);}});add(stack,l,0);divider(stack);
        }
        void clipboard(){
            ClipboardManager m=(ClipboardManager)a.getSystemService("clipboard");
            ClipData data=m.getPrimaryClip();
            if(data==null||data.getItemCount()==0||data.getItemAt(0).getText()==null){toast(tr("Copy a link first","पहले लिंक कॉपी करें"));return;}
            paste(data.getItemAt(0).getText().toString());
        }
        void paste(String raw){
            try{draft=android.text.TextUtils.join("\n",Links.parse(raw));if(input!=null)input.setText(draft);review(draft);}
            catch(Exception e){toast(tr("Paste a public HTTPS link","HTTPS लिंक पेस्ट करें"));}
        }
        void submit(boolean quick){
            String v=input.getText().toString().trim();
            if(v.isEmpty()){
                if(!quick){input.requestFocus();return;}
                ClipboardManager cm=(ClipboardManager)a.getSystemService("clipboard");ClipData data=cm.getPrimaryClip();
                if(data==null||data.getItemCount()==0||data.getItemAt(0).getText()==null){toast(tr("Copy a link first","पहले लिंक कॉपी करें"));return;}
                try{v=android.text.TextUtils.join("\n",Links.parse(data.getItemAt(0).getText().toString()));input.setText(v);}
                catch(Exception e){toast("No public HTTPS links found");return;}
            }
            if(!quick&&!v.toLowerCase(Locale.ROOT).contains("https://")){
                launch("https://"+(tab==2?"music.youtube.com/search?q=":"www.youtube.com/results?search_query=")+Uri.encode(v));return;
            }
            try{
                String batch=android.text.TextUtils.join("\n",Links.parse(v));
                if(chooseSource(batch,false))return;
                if(SocialPost.gallery(batch))hub.inspect(batch);
                else if(quick)begin(batch,tab==2?(mode==4||mode==5?mode:7):mode,0);
                else review(batch);
            }
            catch(Exception e){toast("Check your HTTPS links (up to 10).");}
        }
        String[] formats(){return new String[]{"Best available","Up to 1080p","Up to 720p","Up to 480p","MP3 · High quality","M4A","MP4","MP3 · Fast 160 kbps"};}
        void begin(String links,int choice,int exact){startSave(links,choice,exact);}
        boolean startSave(String links,int choice,int exact){
            if(Transfer.busy||pending>SystemClock.elapsedRealtime()){toast("A download is already running");return false;}
            if(Build.VERSION.SDK_INT<29){toast("Android 10 or newer required");return false;}
            try{
                a.startForegroundService(new Intent(a,Transfer.class).putExtra("url",links).putExtra("mode",choice).putExtra("exactHeight",exact).putExtra("tree",prefs.getString("tree","")));
                pending=SystemClock.elapsedRealtime()+5000;
                if(page!=0||tab==3){tab=0;page(0);}
                scroll.scrollTo(0,0);watch.run();
                notifications();
                return true;
            }catch(Exception e){toast("Unable to start transfer");return false;}
        }
        final Runnable watch=new Runnable(){
            public void run(){
                root.removeCallbacks(this);
                if(a.isFinishing()||a.isDestroyed())return;
                long now=SystemClock.elapsedRealtime();
                boolean busy=Transfer.busy;
                if(busy)pending=0;
                boolean running=busy||now<pending;
                if(active&&!running){
                    if(pending!=0&&Transfer.started>=pending-5000)pending=0;
                    if(page==1){historyPage=0;filter=0;}if(page<2&&sheet==null)page(page);
                    if(page!=0)toast(Transfer.message);
                    if(offerEligible)completionOffer();
                }
                active=running;offerEligible=running&&!paused;tickAds();updateStatus();
                if(progress!=null){
                    String msg=busy&&Transfer.cancelled?"Stopping…":Transfer.message;
                    boolean finished=!running&&!"Ready".equals(msg);
                    progress.setVisibility(running||finished?View.VISIBLE:View.GONE);
                    if(running||finished){
                        int n=busy?Transfer.percent:-1;
                        meter.setVisibility(running?View.VISIBLE:View.GONE);meter.setIndeterminate(n<0);if(n>=0)meter.setProgress(n);
                        phase.setText(busy?msg+(n>=0?"   "+n+"%":""):running?"Starting…":msg);
                        detail.setText(busy?Transfer.source+"   ·   "+Math.max(0,(now-Transfer.started)/1000)+"s\n"+Transfer.details:running?"Preparing media":Transfer.report.trim());
                        detail.setMaxLines(4);
                        cancel.setText(running?tr("Cancel download","डाउनलोड रोकें"):tr("View results","नतीजे देखें"));
                        cancel.setEnabled(!running||busy&&!Transfer.cancelled);
                        tap(cancel,new Runnable(){public void run(){
                            if(Transfer.busy){Transfer.cancel();cancel.setEnabled(false);return;}
                            final Intent again=Transfer.retryIntent();
                            AlertDialog.Builder results=alert().setTitle(Transfer.message).setMessage(Transfer.report);
                            if(again!=null)results.setNeutralButton("Retry failed",new DialogInterface.OnClickListener(){
                                public void onClick(DialogInterface d,int ignored){
                                    if(Transfer.busy||Transfer.retryIntent()==null){toast("Reopen the source to refresh links");return;}
                                    try{
                                        again.putExtra("tree",prefs.getString("tree",""));a.startForegroundService(again);
                                        pending=SystemClock.elapsedRealtime()+5000;scroll.scrollTo(0,0);watch.run();
                                    }catch(Exception e){toast("Open the app and try again");}
                                }
                            });
                            if(Transfer.hasSaved)results.setPositiveButton(tr("Library","लाइब्रेरी"),new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){page(1);}});
                            else if(Transfer.failedSource!=null){
                                final String original=Transfer.failedSource;
                                results.setPositiveButton("Open source",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){launch(original);}});
                            }
                            results.setNegativeButton("Close",null).show();
                        }});
                    }
                }
                root.postDelayed(this,running?400:1200);
            }
        };
        void option(String name,String sub,Runnable run){
            LinearLayout r=row();r.setPadding(0,dp(16),0,dp(16));LinearLayout labels=col();flex(r,labels);
            label(labels,name,16,white,0);if(sub.length()>0)label(labels,sub,13,muted,5);r.addView(text("  ›",24,muted,false));
            add(stack,r,0);divider(stack);tap(r,run);
        }
        Dialog viewer;
        VideoView playback;
        String libraryQuery="";
        void searchFiles(){
            final EditText search=new EditText(a);
            search.setSingleLine(true);search.setHint(tr("File name","फ़ाइल का नाम"));search.setText(libraryQuery);
            alert().setTitle(tr("Search saved files","सेव फ़ाइलें खोजें")).setView(search)
            .setPositiveButton(tr("Search","खोजें"),new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
                libraryQuery=search.getText().toString().trim().replace('_',' ').toLowerCase(Locale.ROOT);historyPage=0;page(1);
            }}).setNeutralButton(tr("Clear","हटाएँ"),new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
                libraryQuery="";historyPage=0;page(1);
            }}).setNegativeButton(android.R.string.cancel,null).show();
        }
        void preview(final Uri uri,final String name,final boolean audio){
            if(!"content".equals(uri.getScheme())||a.isFinishing()||a.isDestroyed()){toast("File unavailable");return;}
            if(viewer!=null)viewer.dismiss();
            final Dialog dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
            final LinearLayout panel=col();panel.setBackgroundColor(ink);panel.setPadding(dp(14),dp(16),dp(14),dp(18));
            panel.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener(){public WindowInsets onApplyWindowInsets(View v,WindowInsets in){
                v.setPadding(dp(14)+in.getSystemWindowInsetLeft(),dp(16)+in.getSystemWindowInsetTop(),dp(14)+in.getSystemWindowInsetRight(),dp(18)+in.getSystemWindowInsetBottom());return in;
            }});
            TextView caption=label(panel,name.replace('_',' '),17,white,0);caption.setMaxLines(2);caption.setEllipsize(android.text.TextUtils.TruncateAt.END);
            final FrameLayout frame=new FrameLayout(a);panel.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
            final TextView status=text(tr("Opening…","खुल रहा है…"),15,muted,false);status.setGravity(Gravity.CENTER);
            final String error=tr("Cannot preview this file. It may have moved or need another player.","फ़ाइल नहीं खुली। दूसरा प्लेयर आज़माएँ।");
            final Runnable external=new Runnable(){public void run(){dialog.dismiss();openFile(uri,audio,false);}};
            LinearLayout actions=row();add(panel,actions,12);
            flex(actions,button(tr("Open with","अन्य ऐप"),false,external));actions.addView(new View(a),dp(10),1);
            flex(actions,button(tr("Close","बंद करें"),true,new Runnable(){public void run(){dialog.dismiss();}}));
            final VideoView player=WebMedia.image(name)?null:new VideoView(a);
            if(player!=null)frame.addView(player,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
            frame.addView(status,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
            dialog.setContentView(panel);
            dialog.setOnDismissListener(new DialogInterface.OnDismissListener(){public void onDismiss(DialogInterface d){
                if(player!=null)player.stopPlayback();
                if(viewer==dialog){viewer=null;playback=null;}
            }});
            viewer=dialog;playback=player;dialog.show();
            if(player==null){
                final ImageView photo=new ImageView(a);photo.setScaleType(ImageView.ScaleType.FIT_CENTER);frame.addView(photo,-1,-1);
                images.execute(new Runnable(){public void run(){
                    Bitmap b=null;
                    try{b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(a.getContentResolver(),uri),new ImageDecoder.OnHeaderDecodedListener(){
                        public void onHeaderDecoded(ImageDecoder d,ImageDecoder.ImageInfo info,ImageDecoder.Source src){
                            int edge=Math.max(info.getSize().getWidth(),info.getSize().getHeight());
                            d.setTargetSampleSize(Math.max(1,(edge+1535)/1536));
                        }
                    });}catch(Exception ignored){}catch(OutOfMemoryError oom){cache.evictAll();}
                    final Bitmap result=b;
                    a.runOnUiThread(new Runnable(){public void run(){
                        if(viewer!=dialog||!dialog.isShowing())return;
                        if(result==null)status.setText(error);else{status.setVisibility(View.GONE);photo.setImageBitmap(result);}
                    }});
                }});
            }else{
                final MediaController controls=new MediaController(a);player.setMediaController(controls);
                player.setOnErrorListener(new android.media.MediaPlayer.OnErrorListener(){public boolean onError(android.media.MediaPlayer mp,int what,int extra){
                    controls.hide();player.setVisibility(View.GONE);status.setVisibility(View.VISIBLE);status.setText(error);return true;
                }});
                player.setOnPreparedListener(new android.media.MediaPlayer.OnPreparedListener(){public void onPrepared(android.media.MediaPlayer mp){
                    if(viewer!=dialog||!dialog.isShowing()||a.isFinishing())return;
                    status.setText(audio?tr("Audio","ऑडियो"):"");status.setVisibility(audio?View.VISIBLE:View.GONE);
                    if(!paused)player.start();
                    controls.show(audio?0:3000);
                }});
                try{player.setVideoURI(uri);}catch(Exception e){status.setText(error);}
            }
        }
        boolean paused;
        void library(){
            title(tr("Library","लाइब्रेरी"));
            LinearLayout l=row();add(stack,l,15);
            String[] filters={tr("All","सभी"),tr("Video","वीडियो"),tr("Audio","ऑडियो"),tr("Images","चित्र")};
            for(int i=0;i<4;i++){final int n=i;if(i>0)l.addView(new View(a),dp(6),1);TextView f=button(filters[i],filter==i,new Runnable(){public void run(){filter=n;historyPage=0;page(1);}});f.setSingleLine(true);f.setPadding(dp(3),0,dp(3),0);f.setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);flex(l,f);}
            add(stack,button(libraryQuery.isEmpty()?tr("Search saved files","सेव फ़ाइलें खोजें"):tr("Search","खोजें")+"  ·  "+libraryQuery,false,new Runnable(){public void run(){searchFiles();}}),14);
            if(historyPage>0)option("Previous files","",new Runnable(){public void run(){historyPage--;page(1);}});
            recent(20);
            option(tr("Open Files app","Files ऐप खोलें"),tr("Browse device downloads externally","फ़ोन के सभी डाउनलोड देखें"),new Runnable(){public void run(){
                try{a.startActivity(new Intent("android.intent.action.VIEW_DOWNLOADS"));}catch(Exception e){toast("Open Files / Downloads");}
            }});
            option(tr("Find saved files","फ़ाइल कहाँ मिलेगी"),location(),new Runnable(){public void run(){showGuide(true);}});
        }
        void recent(int maximum){
            int count=0,matched=0;
            try{
                JSONArray list=new JSONArray(prefs.getString("history","[]"));
                for(int i=0;i<list.length();i++){
                    final JSONObject item=list.optJSONObject(i);if(item==null||item.optString("name").isEmpty()||!item.optString("uri").startsWith("content://"))continue;
                    final String name=item.getString("name");
                    if(page==1&&!name.replace('_',' ').toLowerCase(Locale.ROOT).contains(libraryQuery))continue;
                    final Uri uri=Uri.parse(item.getString("uri"));
                    String ext=name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
                    final boolean audio=ext.matches("mp3|m4a|wav|aac|flac|ogg|opus");
                    if(page==1&&filter!=0&&filter!=(audio?2:WebMedia.image(name)?3:1)||page==0&&tab==2&&!audio)continue;
                    if(page==1&&matched++<historyPage*maximum)continue;
                    if(count>=maximum){
                        if(page==1)option("Next files","",new Runnable(){public void run(){historyPage++;page(1);}});
                        break;
                    }
                    if(count++==0)label(stack,tr("Recently saved","हाल में सेव की गई"),18,white,22);
                    LinearLayout l=row();
                    final ImageView art=new ImageView(a);art.setBackground(box(card,12));art.setClipToOutline(true);art.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    art.setImageResource(audio?android.R.drawable.ic_media_play:android.R.drawable.ic_menu_gallery);
                    l.addView(art,dp(60),dp(60));
                    if(!audio)thumbnail(uri,art,name);
                    LinearLayout body=col();body.setPadding(dp(12),0,0,0);flex(l,body);
                    TextView t=label(body,name.replace('_',' '),15,white,0);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    label(body,ext.toUpperCase(Locale.ROOT)+"   ·   "+android.text.format.Formatter.formatFileSize(a,item.optLong("bytes"))+"   ·   "+android.text.format.DateFormat.format("dd MMM",item.optLong("time")),12,muted,5);
                    TextView more=text("⋮",24,muted,true);more.setContentDescription("File options");more.setGravity(Gravity.CENTER);l.addView(more,dp(44),dp(50));
                    tap(l,new Runnable(){public void run(){preview(uri,name,audio);}});
                    tap(more,new Runnable(){public void run(){
                        alert().setTitle(name).setItems(new String[]{"Preview","Share file","Open with","Remove from history"},new DialogInterface.OnClickListener(){
                            public void onClick(DialogInterface d,int n){if(n==0)preview(uri,name,audio);else if(n<3)openFile(uri,audio,n==1);else removeHistory(uri);}
                        }).show();
                    }});add(stack,l,13);
                }
            }catch(Exception ignored){}
            if(count==0&&page==1&&historyPage>0){historyPage=0;page(1);return;}
            if(count==0&&page==1&&(!libraryQuery.isEmpty()||filter!=0)){label(stack,tr("No matching files","कोई फ़ाइल नहीं मिली"),15,muted,20);return;}
            if(count==0&&page==1)label(stack,tr("New downloads will appear here. Older files are in your device downloads.","नए डाउनलोड यहाँ दिखेंगे। पुरानी फ़ाइलें फ़ोन के डाउनलोड में हैं।"),15,muted,20);
        }
        void thumbnail(Uri uri,ImageView v){thumbnail(uri,v,"");}
        void thumbnail(final Uri uri,final ImageView v,final String name){
            final int token=hub.generation;final String key=uri.toString();Bitmap cached=cache.get(key);
            if(cached!=null){v.setImageBitmap(cached);return;}
            images.execute(new Runnable(){public void run(){try{
                if(Build.VERSION.SDK_INT<29||!hub.current(token))return;Bitmap loaded=null;
                try{loaded=a.getContentResolver().loadThumbnail(uri,new android.util.Size(160,160),null);}catch(Exception ignored){}
                if(loaded==null&&hub.current(token)){
                    String type=null;try{type=a.getContentResolver().getType(uri);}catch(Exception ignored){}
                    if(!name.isEmpty()&&(type==null||!(type.startsWith("video/")||type.startsWith("image/"))))type=WebMedia.image(name)?"image/*":"video/*";
                    if(type!=null&&type.startsWith("video/")){
                        android.media.MediaMetadataRetriever media=new android.media.MediaMetadataRetriever();
                        try{media.setDataSource(a,uri);loaded=media.getScaledFrameAtTime(1000000L,android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC,160,160);if(loaded==null)loaded=media.getScaledFrameAtTime(-1,android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC,160,160);}
                        finally{media.release();}
                    }else if(type!=null&&type.startsWith("image/")){
                        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
                        try(java.io.InputStream stream=a.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(stream,null,o);}
                        if(o.outWidth>0&&o.outHeight>0&&Math.max(o.outWidth,o.outHeight)<=32768){
                            o.inJustDecodeBounds=false;o.inSampleSize=1;
                            while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>192)o.inSampleSize*=2;
                            try(java.io.InputStream stream=a.getContentResolver().openInputStream(uri)){loaded=BitmapFactory.decodeStream(stream,null,o);}
                        }
                    }
                }
                final Bitmap b=loaded;
                if(b!=null&&hub.current(token)){cache.put(key,b);a.runOnUiThread(new Runnable(){public void run(){if(hub.current(token))v.setImageBitmap(b);}});}
            }catch(OutOfMemoryError e){cache.evictAll();}catch(Exception ignored){}}});
        }
        void removeHistory(Uri uri){
            try{
                synchronized(Transfer.class){JSONArray items=new JSONArray(prefs.getString("history","[]"));
                for(int i=items.length()-1;i>=0;i--)if(uri.toString().equals(items.getJSONObject(i).optString("uri")))items.remove(i);
                prefs.edit().putString("history",items.toString()).apply();}page(page);
            }catch(Exception ignored){}
        }
        void openFile(Uri uri,boolean audio,boolean share){
            try{
                String type=a.getContentResolver().getType(uri);if(type==null)type=audio?"audio/*":"*/*";
                Intent i=new Intent(share?Intent.ACTION_SEND:Intent.ACTION_VIEW);
                if(share){i.setType(type);i.putExtra(Intent.EXTRA_STREAM,uri);i.setClipData(ClipData.newRawUri("Media",uri));}else i.setDataAndType(uri,type);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);a.startActivity(share?Intent.createChooser(i,"Share file"):i);
            }catch(Exception e){toast("File or compatible app unavailable");}
        }
        String location(){
            String t=prefs.getString("tree","");
            return t.isEmpty()?"Downloads / FlowSave":String.valueOf(Uri.parse(t).getLastPathSegment());
        }
        void destination(String t){
            prefs.edit().putString("tree",t).apply();page(2);
        }
        // PRIVACY_CONTROLS
        void settings(){
            title(tr("Settings","सेटिंग्स"));
            adSettings();
            option(tr("Home ads","होम विज्ञापन"),prefs.getInt(HOME_ADS,0)==1?"Allowed":prefs.getInt(HOME_ADS,0)==-1?"Off":"Unity test · Regional fallback",new Runnable(){public void run(){homeChoice(true);}});
            option(tr("Privacy & data","गोपनीयता और डेटा"),tr("Privacy policy, history and folder access","नीति, हिस्ट्री और फ़ोल्डर"),new Runnable(){public void run(){page(5);}});
            option(tr("Shortcut heading","शॉर्टकट का नाम"),shortcutTitle(),new Runnable(){public void run(){editShortcutTitle();}});
            info=label(stack,tr("DOWNLOADS","डाउनलोड"),12,accent,20);
            option(tr("Save to","फ़ोल्डर"),location(),new Runnable(){public void run(){
                if(Transfer.busy){toast("Wait for the current transfer");return;}
                alert().setTitle("Save to").setItems(new String[]{"Downloads / FlowSave","Choose folder"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){if(i==0)destination("");else a.selectTree();}}).show();
            }});
            option(tr("Quick save format","सीधे सेव करने का फॉर्मेट"),formats()[mode],new Runnable(){public void run(){
                choose("Quick save",formats(),mode,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){mode=i;prefs.edit().putInt("format",i).apply();page(2);}});
            }});
            int rate=prefs.getInt("rate",0);
            option(tr("Speed limit","स्पीड लिमिट"),rate==0?tr("Unlimited","कोई सीमा नहीं"):rate+" KB/s",new Runnable(){public void run(){
                final int[] rates={0,256,512,1024,2048,4096};int n=0;for(int j=0;j<rates.length;j++)if(rates[j]==prefs.getInt("rate",0))n=j;
                choose("Download speed",new String[]{"Unlimited","256 KB/s","512 KB/s","1 MB/s","2 MB/s","4 MB/s"},n,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){prefs.edit().putInt("rate",rates[i]).apply();page(2);}});
            }});
            for(final String key:new String[]{"wifi","mobile"}){
                final int n=prefs.getInt(key,key.equals("wifi")?4:2);
                final String name=key.equals("wifi")?tr("Unmetered Wi-Fi","बिना सीमा का Wi-Fi"):tr("Metered networks","सीमित डेटा");
                option(name,n+tr(" parallel segments"," हिस्से एक साथ"),new Runnable(){public void run(){
                    choose("Parallel segments",new String[]{"1","2","3","4","5","6"},n-1,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){prefs.edit().putInt(key,i+1).apply();page(2);}});
                }});
            }
            label(stack,tr("Applies to new transfers. Parallel segments work on supported streams only. The speed limit applies per worker.","नई डाउनलोड पर लागू। स्पीड सीमा हर वर्कर पर है।"),12,muted,8);
            label(stack,tr("PREFERENCES","पसंद"),12,accent,24);
            option(tr("Appearance","थीम"),dark?"Dark":"Light",new Runnable(){public void run(){prefs.edit().putBoolean("dark",!dark).apply();a.recreate();}});
            option("Language / भाषा",hi?"हिन्दी":"English",new Runnable(){public void run(){prefs.edit().putBoolean("hi",!hi).apply();a.recreate();}});
            option(tr("Notifications","सूचनाएँ"),"Android",new Runnable(){public void run(){try{a.startActivity(new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE",a.getPackageName()));}catch(Exception e){toast("Open Android settings");}}});
            option(tr("Formats & media guide","फ़ॉर्मेट गाइड"),"FlowSave",new Runnable(){public void run(){showGuide(false);}});
            try{label(stack,"FlowSave   /   "+a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName,13,muted,14);}
            catch(Exception ignored){label(stack,"FlowSave",13,muted,14);}
        }
        void radio(RadioGroup g,int id,String title,boolean selected){
            RadioButton b=new RadioButton(a);b.setId(id);b.setText(title);b.setButtonTintList(android.content.res.ColorStateList.valueOf(accent));b.setTextColor(white);b.setTextSize(15);b.setMinHeight(dp(47));g.addView(b,-1,-2);if(selected)g.check(id);
        }
        String estimate(JSONArray all,int h){
            if(all==null)return "";
            long video=0,audio=0,combined=0;
            for(int i=0;i<all.length();i++){
                JSONObject f=all.optJSONObject(i);
                if(f==null||f.optBoolean("has_drm")||"mhtml".equals(f.optString("ext")))continue;
                long size=f.optLong("filesize",f.optLong("filesize_approx"));
                if(size<=0)continue;
                boolean hasAudio=!"none".equals(f.optString("acodec","none"));
                if("none".equals(f.optString("vcodec"))){
                    if(hasAudio&&"m4a".equals(f.optString("ext")))audio=size;
                }else if(f.optInt("height")==h){
                    if(hasAudio)combined=size;
                    else if(video==0||f.optString("vcodec").startsWith("avc1"))video=size;
                }
            }
            long total=video>0&&audio>0?video+audio:combined;
            return total>0?"   ~"+android.text.format.Formatter.formatFileSize(a,total):"";
        }
        void notifications(){
                if(Build.VERSION.SDK_INT>=33&&a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0&&!prefs.getBoolean("asked",false)){
                    prefs.edit().putBoolean("asked",true).apply();a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
                }
        }
        void saveMedia(java.util.ArrayList<String> sources){
            if(Transfer.busy||pending>SystemClock.elapsedRealtime()){toast("Wait for this download to finish");return;}
            if(Build.VERSION.SDK_INT<29){toast("Requires Android 10+");return;}
            try{
                a.startForegroundService(new Intent(a,Transfer.class).putStringArrayListExtra("media",sources).putExtra("mode",8).putExtra("tree",prefs.getString("tree","")));
                pending=SystemClock.elapsedRealtime()+5000;tab=0;page(0);watch.run();notifications();
            }catch(Exception e){toast("Unable to start save");}
        }
        boolean chooseSource(final String batch,final boolean toolsOnly){
            final java.util.ArrayList<String> list=Links.parse(batch);
            if(list.size()<2)return false;
            boolean choose=toolsOnly;
            String[] labels=new String[list.size()];
            for(int i=0;i<list.size();i++){
                String item=list.get(i);
                if(SocialPost.gallery(item))choose=true;
                labels[i]=(i+1)+"   "+(SocialPost.gallery(item)?SocialPost.name(item)+" post":Uri.parse(item).getHost());
            }
            if(!choose)return false;
            alert().setTitle("Choose a link to preview").setItems(labels,new DialogInterface.OnClickListener(){
                public void onClick(DialogInterface dialog,int index){
                    if(toolsOnly)hub.inspect(list.get(index));else review(list.get(index));
                }
            }).setNegativeButton(android.R.string.cancel,null).show();
            return true;
        }
        void review(final String batch){
            if(chooseSource(batch,false))return;
            if(SocialPost.gallery(batch)){hub.inspect(batch);return;}
            if(batch.indexOf('\n')<0){
                String host=Uri.parse(batch).getHost();
                if(WebMedia.image(batch)||host!=null&&(host.matches("(?i)(.*[.])?instagram[.]com")&&Uri.parse(batch).getPath().contains("/p/")||host.matches("(?i)(.*[.])?(pinterest[.]com|pin[.]it)"))){
                    hub.inspect(batch);return;
                }
            }
            reviewFormats(batch);
        }
        void reviewFormats(final String batch){
            if(Transfer.busy||pending>SystemClock.elapsedRealtime()){toast("A transfer is already running");return;}
            final java.util.ArrayList<String> links=Links.parse(batch);
            if(sheet!=null)sheet.dismiss();
            final String link=links.get(0);
            final boolean one=links.size()==1;final boolean[] submitted={false};
            final Dialog d=new Dialog(a,dark?android.R.style.Theme_Material_Dialog_NoActionBar:android.R.style.Theme_Material_Light_Dialog_NoActionBar);
            sheet=d;
            final LinearLayout panel=col();panel.setBackground(box(ink,25));panel.setPadding(dp(19),dp(12),dp(19),dp(18));
            LinearLayout head=row();flex(head,text(tr("Choose format","फ़ॉर्मेट चुनें"),21,white,true));
            TextView x=text("×",26,muted,false);x.setContentDescription("Close");x.setGravity(Gravity.CENTER);head.addView(x,dp(46),dp(46));
            tap(x,new Runnable(){public void run(){d.dismiss();}});add(panel,head,0);
            LinearLayout preview=row();preview.setBackground(box(card,15));preview.setPadding(dp(12),dp(12),dp(12),dp(12));
            final ImageView photo=new ImageView(a);photo.setScaleType(ImageView.ScaleType.CENTER_CROP);photo.setBackground(box(ink,10));photo.setClipToOutline(true);photo.setImageResource(android.R.drawable.ic_media_play);
            preview.addView(photo,dp(70),dp(58));LinearLayout col=col();flex(preview,col);col.setPadding(dp(12),0,0,0);
            final TextView name=label(col,one?Uri.parse(link).getHost():links.size()+" links",16,white,0);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            final TextView meta=label(col,one?tr("Finding formats…","फ़ॉर्मेट खोज रहे हैं…"):"One format for all",13,muted,5);
            add(panel,preview,8);
            ScrollView wrap=new ScrollView(a);LinearLayout body=col();wrap.addView(body);
            int height=a.getResources().getDisplayMetrics().heightPixels;
            panel.addView(wrap,-1,Math.min(dp(385),Math.max(dp(110),height-dp(392))));
            final boolean compact=height<dp(535);
            if(compact){preview.setVisibility(View.GONE);head.setPadding(0,0,0,0);}
            if(one) add(body,button(WebMedia.videoId(link)!=null?"View thumbnails":"Find images & post covers",false,new Runnable(){public void run(){d.dismiss();hub.inspect(link);}}),10);
            label(body,tr("Audio","ऑडियो"),14,muted,14);
            final RadioGroup g=new RadioGroup(a);
            final int sel=tab==2?(mode==4||mode==5?mode:7):mode;
            radio(g,107,"MP3    ·    Fast   /   160 kbps",sel==7);
            radio(g,104,"MP3    ·    High quality",sel==4);
            radio(g,105,"M4A    ·    Fastest if AAC available",sel==5);
            label(g,tr("Video","वीडियो"),14,muted,12);
            radio(g,100,one&&YouTubeFormats.matches(link)?"MP4    ·    Highest available":"Best available",sel==0);
            radio(g,106,"MP4    ·    Video",sel==6);
            for(int n=1;n<=3;n++)radio(g,100+n,formats()[n],sel==n);
            add(body,g,0);
            label(panel,tr("Save to   ","फ़ोल्डर   ")+location(),12,muted,7).setMaxLines(1);
            add(panel,button(tr("Download","डाउनलोड"),true,new Runnable(){public void run(){
                int id=g.getCheckedRadioButtonId();int exact=id>=10000?id-10000:0;submitted[0]=one;d.dismiss();begin(batch,exact>0?6:id-100,exact);
            }}),12);
            d.setContentView(panel);d.show();Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(0));w.setGravity(Gravity.BOTTOM);w.setLayout(-1,-2);
            if(!one)return;
            Transfer.cancelled=false;
            final MediaRuntime.Scan scan=new MediaRuntime.Scan(link);
            final Runnable timeout=new Runnable(){public void run(){scan.run();meta.setText("Use a preset or try later");}};
            root.postDelayed(timeout,90000);
            d.setOnDismissListener(new DialogInterface.OnDismissListener(){public void onDismiss(DialogInterface z){if(!submitted[0]){root.removeCallbacks(timeout);scan.run();}if(sheet==d)sheet=null;}});
            new Thread(new Runnable(){public void run(){
                try{
                    final JSONObject data=new JSONObject(MediaRuntime.open(a).probe(scan));
                    final JSONArray all=data.optJSONArray("formats");
                    final java.util.SortedMap<Integer,Integer> sizes=YouTubeFormats.fromFormats(all==null?new JSONArray():all);
                    final String title=data.optString("title",Uri.parse(link).getHost());
                    final int sec=data.optInt("duration");
                    final long bytes=data.optLong("filesize",data.optLong("filesize_approx"));
                    final java.util.Map<Integer,String> hints=new java.util.HashMap<Integer,String>();
                    for(int height:sizes.values())hints.put(height,estimate(all,height));
                    a.runOnUiThread(new Runnable(){public void run(){
                        root.removeCallbacks(timeout);
                        if(scan.stopped||!d.isShowing()||a.isDestroyed())return;
                        name.setText(title);
                        meta.setText(Uri.parse(link).getHost()+(sec>0?String.format(Locale.ROOT,"   ·   %d:%02d",sec/60,sec%60):"")+(bytes>0?"   ·   ~"+android.text.format.Formatter.formatFileSize(a,bytes):""));
                        if(YouTubeFormats.matches(link)&&!sizes.isEmpty()){
                            int idx=5;
                            for(java.util.Map.Entry<Integer,Integer> entry:sizes.entrySet()){
                                int h=entry.getValue(),edge=entry.getKey();
                                radio(g,10000+h,"MP4    ·    "+edge+"p"+(h!=edge?"   "+edge+" × "+h:"")+hints.get(h),false);
                                View last=g.getChildAt(g.getChildCount()-1);
                                g.removeView(last);g.addView(last,idx++);
                            }
                        }
                    }});
                    final String pic=data.optString("thumbnail","");
                    if(!scan.stopped&&d.isShowing()&&pic.startsWith("https://"))loadArt(pic,photo,scan);
                }catch(Exception e){
                    final String reason=Links.failure(e);
                    a.runOnUiThread(new Runnable(){public void run(){root.removeCallbacks(timeout);if(!scan.stopped&&d.isShowing())meta.setText(reason+" · Presets available");}});
                }
            }},"format-lookup").start();
        }
        void loadArt(String url,final ImageView photo,MediaRuntime.Scan scan){
            final int token=hub.generation;
            final Bitmap cached=cache.get(url);
            if(cached!=null){a.runOnUiThread(new Runnable(){public void run(){if(hub.current(token))photo.setImageBitmap(cached);}});return;}
            javax.net.ssl.HttpsURLConnection c=null;
            try{
                c=WebMedia.get(url);
                if(c.getResponseCode()!=200||c.getContentLength()>2000000||!String.valueOf(c.getContentType()).startsWith("image/"))return;
                java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
                try(java.io.InputStream in=c.getInputStream()){
                    byte[] b=new byte[8192];int n;
                    while((n=in.read(b))!=-1){if(!hub.current(token)||scan.stopped||out.size()+n>2000000)return;out.write(b,0,n);}
                }
                byte[] raw=out.toByteArray();BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
                BitmapFactory.decodeByteArray(raw,0,raw.length,opts);if(opts.outWidth<1||opts.outHeight<1||Math.max(opts.outWidth,opts.outHeight)>32768)return;opts.inJustDecodeBounds=false;opts.inSampleSize=1;
                while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>256)opts.inSampleSize*=2;
                final Bitmap image=BitmapFactory.decodeByteArray(raw,0,raw.length,opts);
                if(image!=null&&hub.current(token)){cache.put(url,image);a.runOnUiThread(new Runnable(){public void run(){if(hub.current(token)&&photo.isAttachedToWindow())photo.setImageBitmap(image);}});}
            }catch(OutOfMemoryError e){cache.evictAll();}catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
        }
        // GUIDE
    }
}
