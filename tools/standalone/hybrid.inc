        void openGuide(final boolean saved){
            final String host="https://flowsave-web-gilt.vercel.app";
            final String page=host+(saved?"/saved.html":"/");
            final Dialog dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
            final LinearLayout screen=new LinearLayout(a);
            screen.setOrientation(LinearLayout.VERTICAL);screen.setBackgroundColor(ink);
            screen.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener(){
                public WindowInsets onApplyWindowInsets(View v,WindowInsets i){
                    v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
                }
            });
            final TextView close=inside(screen,16,white);close.setBackgroundColor(ink);close.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);close.setPadding(dp(18),0,dp(18),0);
            close.setMinHeight(dp(48));close.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);close.setText(tr("←   Back to FlowSave","←   FlowSave पर वापस जाएँ"));dialog.setOnKeyListener(new DialogInterface.OnKeyListener(){public boolean onKey(DialogInterface d,int key,KeyEvent e){if(key==KeyEvent.KEYCODE_BACK&&e.getAction()==KeyEvent.ACTION_UP){dialog.dismiss();return true;}return false;}});
            close.setOnClickListener(new View.OnClickListener(){public void onClick(View v){dialog.dismiss();}});
            final ProgressBar bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
            bar.setIndeterminate(true);screen.addView(bar,-1,dp(2));
            final TextView error=inside(screen,15,muted);error.setVisibility(View.GONE);
            error.setText("Guide unavailable. Check your connection and reopen the guide. Downloads are still available in the app.");
            error.setPadding(dp(18),dp(25),dp(18),dp(18));
            final android.webkit.WebView web=new android.webkit.WebView(a);
            screen.addView(web,new LinearLayout.LayoutParams(-1,0,1));
            web.setBackgroundColor(ink);
            android.webkit.WebSettings prefs=web.getSettings();
            prefs.setAllowFileAccess(false);prefs.setAllowContentAccess(false);
            prefs.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
            prefs.setDomStorageEnabled(true);prefs.setJavaScriptCanOpenWindowsAutomatically(false);
            prefs.setSupportMultipleWindows(false);
            prefs.setJavaScriptEnabled(true);
            android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
            web.setWebViewClient(new android.webkit.WebViewClient(){
                public boolean onRenderProcessGone(android.webkit.WebView view,android.webkit.RenderProcessGoneDetail detail){
                    if(dialog.isShowing())dialog.dismiss();
                    toast("Guide closed. You can reopen it.");
                    return true;
                }
                private void failed(){
                    bar.setVisibility(View.GONE);web.setVisibility(View.GONE);error.setVisibility(View.VISIBLE);
                }
                public boolean shouldOverrideUrlLoading(android.webkit.WebView view,android.webkit.WebResourceRequest req){
                    android.net.Uri uri=req.getUrl();
                    if(!"https".equalsIgnoreCase(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null)return true;
                    if(!req.isForMainFrame())return false;
                    String dest=uri.toString();
                    if(dest.equals(host+"/")||dest.equals(host+"/saved.html"))return false;
                    if(req.hasGesture()&&dest.equals(host+"/save.html")){dialog.dismiss();tab=0;page(0);return true;}
                    if(req.hasGesture())try{
                        Intent intent=new Intent(Intent.ACTION_VIEW,uri);
                        intent.addCategory(Intent.CATEGORY_BROWSABLE);a.startActivity(intent);
                    }catch(Exception ignored){Toast.makeText(a,"No browser available",Toast.LENGTH_SHORT).show();}
                    return true;
                }
                public void onPageStarted(android.webkit.WebView v,String url,android.graphics.Bitmap icon){
                    bar.setVisibility(View.VISIBLE);
                }
                public void onPageFinished(android.webkit.WebView v,String url){bar.setVisibility(View.GONE);}
                public void onReceivedError(android.webkit.WebView v,android.webkit.WebResourceRequest r,android.webkit.WebResourceError e){
                    if(r.isForMainFrame())failed();
                }
                public void onReceivedHttpError(android.webkit.WebView v,android.webkit.WebResourceRequest r,android.webkit.WebResourceResponse res){
                    if(r.isForMainFrame())failed();
                }
            });
            web.setDownloadListener(new android.webkit.DownloadListener(){public void onDownloadStart(String u,String ag,String cd,String m,long size){}});
            dialog.setContentView(screen);
            dialog.setOnDismissListener(new DialogInterface.OnDismissListener(){public void onDismiss(DialogInterface d){
                web.stopLoading();screen.removeView(web);web.destroy();
                if(guide==dialog)guide=null;
            }});
            if(guide!=null)guide.dismiss();
            guide=dialog;dialog.show();web.loadUrl(page);
        }
        Dialog guide;
        void showGuide(boolean saved){
            try{openGuide(saved);}catch(Exception ex){toast("Update Android System WebView to open the guide.");}
        }
