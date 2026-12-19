            a.getWindow().setStatusBarColor(ink);
            a.getWindow().setNavigationBarColor(ink);
            LinearLayout hero=new LinearLayout(a);
            hero.setOrientation(LinearLayout.VERTICAL);
            hero.setGravity(Gravity.CENTER_VERTICAL);
            hero.setMinimumHeight(dp(116));
            try(java.io.InputStream art=a.getAssets().open("raavan.png")){
                android.graphics.Bitmap emblem=android.graphics.BitmapFactory.decodeStream(art);
                hero.setBackground(new BitmapDrawable(a.getResources(),emblem));
            }catch(Exception ignored){}
            TextView badge=inside(hero,11,mint);
            badge.setTypeface(android.graphics.Typeface.MONOSPACE);badge.setLetterSpacing(.14f);badge.setText("FLOW / 09");
            TextView brand=inside(hero,32,white);
            brand.setTypeface(android.graphics.Typeface.create("sans-serif-black",android.graphics.Typeface.NORMAL));
            brand.setAutoSizeTextTypeUniformWithConfiguration(14,36,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            brand.setSingleLine(true);brand.setText("RAAVAN");
            brand.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(54)));
            hero.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
                public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){
                    if(r-l!=or-ol){v.setPadding(0,0,(r-l)*55/100,0);v.setMinimumHeight((r-l)*3/8);}
                }
            });
            TextView edition=inside(hero,11,0xffff634e);
            edition.setTypeface(android.graphics.Typeface.MONOSPACE);edition.setText("◆  BLACK EDITION");
            stack.addView(hero,-1,-2);
            TextView caption=label("01   /   MEDIA LINK",12,mint,18);
            caption.setTypeface(android.graphics.Typeface.MONOSPACE);
            caption.setLetterSpacing(.1f);
