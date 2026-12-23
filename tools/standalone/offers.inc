        static final String OFFER_COUNT="fs_unity_batches_v1";
        static final int OFFER_INTERVAL=3;
        static volatile long dueTransfer=-1;
        static synchronized void recordBatch(SharedPreferences p,int saved,int expected,boolean cancelled,boolean remote){
            dueTransfer=-1;
            if(cancelled||!remote||saved<1||saved!=expected)return;
            int n=p.getInt(OFFER_COUNT,0)+1;
            p.edit().putInt(OFFER_COUNT,n%OFFER_INTERVAL).apply();
            if(n==OFFER_INTERVAL)dueTransfer=Transfer.started;
        }
        void completionOffer(){
            if(dueTransfer<0||dueTransfer!=Transfer.started)return;
            dueTransfer=-1;
            if(prefs.getInt(HOME_ADS,0)==-1||page!=0||tab!=0||!safeAdBreak()||adBreak())return;
            long last=prefs.getLong("fs_last_full",0);
            if(System.currentTimeMillis()-last<120000L)return;
            if(inter.ready())inter.show();
            else if(!sdkReady&&homeAllowed()&&homeWeb==null)loadHomeAd(true);
        }
        // Resolve Unity at runtime because Sketchware backups reference device-local libraries.
        static final String GAME="6088062", ADS="com.unity3d.ads.", BANNERS="com.unity3d.services.banners.";
        static final boolean TEST_MODE=true;
        boolean disposed,initializing,sdkReady,showing;
        int initSeq,showSeq,initFailures,bannerFailures;
        long initRetry,bannerRetry,bannerDeadline,showDeadline;
        String sdkState="Not started",bannerState="Waiting for Home";
        FrameLayout bannerFrame;
        View bannerView;
        final VideoSlot inter=new VideoSlot("Interstitial_Android",false);
        final VideoSlot reward=new VideoSlot("Rewarded_Android",true);
        final Handler adHandler=new Handler(Looper.getMainLooper());
        boolean adBreak(){return prefs.getLong("fs_pause_ads",0)>System.currentTimeMillis();}
        boolean safeAdBreak(){
            return !disposed&&!paused&&!showing&&!Transfer.busy&&pending<=SystemClock.elapsedRealtime()
                &&a.hasWindowFocus()&&!a.isFinishing()&&!a.isDestroyed()&&sheet==null&&guide==null
                &&viewer==null&&placementDialog==null;
        }
        static long retryDelay(int n){return Math.min(300000L,5000L<<Math.min(n,6));}
        interface Event {void fire(String name,Object[] args);}
        Object listen(Class<?> type,final Event event){
            return java.lang.reflect.Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},new java.lang.reflect.InvocationHandler(){
                public Object invoke(Object proxy,java.lang.reflect.Method method,final Object[] args){
                    final String name=method.getName();
                    if(name.equals("hashCode"))return System.identityHashCode(proxy);
                    if(name.equals("equals"))return proxy==args[0];
                    if(name.equals("toString"))return "FlowSave Unity listener";
                    adHandler.post(new Runnable(){public void run(){if(!disposed)event.fire(name,args);}});
                    return null;
                }
            });
        }
        static String reason(Throwable t){
            Throwable c=t.getCause()==null?t:t.getCause();
            return c.getClass().getSimpleName();
        }
        void tickAds(){
            if(disposed||paused||a.isFinishing()||a.isDestroyed())return;
            long now=SystemClock.elapsedRealtime();
            if(showing&&now>=showDeadline&&a.hasWindowFocus()){showing=false;showSeq++;}
            if(prefs.getInt(HOME_ADS,0)==-1||adBreak()||showing||guide!=null||placementDialog!=null)return;
            if(!sdkReady){
                if(!initializing&&now>=initRetry)initUnity();
                return;
            }
            if(!Transfer.busy){inter.preload(now);reward.preload(now);}
            if(page==0&&tab==0&&bannerFrame==null&&!adBreak()&&input!=null&&input.length()==0&&sheet==null&&!active){page(0);return;}
            if(bannerView!=null&&bannerDeadline>0&&now>=bannerDeadline)bannerFailure("Timeout");
            if(bannerFrame!=null&&bannerView==null&&homeWeb==null&&now>=bannerRetry&&page==0&&tab==0
                &&bannerFrame.getWidth()>=dp(320)&&bannerFrame.isAttachedToWindow())loadBanner();
        }
        void initFailure(String msg){
            initializing=false;sdkState=msg;initRetry=SystemClock.elapsedRealtime()+retryDelay(initFailures++);
            if(bannerFrame!=null)bannerFrame.setVisibility(View.GONE);if(placement!=null&&homeWeb==null)renderSlot();
        }
        void initUnity(){
            final int seq=++initSeq;initializing=true;sdkState="Connecting";
            try{
                Class<?> sdk=Class.forName(ADS+"UnityAds");
                if(Boolean.TRUE.equals(sdk.getMethod("isInitialized").invoke(null))){initializing=false;sdkReady=true;sdkState="Initialized";if(bannerFrame!=null)bannerFrame.setVisibility(View.INVISIBLE);releasePlacement();return;}
                Class<?> listener=Class.forName(ADS+"IUnityAdsInitializationListener");
                Object cb=listen(listener,new Event(){public void fire(String name,Object[] args){
                    if(seq!=initSeq||!initializing)return;
                    if(name.equals("onInitializationComplete")){
                        initializing=false;sdkReady=true;sdkState="Ready";if(bannerFrame!=null)bannerFrame.setVisibility(View.INVISIBLE);releasePlacement();tickAds();
                    }else initFailure("Init failed: "+args[0]);
                }});
                sdk.getMethod("initialize",Context.class,String.class,Boolean.TYPE,listener).invoke(null,a.getApplicationContext(),GAME,TEST_MODE,cb);
                adHandler.postDelayed(new Runnable(){public void run(){if(initializing&&seq==initSeq)initFailure("Init timeout");}},22000L);
            }catch(Exception e){initFailure("Check Unity SDK: "+reason(e));}
            catch(LinkageError e){initFailure("Dependency: "+reason(e));}
        }
        void dropBanner(){
            View old=bannerView;bannerView=null;bannerDeadline=0;
            if(old==null)return;
            if(old.getParent() instanceof ViewGroup)((ViewGroup)old.getParent()).removeView(old);
            try{old.getClass().getMethod("destroy").invoke(old);}catch(Exception ignored){}catch(LinkageError ignored){}
        }
        void bannerFailure(String msg){
            dropBanner();bannerState=msg;bannerRetry=SystemClock.elapsedRealtime()+retryDelay(bannerFailures++);
            if(bannerFrame!=null)bannerFrame.setVisibility(View.GONE);
        }
        void loadBanner(){
            try{
                Class<?> cls=Class.forName(BANNERS+"BannerView"),size=Class.forName(BANNERS+"UnityBannerSize"),listener=Class.forName(BANNERS+"BannerView$IListener");
                Object format=size.getConstructor(Integer.TYPE,Integer.TYPE).newInstance(320,50);
                final View v=(View)cls.getConstructor(Context.class,String.class,size).newInstance(a,"Banner_Android",format);
                bannerView=v;bannerState="Loading";bannerDeadline=SystemClock.elapsedRealtime()+25000;
                cls.getMethod("setListener",listener).invoke(v,listen(listener,new Event(){public void fire(String name,Object[] args){
                    if(v!=bannerView)return;
                    if(name.equals("onBannerFailedToLoad"))bannerFailure("No fill or load failure");
                    else if(name.equals("onBannerLoaded")||name.equals("onBannerShown")){
                        bannerState=name.equals("onBannerShown")?"Showing":"Loaded";bannerFailures=0;bannerDeadline=0;
                    }
                }}));
                bannerFrame.setVisibility(View.VISIBLE);
                bannerFrame.addView(v,new FrameLayout.LayoutParams(dp(320),dp(50),Gravity.CENTER));
                cls.getMethod("load").invoke(v);
            }catch(Exception e){bannerFailure(reason(e));}catch(LinkageError e){bannerFailure(reason(e));}
        }
        final class VideoSlot {
            final String id;final boolean rewarded;
            int seq,failures;long retry,deadline,until;
            String state="Idle";
            VideoSlot(String unit,boolean isReward){id=unit;rewarded=isReward;}
            boolean ready(){return until>SystemClock.elapsedRealtime();}
            void fail(String msg){state=msg;deadline=until=0;retry=SystemClock.elapsedRealtime()+retryDelay(failures++);}
            void preload(long now){
                if(deadline>0&&now>=deadline)fail("Load timeout");
                if(ready()||deadline>0||now<retry)return;
                final int token=++seq;deadline=now+25000L;state="Loading";
                try{
                    Class<?> listener=Class.forName(ADS+"IUnityAdsLoadListener");
                    Class.forName(ADS+"UnityAds").getMethod("load",String.class,listener).invoke(null,id,listen(listener,new Event(){
                        public void fire(String method,Object[] args){
                            if(seq!=token||deadline==0||!id.equals(args[0]))return;
                            if(method.equals("onUnityAdsAdLoaded")){
                                deadline=0;until=SystemClock.elapsedRealtime()+1500000L;failures=0;state="Ready";
                            }else fail("Load: "+args[1]);
                        }
                    }));
                }catch(Exception e){fail(reason(e));}catch(LinkageError e){fail(reason(e));}
            }
            void show(){
                if(!ready()||!safeAdBreak()||adBreak())return;
                final int token=++showSeq;showing=true;until=0;state="Opening";showDeadline=SystemClock.elapsedRealtime()+180000L;
                try{
                    Class<?> listener=Class.forName(ADS+"IUnityAdsShowListener"),options=Class.forName(ADS+"UnityAdsShowOptions");
                    Class.forName(ADS+"UnityAds").getMethod("show",Activity.class,String.class,options,listener).invoke(null,a,id,options.getConstructor().newInstance(),listen(listener,new Event(){
                        public void fire(String method,Object[] args){
                            if(!showing||token!=showSeq||!id.equals(args[0]))return;
                            if(method.equals("onUnityAdsShowStart")){
                                state="Showing";prefs.edit().putLong("fs_last_full",System.currentTimeMillis()).apply();return;
                            }
                            if(method.equals("onUnityAdsShowClick"))return;
                            showing=false;showSeq++;
                            if(method.equals("onUnityAdsShowFailure")){fail("Show: "+args[1]);return;}
                            state="Closed";
                            if(rewarded&&method.equals("onUnityAdsShowComplete")&&"COMPLETED".equals(String.valueOf(args[1]))){
                                prefs.edit().putLong("fs_pause_ads",System.currentTimeMillis()+1800000L).apply();
                                dropBanner();releasePlacement();toast(tr("Home ads paused for 30 minutes","होम विज्ञापन 30 मिनट बंद"));
                                if(page==2)page(2);
                            }
                            tickAds();
                        }
                    }));
                }catch(Exception e){showing=false;fail(reason(e));}catch(LinkageError e){showing=false;fail(reason(e));}
            }
        }
        void adSettings(){
            option(tr("Pause Home ads","होम विज्ञापन रोकें"),adBreak()?tr("Active","सक्रिय"):tr("Watch one complete ad for 30 minutes without Home ads","पूरा विज्ञापन देखें और 30 मिनट होम विज्ञापन रोकें"),new Runnable(){public void run(){
                if(adBreak())return;
                if(prefs.getInt(HOME_ADS,0)==-1){toast("Home ads are off");return;}
                if(!reward.ready()||!safeAdBreak()){toast(tr("Video not ready. Try later.","वीडियो अभी उपलब्ध नहीं है।"));tickAds();return;}
                reward.show();
            }});
            option(tr("Ad diagnostics","विज्ञापन स्थिति"),"Unity · "+(TEST_MODE?"Test":"Production")+" · "+sdkState,new Runnable(){public void run(){
                alert().setTitle("Ad diagnostics").setMessage("Unity: "+sdkState+"\nBanner: "+bannerState+"\nInterstitial: "+inter.state+"\nReward: "+reward.state+"\nSuccessful batches: "+prefs.getInt(OFFER_COUNT,0)+"/3\nMonetag Home: "+delivery).setPositiveButton("OK",null).show();
            }});
        }

        static final String HIDE_UNTIL="monetag_hide_until";
        void hideOffer(){prefs.edit().putLong(HIDE_UNTIL,System.currentTimeMillis()+1800000L).apply();}
        static final String HOME_ADS="home_ads_choice_v1";
        static final String LAST_HOME="home_ad_request_v1";
        android.webkit.WebView homeWeb;
        LinearLayout placement;
        Dialog placementDialog;
        void releasePlacement(){
            if(placementDialog!=null){Dialog old=placementDialog;placementDialog=null;old.dismiss();}
            android.webkit.WebView old=homeWeb;homeWeb=null;
            if(old!=null){
                if(old.getParent() instanceof ViewGroup)((ViewGroup)old.getParent()).removeView(old);
                old.destroy();
            }
            if(placement!=null)placement.setVisibility(View.GONE);
            placement=null;
        }
        void homeChoice(final boolean settings){
            DialogInterface.OnClickListener select=new DialogInterface.OnClickListener(){
                public void onClick(DialogInterface d,int which){
                    boolean yes=which==DialogInterface.BUTTON_POSITIVE;
                    prefs.edit().putInt(HOME_ADS,yes?1:-1).apply();
                    if(!yes){dropBanner();releasePlacement();}
                    if(settings)page(2);else page(0);
                }
            };
            alert().setTitle(tr("Home ads","होम विज्ञापन"))
                .setMessage(tr("Allow Unity, Monetag and partners to use cookies, IP address and device data to serve and measure Home ads? Downloads work either way. Change this in Settings.",
                    "क्या Unity, Monetag और सहयोगी होम पर विज्ञापन दिखाने और मापने के लिए कुकीज़, IP पता और डिवाइस डेटा इस्तेमाल कर सकते हैं? डाउनलोड दोनों तरह चलेगा। सेटिंग्स में बदलें।"))
                .setNeutralButton(tr("Privacy","गोपनीयता"),new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){launch("https://monetag.com/privacy/");}})
                .setNegativeButton(tr("No thanks","नहीं"),select).setPositiveButton(tr("Allow","अनुमति दें"),select).show();
        }
        String delivery="";
        boolean checking;
        boolean homeAllowed(){
            int c=prefs.getInt(HOME_ADS,0);
            return c!=-1&&("auto".equals(delivery)||("ask".equals(delivery)&&c==1));
        }
        void homeSlot(){
            if(adBreak()||prefs.getInt(HOME_ADS,0)==-1)return;
            bannerFrame=new FrameLayout(a);
            bannerFrame.setVisibility(View.INVISIBLE);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(50));lp.topMargin=dp(20);stack.addView(bannerFrame,lp);
            if(sdkReady)return;
            placement=col();placement.setVisibility(View.GONE);add(stack,placement,16);
            if(!delivery.isEmpty()){renderSlot();return;}
            if(checking)return;
            checking=true;
            new Thread(new Runnable(){public void run(){
                String value="off";
                java.net.HttpURLConnection connection=null;
                try{
                    connection=(java.net.HttpURLConnection)new java.net.URL("https://flowsave-web-gilt.vercel.app/api/home-config").openConnection();
                    connection.setConnectTimeout(3500);connection.setReadTimeout(3500);connection.setInstanceFollowRedirects(false);
                    if(connection.getResponseCode()==200){
                        java.io.InputStream in=connection.getInputStream();
                        try{
                            byte[] b=new byte[8];int n=0;
                            while(n<b.length){int r=in.read(b,n,b.length-n);if(r<0)break;n+=r;}
                            String out=new String(b,0,n,"UTF-8");
                            if(out.equals("ask")||out.equals("auto"))value=out;
                        }finally{in.close();}
                    }
                }catch(Exception ignored){}finally{if(connection!=null)connection.disconnect();}
                final String result=value;
                a.runOnUiThread(new Runnable(){public void run(){
                    checking=false;delivery=result;
                    if(!a.isDestroyed()&&!a.isFinishing())renderSlot();
                }});
            }},"home-config").start();
        }
        void renderSlot(){
            if(sdkReady||initializing||initFailures==0||adBreak()||placement==null||placement.getChildCount()>0||prefs.getInt(HOME_ADS,0)==-1)return;
            if("ask".equals(delivery)&&prefs.getInt(HOME_ADS,0)==0){
                placement.setVisibility(View.VISIBLE);
                add(placement,button(tr("Home ad preferences","होम विज्ञापन"),false,new Runnable(){public void run(){homeChoice(false);}}),0);
            }else if(homeAllowed()){
                final LinearLayout slot=placement;
                root.postDelayed(new Runnable(){public void run(){
                    if(slot==placement&&slot.isAttachedToWindow()&&a.hasWindowFocus())loadHomeAd(false);
                }},650);
            }
        }
        boolean loadHomeAd(boolean full){
            String stamp=LAST_HOME+(full?"_vignette":"_push");long now=System.currentTimeMillis(),last=prefs.getLong(stamp,0);
            if(sdkReady||adBreak()||paused||a.isFinishing()||a.isDestroyed()||page!=0||tab!=0||Transfer.busy||pending>SystemClock.elapsedRealtime()
                ||homeWeb!=null||placement==null||!homeAllowed()||prefs.getLong(HIDE_UNTIL,0)>now
                ||(now>=last&&now-last<(full?1800000L:600000L)))return false;
            try{
                final android.webkit.WebView w=new android.webkit.WebView(a);
                homeWeb=w;
                android.webkit.WebSettings cfg=w.getSettings();
                cfg.setAllowFileAccess(false);cfg.setAllowContentAccess(false);
                cfg.setJavaScriptCanOpenWindowsAutomatically(false);cfg.setSupportMultipleWindows(false);
                cfg.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
                cfg.setDomStorageEnabled(true);cfg.setJavaScriptEnabled(true);
                android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(w,false);
                w.setDownloadListener(new android.webkit.DownloadListener(){public void onDownloadStart(String u,String ag,String c,String m,long n){}});
                w.setWebViewClient(new android.webkit.WebViewClient(){
                    void fail(){if(homeWeb==w)releasePlacement();}
                    public boolean onRenderProcessGone(android.webkit.WebView v,android.webkit.RenderProcessGoneDetail d){fail();return true;}
                    public void onReceivedError(android.webkit.WebView v,android.webkit.WebResourceRequest r,android.webkit.WebResourceError e){if(r.isForMainFrame())fail();}
                    public void onReceivedHttpError(android.webkit.WebView v,android.webkit.WebResourceRequest r,android.webkit.WebResourceResponse r2){if(r.isForMainFrame())fail();}
                    public boolean shouldOverrideUrlLoading(android.webkit.WebView v,android.webkit.WebResourceRequest r){
                        Uri u=r.getUrl();
                        if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null)return true;
                        if(!r.isForMainFrame())return false;
                        if(homeWeb==w&&!paused&&r.hasGesture())try{a.startActivity(new Intent(Intent.ACTION_VIEW,u).addCategory(Intent.CATEGORY_BROWSABLE));}catch(Exception ignored){}
                        return true;
                    }
                });
                w.setWebChromeClient(new android.webkit.WebChromeClient(){
                    public void onReceivedTitle(android.webkit.WebView v,String title){if(homeWeb==w&&"Unavailable".equals(title))releasePlacement();}
                });
                LinearLayout holder=full?col():placement;
                holder.setBackground(box(card,16));holder.setVisibility(View.VISIBLE);
                LinearLayout head=row();add(holder,head,0);
                TextView badge=text(tr("  Advertisement","  विज्ञापन"),13,muted,true);flex(head,badge);
                head.addView(button(tr("Close ×","बंद करें ×"),false,new Runnable(){public void run(){hideOffer();releasePlacement();}}));
                holder.addView(w,-1,full?Math.min(dp(460),a.getResources().getDisplayMetrics().heightPixels/2):dp(168));
                if(full){
                    final Dialog dialog=placementDialog=new Dialog(a,theme());
                    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);dialog.setContentView(holder);
                    dialog.setOnDismissListener(new DialogInterface.OnDismissListener(){public void onDismiss(DialogInterface d){if(placementDialog==dialog){placementDialog=null;releasePlacement();}}});
                    dialog.show();dialog.getWindow().setLayout(-1,-2);
                }
                prefs.edit().putLong(stamp,now).apply();
                w.loadUrl("https://flowsave-web-gilt.vercel.app/api/home-placement?format="+(full?"vignette":"push"));
                return true;
            }catch(RuntimeException unavailable){releasePlacement();return false;}
        }
