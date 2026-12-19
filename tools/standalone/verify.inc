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
                        if(exactHeight<=0||(track.containsKey("height")&&track.getInteger("height")==exactHeight))valid=true;
                    }
                }
            }finally{check.release();}
            if(!audio||((mode==4||mode==5)?video:!valid))throw new IOException("output mismatch");
        }
