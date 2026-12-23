        // Edit these defaults for every new installation. A local override takes precedence.
        String shortcutTitle(){
            return prefs.getString(hi?"shortcuts_hi":"shortcuts_en",tr("Shortcuts","शॉर्टकट"));
        }
        void setShortcutTitle(String value){
            String key=hi?"shortcuts_hi":"shortcuts_en";
            String clean=value.replaceAll("[\\p{Cntrl}\\p{Cf}]+"," ").trim();
            if(clean.isEmpty())prefs.edit().remove(key).apply();
            else prefs.edit().putString(key,clean.substring(0,clean.offsetByCodePoints(0,Math.min(32,clean.codePointCount(0,clean.length()))))).apply();
            page(2);
        }
        void editShortcutTitle(){
            final EditText field=new EditText(a);
            field.setSingleLine(true);field.setTextColor(white);field.setBackground(box(card,12));
            field.setPadding(dp(16),dp(14),dp(16),dp(14));
            field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
            field.setText(shortcutTitle());field.selectAll();
            LinearLayout wrap=col();wrap.setPadding(dp(20),dp(12),dp(20),0);add(wrap,field,0);
            label(wrap,tr("Only on this device, for English.","सिर्फ़ इस फ़ोन पर, हिन्दी के लिए।"),13,muted,10);
            alert().setTitle(tr("Shortcut heading","शॉर्टकट का नाम")).setView(wrap)
                .setPositiveButton(tr("Save","सेव करें"),new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){setShortcutTitle(field.getText().toString());}})
                .setNeutralButton(tr("Reset","रीसेट"),new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){setShortcutTitle("");}})
                .setNegativeButton(android.R.string.cancel,null).show();
        }
        void notice(LinearLayout p,String title,String detail){
            label(p,title,17,white,14);
            TextView t=label(p,detail,14,muted,5);t.setLineSpacing(dp(2),1);
        }
        void privacy(){
            TextView back=label(stack,tr("←  Settings","←  सेटिंग्स"),15,accent,2);back.setMinHeight(dp(46));back.setGravity(Gravity.CENTER_VERTICAL);
            tap(back,new Runnable(){public void run(){page(2);}});
            title(tr("Privacy & data","गोपनीयता और डेटा"));
            LinearLayout summary=col();summary.setPadding(dp(16),dp(4),dp(16),dp(18));summary.setBackground(box(card,20));add(stack,summary,16);
            notice(summary,tr("On this device","इस फ़ोन पर"),tr("No FlowSave account is needed. Conversion, previews and recent file history stay on your device. Your selected apps receive files you share.","खाता ज़रूरी नहीं है। फ़ाइल बदलने, प्रीव्यू और हिस्ट्री का काम इसी फ़ोन पर होता है। शेयर की गई फ़ाइल चुने हुए ऐप को मिलती है।"));
            notice(summary,tr("When you use a link","लिंक खोलने पर"),tr("Paste reads the clipboard. Checking or saving a link sends the URL and network information, including your IP address, to the source and its media hosts. Guides and the policy open on Vercel.","पेस्ट करने पर क्लिपबोर्ड पढ़ा जाता है। लिंक जाँचने या सेव करने पर स्रोत को लिंक और आपका IP पता मिलता है। गाइड और नीति Vercel पर खुलती हैं।"));
            notice(summary,tr("Folders & notifications","फ़ोल्डर और सूचनाएँ"),tr("Status checks which WhatsApp apps are installed and reads media you select. Selected folders can stay connected. Notifications may show file details on the lock screen.","स्टेटस के लिए इंस्टॉल किए गए WhatsApp ऐप देखे जाते हैं। चुने हुए फ़ोल्डर जुड़े रह सकते हैं। लॉक स्क्रीन पर फ़ाइल की जानकारी दिख सकती है।"));
            notice(summary,tr("Home ads","होम विज्ञापन"),tr("Unity test ads may use device and network information. Every third successful online batch can show an interstitial. Completing an optional reward pauses Home ads for 30 minutes. Monetag fallback may use cookies, IP address and device information. Turn Home ads off in Settings. Guide choices are separate.","Unity परीक्षण विज्ञापन डिवाइस और नेटवर्क की जानकारी इस्तेमाल कर सकते हैं। हर तीसरे सफल ऑनलाइन बैच पर विज्ञापन आ सकता है। पूरा रिवॉर्ड देखने पर 30 मिनट होम विज्ञापन रुकेंगे। Monetag कुकीज़ और IP इस्तेमाल कर सकता है। सेटिंग्स में होम विज्ञापन बंद कर सकते हैं।"));
            option(tr("Privacy policy","गोपनीयता नीति"),tr("Full policy and contact • opens in browser","पूरी नीति और संपर्क • ब्राउज़र में"),new Runnable(){public void run(){launch("https://flowsave-web-gilt.vercel.app/privacy.html");}});
            int count=0;try{count=new JSONArray(prefs.getString("history","[]")).length();}catch(Exception ignored){}
            label(stack,tr("YOUR CONTROLS","आपके विकल्प"),12,accent,20);
            option(tr("Clear recent history","हिस्ट्री हटाएँ"),count+tr(" entries • keeps downloaded files"," एंट्री • फ़ाइलें सुरक्षित रहेंगी"),new Runnable(){public void run(){
                confirmData(false);
            }});
            option(tr("Disconnect folders","फ़ोल्डर की अनुमति हटाएँ"),tr("Reset save location and Status access","सेव फ़ोल्डर और स्टेटस की अनुमति रीसेट करें"),new Runnable(){public void run(){confirmData(true);}});
            option(tr("Android app settings","Android ऐप सेटिंग्स"),tr("Permissions, storage and notifications","अनुमति, स्टोरेज और सूचनाएँ"),new Runnable(){public void run(){
                try{a.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.getPackageName())));}catch(Exception e){toast("Open Android settings");}
            }});
            label(stack,tr("History holds up to 120 entries. Clearing it also resets duplicate checks based on that history. Delete actual downloads separately in Files.","हिस्ट्री में 120 एंट्री तक रहती हैं। इसे हटाने पर पुराने डाउनलोड की पहचान भी रीसेट होगी। फ़ाइलें अलग से Files में हटाएँ।"),13,muted,16);
        }
        void confirmData(final boolean folders){
            alert().setTitle(folders?tr("Disconnect folders?","फ़ोल्डर हटाएँ?"):tr("Clear recent history?","हिस्ट्री हटाएँ?"))
            .setMessage(folders?tr("Future downloads will use Downloads / FlowSave. Choose Status folders again when needed. Existing files stay in place.","अगली फ़ाइलें Downloads / FlowSave में जाएँगी। स्टेटस फ़ोल्डर दोबारा चुनें। मौजूदा फ़ाइलें नहीं हटेंगी।"):tr("This removes the local history for all saved files. Files and your clipboard are unchanged.","सभी सेव फ़ाइलों की हिस्ट्री हटेगी। फ़ाइलें और क्लिपबोर्ड नहीं बदलेंगे।"))
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(folders?tr("Disconnect","हटाएँ"):tr("Clear","हटाएँ"),new DialogInterface.OnClickListener(){
                public void onClick(DialogInterface d,int n){resetLocal(folders);}
            }).show();
        }
        void resetLocal(boolean folders){
            if(Transfer.busy||pending>SystemClock.elapsedRealtime()){toast(tr("Wait for the download to finish","डाउनलोड पूरा होने दें"));return;}
            if(folders){
                boolean failed=false;
                try{
                    ContentResolver cr=a.getContentResolver();
                    for(UriPermission grant:cr.getPersistedUriPermissions()){
                        if(!android.provider.DocumentsContract.isTreeUri(grant.getUri()))continue;
                        int flags=(grant.isReadPermission()?1:0)|(grant.isWritePermission()?2:0);
                        try{cr.releasePersistableUriPermission(grant.getUri(),flags);}catch(Exception e){failed=true;}
                    }
                }catch(Exception e){failed=true;}
                prefs.edit().remove("tree").remove("statuses0").remove("statuses1").remove("activeStatus").apply();
                hub.refresh=true;hub.offset=0;
                if(failed)toast(tr("Folder reset. Check remaining access in Android settings.","फ़ोल्डर रीसेट हुआ। Android सेटिंग्स में अनुमति जाँचें।"));
                else toast(tr("Folders disconnected","फ़ोल्डर हटा दिए गए"));
            }else{
                synchronized(Transfer.class){prefs.edit().remove("history").remove(OFFER_COUNT).remove("sponsor_completed_v1").apply();}
                libraryQuery="";historyPage=0;filter=0;
                Transfer.message="Ready";Transfer.report="";Transfer.failureReason="";Transfer.failedSource=null;Transfer.hasSaved=false;
                toast(tr("History cleared. Files kept.","हिस्ट्री हट गई। फ़ाइलें सुरक्षित हैं।"));
            }
            Transfer.retry=null;Transfer.retryUntil=0;cache.evictAll();page(5);
        }
