"""Standalone Sketchware activity and service UI adapters."""
from pathlib import Path

def part(name):
    return Path(__file__).with_name(name+'.inc').read_text()

def home(s):
    s=s.replace('ScrollView scroll=new','final ScrollView scroll=new')
    s=s.replace('        void show(){','''        long pending;
        Runnable monitor;
        TextView inside(LinearLayout parent,int size,int color){
            TextView t=new TextView(a);t.setTextSize(size);t.setTextColor(color);
            t.setPadding(0,dp(5),0,dp(5));parent.addView(t,-1,-2);return t;
        }
        void show(){''')
    s=s.replace('label("↓   F L O W S A V E",14,mint,4);','label("↓   FlowSave",21,mint,0).setTypeface(android.graphics.Typeface.DEFAULT_BOLD);')
    s=s.replace('label("Save for later",34,white,27)','label("New download",28,white,18)').replace('Up to 10 links  ·  One format per batch','Up to 10 links  ·  One format per batch')
    s=s.replace('Paste an https:// link','Paste a video or audio link').replace('topMargin=dp(26)','topMargin=dp(16)').replace('input.setMaxLines(5)','input.setMaxLines(3)')
    s=s.replace('action("Paste links",0xff23354b).','final TextView paste=action("Paste",0xff23354b);paste.')
    s=s.replace('folder=action("Save to   /   "+location(),0xff23354b);','''LinearLayout controls=new LinearLayout(a);
            stack.removeView(paste);stack.removeView(format);
            controls.addView(paste,new LinearLayout.LayoutParams(0,-1,2));
            LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(0,-1,3);right.leftMargin=dp(10);
            controls.addView(format,right);
            LinearLayout.LayoutParams buttons=new LinearLayout.LayoutParams(-1,-2);buttons.topMargin=dp(10);
            stack.addView(controls,buttons);
            folder=action("Save to   /   "+location(),0xff142235);
            folder.setTextColor(muted);folder.setTextSize(14);''')
    s=s.replace('action("Review download   ↓",mint).','final TextView reviewButton=action("Review download   ↓",mint);reviewButton.')
    i=s.index('            label("TRY A SAMPLE')
    j=s.index('            label("Use only media',i)
    s=s[:i]+'''            TextView samples=action("Try a sample link",ink);samples.setTextSize(14);samples.setTextColor(muted);
            samples.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
                new AlertDialog.Builder(a).setTitle("Sample links").setItems(new String[]{"Flower  ·  MP4","Two links  ·  MP4 + OGG"},new DialogInterface.OnClickListener(){
                    public void onClick(DialogInterface d,int n){
                        input.setText("https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4"+(n==1?"\\nhttps://upload.wikimedia.org/wikipedia/commons/c/c8/Example.ogg":""));
                        scroll.smoothScrollTo(0,0);
                    }
                }).show();
            }});
'''+s[j:]
    s=s[:s.index('            // STATUS')]+part('status')+s[s.index('            // END STATUS'):]
    s=s.replace('info.setText("Starting…");','pending=SystemClock.elapsedRealtime()+5000;info.removeCallbacks(monitor);monitor.run();')
    return s

def service(s):
    s=s.replace("        manager.notify(12,note(message,true));","")
    s=s.replace('    static volatile boolean busy;',part('phases')+'    static volatile boolean busy;')
    s=s.replace('        busy=true;', '''        started=SystemClock.elapsedRealtime();source="NEW DOWNLOAD";
        details="Getting local tools ready. First use can take longer.";
        percent=-1;cancelled=false;report="";message="Preparing download";busy=true;''')
    s=s.replace('        message="Preparing download…";','')
    s=s.replace('        message=prefix+"  ·  Checking…";','''        source=prefix;firstTrack=processing=0;
        stage("Connecting to source",-1,"Requesting media details. You can switch apps while you wait.");''')
    i=s.index('        dl.run(req,')
    j=s.index('        if(cancelled)',i)
    s=s[:i]+'''        dl.run(req,new MediaRuntime.Listener(){
            public void update(String title,int n,String detail){stage(title,n,detail);}
        });
        stage("Verifying file",-1,"Checking the downloaded media");
'''+s[j:]
    s=s.replace('        message="Saving file…";','        stage("Saving file",-1,"Copying to your selected folder");')
    s=s.replace('final String status=summary;', 'final String status=summary+"   ·   "+((SystemClock.elapsedRealtime()-started)/1000)+"s";')
    s=s.replace('while((n=in.read(block))!=-1)out.write(block,0,n);','while((n=in.read(block))!=-1){if(cancelled)throw new IOException();out.write(block,0,n);}')
    s=s.replace('String link=urls.get(i);','linkStart=i==0?started:SystemClock.elapsedRealtime();String link=urls.get(i);')
    s=s.replace('saved++;','report+=timings();saved++;')
    return s

def theme(s):
    i=s.index('            label("↓   FlowSave"')
    j=s.index('            input=new EditText',i)
    s=s[:i]+part('hero')+s[j:]
    s=s.replace('            final TextView reviewButton=',part('quick')+'            final TextView reviewButton=')
    s=s.replace('action("Review download   ↓",mint)','action("Choose quality   /   Review links",0xff271416)')
    s=s.replace('reviewButton.setEnabled(!running);','reviewButton.setEnabled(!running);quick.setEnabled(!running);quick.setAlpha(running?0.4f:1f);')
    s=s.replace('dp(23),dp(28),dp(23)','dp(18),dp(10),dp(18)')
    s=s.replace('Paste a video or audio link','Paste up to 10 links, one per line')
    s=s.replace('g.setColor(c);g.setCornerRadius(dp(16));','''g.setColor(c);g.setCornerRadius(dp(10));
            if(c==mint){
                g.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
                g.setColors(new int[]{0xffffc55f,0xffff693d});
            }else if(c!=ink)g.setStroke(dp(1),0xff493033);''')
    s=s.replace('t.setBackground(box(color));','t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x38ffbd81),box(color),null));')
    for old,new in [('70f5ca','ffb85b'),('0d1420','080709'),('abbcd0','c8b9b4'),('f3f6ff','fff6ea'),('1b2a3c','141113'),('23354b','21191b'),('142235','181214'),('1c293b','141113'),('132d35','201113'),('2b5558','903523'),('355056','512327')]:
        s=s.replace('0xff'+old,'0xff'+new)
    s=s.replace('group.addView(', 'group.addView(').replace('final RadioGroup group=new RadioGroup(a);','''final RadioGroup group=new RadioGroup(a);
            group.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener(){
                public void onChildViewAdded(View p,View child){
                    if(child instanceof RadioButton)((RadioButton)child).setButtonTintList(android.content.res.ColorStateList.valueOf(mint));
                }
                public void onChildViewRemoved(View p,View child){}
            });''')
    return s
