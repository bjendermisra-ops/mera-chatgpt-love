            final LinearLayout card=new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable shape=box(0xff132d35);shape.setStroke(dp(1),0xff2b5558);
            card.setBackground(shape);card.setPadding(dp(18),dp(16),dp(18),dp(12));
            LinearLayout.LayoutParams cardParams=new LinearLayout.LayoutParams(-1,-2);
            cardParams.topMargin=dp(16);stack.addView(card,1,cardParams);
            final TextView source=inside(card,13,mint);
            final TextView title=inside(card,22,white);
            title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            title.setAccessibilityLiveRegion(1);
            final ProgressBar bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
            bar.setMax(100);
            android.content.res.ColorStateList color=android.content.res.ColorStateList.valueOf(mint);
            bar.setIndeterminateTintList(color);bar.setProgressTintList(color);
            bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff355056));
            card.addView(bar,-1,dp(18));
            final TextView detail=inside(card,14,white);
            final TextView hint=inside(card,13,muted);
            final TextView stop=inside(card,15,0xffffb9b9);
            stop.setGravity(Gravity.CENTER);stop.setMinHeight(dp(48));
            stop.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
                Transfer.cancel();stop.setEnabled(false);stop.setText("Stopping…");
            }});
            stack.removeView(info);stack.addView(info,2);
            final TextView report=new TextView(a);report.setTextColor(muted);report.setTextSize(14);
            report.setPadding(0,dp(8),0,dp(8));report.setTextIsSelectable(true);
            stack.addView(report,stack.indexOfChild(info)+1,new LinearLayout.LayoutParams(-1,-2));
            final TextView savedHelp=action("Find saved files",0xff0d2021);
            stack.removeView(savedHelp);stack.addView(savedHelp,stack.indexOfChild(report)+1);
            savedHelp.setOnClickListener(new View.OnClickListener(){public void onClick(View v){showGuide(true);}});
            Runnable watch=new Runnable(){
                boolean active;
                String last="";
                public void run(){
                    if(a.isDestroyed()||a.isFinishing())return;
                    boolean busy=Transfer.busy;
                    if(busy)pending=0;
                    long now=SystemClock.elapsedRealtime();
                    boolean running=busy||pending>now;
                    if(active!=running){state.setText(running?"●  ACTIVE":"●  STANDBY");motion.invalidate();}
                    if(busy)motion.invalidate();
                    card.setVisibility(running?View.VISIBLE:View.GONE);
                    reviewButton.setEnabled(!running);
                    reviewButton.setAlpha(running?0.45f:1f);
                    if(running&&!active){
                        input.clearFocus();
                        ((android.view.inputmethod.InputMethodManager)a.getSystemService("input_method")).hideSoftInputFromWindow(input.getWindowToken(),0);
                        scroll.post(new Runnable(){public void run(){scroll.scrollTo(0,0);}});
                    }
                    String msg=Transfer.message;
                    if(running){
                        long seconds=busy?Math.max(0,now-Transfer.started)/1000:0;
                        boolean stopping=busy&&Transfer.cancelled;
                        int n=busy&&!stopping?Transfer.percent:-1;
                        source.setText(busy?Transfer.source:"NEW DOWNLOAD");
                        String heading=stopping?"Stopping…":busy?msg:"Starting download";
                        if(!heading.contentEquals(title.getText()))title.setText(heading);
                        bar.setIndeterminate(n<0);if(n>=0)bar.setProgress(n);
                        detail.setText((n>=0?n+"%   ·   ":"")+String.format(java.util.Locale.ROOT,"%02d:%02d",seconds/60,seconds%60)+" elapsed");
                        hint.setText(stopping?"Cleaning up temporary files":busy?Transfer.details:"Preparing the download service");
                        stop.setEnabled(busy&&!stopping);stop.setText(stopping?"Stopping…":"Cancel download");
                        stop.setVisibility(busy?View.VISIBLE:View.GONE);
                    }else if(active||!msg.equals(last)){
                        info.setText(pending>0?"Could not start. Please try again.":msg);
                        pending=0;last=msg;
                    }
                    info.setVisibility(running||"Ready".contentEquals(info.getText())?View.GONE:View.VISIBLE);
                    active=running;
                    String log=Transfer.report;
                    savedHelp.setVisibility(!running&&log.contains("✓")?View.VISIBLE:View.GONE);
                    report.setVisibility(!running&&!log.isEmpty()?View.VISIBLE:View.GONE);
                    if(!log.contentEquals(report.getText()))report.setText(log);
                    info.postDelayed(this,running?300:650);
                }
            };
            monitor=watch;watch.run();
            final android.content.Context app=a.getApplicationContext();
            new Thread(new Runnable(){public void run(){
                try{MediaRuntime.open(app);}catch(Exception ignored){}
            }},"prepare-local-files").start();
