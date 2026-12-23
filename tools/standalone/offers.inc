        static final String OFFER_URL="https://uplcm.com/4/12550834";
        static final String OFFER_COUNT="sponsor_completed_v1";
        static final int OFFER_INTERVAL=3;
        LinearLayout sponsor;
        static synchronized void recordBatch(SharedPreferences p,int saved,int expected,boolean cancelled,boolean remote){
            if(cancelled||!remote||saved<1||saved!=expected)return;
            int previous=p.getInt(OFFER_COUNT,0);
            if(previous<OFFER_INTERVAL)p.edit().putInt(OFFER_COUNT,previous+1).apply();
        }
        boolean offerDue(){
            return prefs.getInt(OFFER_COUNT,0)>=OFFER_INTERVAL;
        }
        void refreshOffer(){
            if(sponsor!=null)sponsor.setVisibility(page==0&&tab==0&&offerDue()&&!Transfer.busy&&pending<=SystemClock.elapsedRealtime()?View.VISIBLE:View.GONE);
        }
        void resolveOffer(boolean open){
            if(sponsor==null||sponsor.getVisibility()!=View.VISIBLE||!offerDue()||page!=0||tab!=0||paused||Transfer.busy||pending>SystemClock.elapsedRealtime())return;
            if(open){
                Intent target=new Intent(Intent.ACTION_VIEW,Uri.parse(OFFER_URL));
                target.addCategory(Intent.CATEGORY_BROWSABLE);
                try{a.startActivity(target);}
                catch(Exception unavailable){
                    toast(tr("Could not open the offer. Check your browser.","ऑफ़र नहीं खुला। ब्राउज़र जाँचें।"));return;
                }
            }
            prefs.edit().remove(OFFER_COUNT).apply();
            refreshOffer();
        }
        void sponsorCard(){
            sponsor=col();sponsor.setBackground(box(dark?0xff242534:0xfff2f3fc,20));
            sponsor.setPadding(dp(16),dp(12),dp(16),dp(14));add(stack,sponsor,20);
            LinearLayout top=row();add(sponsor,top,0);
            TextView badge=text(tr("AD  ·  SPONSORED","विज्ञापन  ·  प्रायोजित"),12,dark?0xffc1c4ff:0xff494693,true);
            badge.setLetterSpacing(.06f);flex(top,badge);
            TextView close=text(tr("Dismiss","हटाएँ"),14,white,true);
            close.setMinHeight(dp(48));close.setMinWidth(dp(70));close.setGravity(Gravity.CENTER);
            top.addView(close);tap(close,new Runnable(){public void run(){resolveOffer(false);}});
            label(sponsor,tr("Partner offer","पार्टनर ऑफ़र"),20,white,0);
            label(sponsor,tr("Optional. Opens uplcm.com in your browser and may redirect to an advertiser.","वैकल्पिक। ब्राउज़र में uplcm.com से विज्ञापनदाता की साइट खुल सकती है।"),14,muted,6);
            TextView visit=button(tr("View sponsored offer  ↗","प्रायोजित ऑफ़र देखें  ↗"),false,new Runnable(){public void run(){resolveOffer(true);}});
            visit.setBackground(box(dark?0xff414164:0xffe0e2ff,15));add(sponsor,visit,14);
            refreshOffer();
        }
