            if(YouTubeFormats.matches(link)){
                if(Transfer.busy){sheet.dismiss();info.setText("Wait for the current download.");return;}
                meta.setText("Checking YouTube resolutions...\nSave to "+location());
                group.removeAllViews();
                for(int n:new int[]{0,4,5}){
                    RadioButton radio=new RadioButton(a);radio.setId(100+n);
                    radio.setText(n==0?"MP4  /  Highest available":choices[n]);
                    radio.setTextColor(white);radio.setMinHeight(dp(46));group.addView(radio);
                }
                group.check(mode==4||mode==5?100+mode:100);
                confirm.setEnabled(false);confirm.setText("Checking formats...");
                Transfer.cancelled=false;
                sheet.setOnDismissListener(new DialogInterface.OnDismissListener(){
                    public void onDismiss(DialogInterface dialog){
                        if(!confirm.isEnabled()&&!Transfer.busy)MediaRuntime.cancel();
                    }
                });
                new Thread(new Runnable(){
                    public void run(){
                        java.util.SortedMap<Integer,Integer> found;
                        String error="";
                        try{found=YouTubeFormats.sizes(MediaRuntime.open(a).probe(link));}
                        catch(Exception ex){found=null;error=Links.failure(ex);}
                        final java.util.SortedMap<Integer,Integer> sizes=found;
                        final String reason=error;
                        a.runOnUiThread(new Runnable(){
                            public void run(){
                                if(!sheet.isShowing()||a.isFinishing()||a.isDestroyed())return;
                                if(sizes==null||sizes.isEmpty()){
                                    meta.setText((reason.length()==0?"No quality list available":reason)+"\nSave to "+location());
                                }else{
                                    int preferred=mode>=1&&mode<=3?new int[]{0,1080,720,480}[mode]:0;
                                    for(java.util.Map.Entry<Integer,Integer> row:sizes.entrySet()){
                                        int edge=row.getKey(),height=row.getValue();
                                        RadioButton item=new RadioButton(a);item.setId(10000+height);
                                        item.setText("MP4  /  "+edge+"p"+(height>edge?"  (vertical)":""));
                                        item.setTextColor(white);item.setMinHeight(dp(46));group.addView(item);
                                        if(preferred>0&&edge<=preferred&&group.getCheckedRadioButtonId()==100){
                                            group.check(item.getId());preferred=0;
                                        }
                                    }
                                    meta.setText("YouTube  /  "+sizes.size()+" resolutions listed\nSave to "+location());
                                }
                                confirm.setText("Download");confirm.setEnabled(true);
                            }
                        });
                    }
                },"video-formats").start();
                return;
            }
