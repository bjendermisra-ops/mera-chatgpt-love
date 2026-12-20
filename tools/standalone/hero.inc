            a.getWindow().setStatusBarColor(ink);
            a.getWindow().setNavigationBarColor(ink);
            FrameLayout header=new FrameLayout(a);
            View mesh=new View(a){
                final android.graphics.Paint pen=new android.graphics.Paint(1);
                final float[] lines=new float[48*12*8];
                final float[] xy=new float[48*12*2];
                protected void onDraw(android.graphics.Canvas c){
                    float w=getWidth(),h=getHeight();
                    boolean moving=Transfer.busy&&android.animation.ValueAnimator.areAnimatorsEnabled();
                    double angle=moving?SystemClock.uptimeMillis()%12000*Math.PI/6000:0.2;
                    pen.setStrokeWidth(dp(1));pen.setColor(0xff15312b);
                    for(float x=w*.57f;x<w;x+=dp(12))
                        for(float y=dp(6);y<h;y+=dp(12))c.drawPoint(x,y,pen);
                    float cx=w*.79f,cy=h*.50f,r=Math.min(w*.152f,h*.41f);
                    for(int i=0;i<48;i++){
                        double u=i*Math.PI/24;
                        double co=Math.cos(u),si=Math.sin(u),twist=Math.sin(3*u+angle);
                        for(int j=0;j<12;j++){
                            double v=j*Math.PI/6+u+angle;
                            double rad=.76+.24*Math.cos(v)+.12*twist;
                            double y=si*rad,z=.24*Math.sin(v)+.30*Math.cos(3*u+angle);
                            int k=2*(i*12+j);
                            xy[k]=cx+r*(float)(.91*co*rad+.4*y);
                            xy[k+1]=cy+r*(float)(-.4*co*rad+.62*y+.68*z);
                        }
                    }
                    int p=0;
                    for(int i=0;i<48;i++)for(int j=0;j<12;j++){
                        int k=2*(i*12+j),l=2*((i+1)%48*12+j),m=2*(i*12+(j+1)%12);
                        lines[p++]=xy[k];lines[p++]=xy[k+1];lines[p++]=xy[l];lines[p++]=xy[l+1];
                        lines[p++]=xy[k];lines[p++]=xy[k+1];lines[p++]=xy[m];lines[p++]=xy[m+1];
                    }
                    pen.setStrokeWidth(r*.011f);pen.setColor(0xaa48ffac);c.drawLines(lines,pen);
                    pen.setColor(0xff88ffe9);pen.setStrokeWidth(dp(1));
                    for(int i=0;i<4;i++){
                        float x=cx+((i&1)==0?-1:1)*r*1.16f,y=cy+(i<2?-1:1)*r*1.1f;
                        c.drawLine(x,y,x+((i&1)==0?1:-1)*dp(6),y,pen);
                        c.drawLine(x,y,x,y+(i<2?1:-1)*dp(6),pen);
                    }
                    if(moving&&isShown()&&getWindowVisibility()==View.VISIBLE)postInvalidateDelayed(65);
                }
            };
            final View motion=mesh;
            header.addView(mesh,-1,-1);
            LinearLayout wordmark=new LinearLayout(a);
            wordmark.setOrientation(LinearLayout.VERTICAL);wordmark.setGravity(Gravity.CENTER_VERTICAL);
            TextView badge=inside(wordmark,11,mint);
            badge.setTypeface(android.graphics.Typeface.MONOSPACE);badge.setText(">_   FS  /  02.0");
            TextView brand=inside(wordmark,33,white);
            brand.setTypeface(android.graphics.Typeface.create("sans-serif-black",0));
            brand.setLetterSpacing(-.045f);brand.setText("FlowSave");
            brand.setMaxLines(1);
            brand.setAutoSizeTextTypeUniformWithConfiguration(12,36,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            brand.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(52)));
            final TextView state=inside(wordmark,11,0xff84dcff);
            state.setTypeface(android.graphics.Typeface.MONOSPACE);state.setText("●  STANDBY");
            header.addView(wordmark,-1,-2);
            header.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
                public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){
                    if(r-l!=or-ol)((FrameLayout)v).getChildAt(1).setPadding(0,0,(r-l)*44/100,0);
                }
            });
            stack.addView(header,-1,-2);
            TextView caption=label("//  MEDIA INPUT",12,mint,18);
            caption.setTypeface(android.graphics.Typeface.MONOSPACE);caption.setLetterSpacing(.12f);
