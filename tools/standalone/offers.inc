        static final String OFFER_URL="https://uplcm.com/4/12550834";
        static final String OFFER_COUNT="sponsor_completed_v2";
        static final String HIDE_UNTIL="sponsor_hide_until";
        static final int OFFER_INTERVAL=4;
        static volatile long dueTransfer=-1;
        LinearLayout sponsor;
        static synchronized void recordBatch(SharedPreferences p,int saved,int expected,boolean cancelled,boolean remote){
            dueTransfer=-1;
            if(cancelled||!remote||saved<1||saved!=expected)return;
            int n=p.getInt(OFFER_COUNT,0)+1;
            p.edit().putInt(OFFER_COUNT,n%OFFER_INTERVAL).apply();
            if(n==OFFER_INTERVAL)dueTransfer=Transfer.started;
        }
        void refreshOffer(){
            if(sponsor!=null)sponsor.setVisibility(page==0&&tab==0&&!Transfer.busy&&pending<=SystemClock.elapsedRealtime()
                &&prefs.getLong(HIDE_UNTIL,0)<=System.currentTimeMillis()?View.VISIBLE:View.GONE);
        }
        void hideOffer(){
            prefs.edit().putLong(HIDE_UNTIL,System.currentTimeMillis()+1800000L).apply();
            refreshOffer();
        }
        void openOffer(){
            if(paused||a.isFinishing()||a.isDestroyed()||Transfer.busy)return;
            Intent target=new Intent(Intent.ACTION_VIEW,Uri.parse(OFFER_URL));
            target.addCategory(Intent.CATEGORY_BROWSABLE);
            try{a.startActivity(target);hideOffer();}
            catch(Exception unavailable){toast(tr("Cannot open the offer. Check your browser.","ब्राउज़र उपलब्ध नहीं है।"));}
        }
        void completionOffer(){
            if(dueTransfer<0||dueTransfer!=Transfer.started)return;
            dueTransfer=-1;
            if(paused||page!=0||tab!=0||sheet!=null||viewer!=null||!a.hasWindowFocus()
                ||a.isFinishing()||a.isDestroyed()||Transfer.busy||prefs.getLong(HIDE_UNTIL,0)>System.currentTimeMillis())return;
            try{
                alert().setTitle(tr("Sponsored offer","प्रायोजित ऑफ़र"))
                    .setMessage(tr("Your download is complete. Explore an optional offer in your browser via uplcm.com.",
                        "डाउनलोड पूरा हुआ। चाहें तो uplcm.com का ऑफ़र ब्राउज़र में देखें।"))
                    .setNegativeButton(tr("Close","बंद करें"),null)
                    .setPositiveButton(tr("View offer ↗","ऑफ़र देखें ↗"),new DialogInterface.OnClickListener(){
                        public void onClick(DialogInterface d,int i){openOffer();}
                    }).show();
                hideOffer();
            }catch(WindowManager.BadTokenException ignored){}
        }
        void sponsorCard(){
            sponsor=col();sponsor.setBackground(box(dark?0xff242534:0xfff2f3fc,20));
            sponsor.setPadding(dp(16),dp(6),dp(12),dp(12));add(stack,sponsor,20);
            LinearLayout top=row();add(sponsor,top,0);
            TextView badge=text(tr("AD  ·  SPONSORED","विज्ञापन  ·  प्रायोजित"),12,dark?0xffc1c4ff:0xff494693,true);
            badge.setLetterSpacing(.06f);flex(top,badge);
            TextView close=text(tr("Dismiss","हटाएँ"),14,white,true);
            close.setMinHeight(dp(48));close.setMinWidth(dp(72));close.setGravity(Gravity.CENTER);
            top.addView(close);tap(close,new Runnable(){public void run(){hideOffer();}});
            TextView visit=button(tr("View offer at uplcm.com ↗","uplcm.com पर ऑफ़र देखें ↗"),false,new Runnable(){public void run(){openOffer();}});
            visit.setBackground(box(dark?0xff414164:0xffe0e2ff,15));add(sponsor,visit,2);
            refreshOffer();
        }
