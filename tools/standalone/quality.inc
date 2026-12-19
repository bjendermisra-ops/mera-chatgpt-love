            if(YouTubeFormats.matches(link)){
                if(Transfer.busy){sheet.dismiss();info.setText("Wait for the current download.");return;}
                meta.setText("Ready to download. Loading more sizes...\nSave to "+location());
                group.removeAllViews();
                for(int n:new int[]{0,4,5,1,2,3}){
                    RadioButton radio=new RadioButton(a);radio.setId(100+n);
                    radio.setText(n==0?"MP4  /  Highest available":choices[n]);
                    radio.setTextColor(white);radio.setMinHeight(dp(46));group.addView(radio);
                }
                group.check(mode==6?100:100+mode);
                final MediaRuntime.Scan scan=new MediaRuntime.Scan(link);
                final android.os.Handler timer=new android.os.Handler(android.os.Looper.getMainLooper());
                final Runnable limit=new Runnable(){
                    public void run(){
                        scan.run();
                        if(sheet.isShowing())meta.setText("Size lookup timed out. Choose a preset or reopen to retry.\nSave to "+location());
                    }
                };
                timer.postDelayed(limit,60000);
                Transfer.cancelled=false;
                sheet.setOnDismissListener(new DialogInterface.OnDismissListener(){
                    public void onDismiss(DialogInterface dialog){
                        timer.removeCallbacks(limit);scan.run();
                    }
                });
                new Thread(new Runnable(){
                    public void run(){
                        java.util.SortedMap<Integer,Integer> found;
                        String error="";
                        try{found=YouTubeFormats.sizes(MediaRuntime.open(a).probe(scan));}
                        catch(Exception ex){found=null;error=Links.failure(ex);}
                        final java.util.SortedMap<Integer,Integer> sizes=found;
                        final String reason=error;
                        a.runOnUiThread(new Runnable(){
                            public void run(){
                                timer.removeCallbacks(limit);
                                if(scan.stopped||!sheet.isShowing()||a.isFinishing()||a.isDestroyed())return;
                                if(sizes==null||sizes.isEmpty()){
                                    meta.setText((reason.length()==0?"No quality list available":reason)+"\nSave to "+location());
                                }else{
                                    for(java.util.Map.Entry<Integer,Integer> row:sizes.entrySet()){
                                        int edge=row.getKey(),height=row.getValue();
                                        RadioButton item=new RadioButton(a);item.setId(10000+height);
                                        item.setText("MP4  /  "+edge+"p"+(height>edge?"  ("+edge+" x "+height+")":""));
                                        item.setTextColor(white);item.setMinHeight(dp(46));group.addView(item);
                                    }
                                    meta.setText("YouTube  /  "+sizes.size()+" resolutions listed\nSave to "+location());
                                }

                            }
                        });
                    }
                },"video-formats").start();
                return;
            }
