        if(YouTubeFormats.matches(link)){
            String suffix=mode==4?".mp3":mode==5?".m4a":".mp4";
            if(!files[0].getName().toLowerCase(Locale.ROOT).endsWith(suffix))throw new IOException("output mismatch");
            android.media.MediaExtractor check=new android.media.MediaExtractor();
            boolean video=false,audio=false,valid=false;
            try{
                check.setDataSource(files[0].getAbsolutePath());
                for(int n=0;n<check.getTrackCount();n++){
                    android.media.MediaFormat track=check.getTrackFormat(n);
                    String mime=track.getString("mime");
                    if(mime==null)continue;
                    if(mime.startsWith("audio/")&&(mode!=4||mime.equals("audio/mpeg")))audio=true;
                    if(mime.startsWith("video/")){
                        video=true;
                        int limit=YouTubeFormats.cap(mode);
                        if(track.containsKey("height")&&track.containsKey("width")){
                            int h=track.getInteger("height"),w=track.getInteger("width");
                            valid=h>0&&w>0&&(exactHeight<=0||h==exactHeight)&&(limit==0||Math.min(h,w)<=limit);
                        }
                    }
                }
            }finally{check.release();}
            if(!audio||((mode==4||mode==5)?video:!valid))throw new IOException("output mismatch");
        }
