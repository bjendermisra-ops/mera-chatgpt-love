            final TextView quick=action("↓   DOWNLOAD NOW",mint);
            final Runnable refresh=new Runnable(){public void run(){
                quick.setText(input.length()==0?"↓   PASTE & DOWNLOAD":"↓   DOWNLOAD NOW");
            }};
            input.addTextChangedListener(new android.text.TextWatcher(){
                public void beforeTextChanged(CharSequence s,int st,int n,int after){}
                public void onTextChanged(CharSequence s,int st,int before,int n){refresh.run();}
                public void afterTextChanged(android.text.Editable e){}
            });
            refresh.run();
            quick.setOnClickListener(new View.OnClickListener(){
                public void onClick(View v){
                    if(Transfer.busy||pending>SystemClock.elapsedRealtime())return;
                    try{
                        if(input.length()==0)paste.performClick();
                        if(input.getText().toString().trim().length()==0){info.setText("Copy a public media link or paste it here.");return;}
                        String batch=android.text.TextUtils.join("\n",Links.parse(input.getText().toString()));
                        exactHeight=0;
                        begin(batch);
                    }catch(IllegalArgumentException e){info.setText(e.getMessage());}
                    catch(Exception e){info.setText("Could not start. Check storage and try again.");}
                }
            });
