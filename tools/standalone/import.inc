    private String mediaKey="";
    private String importMedia(String src,File folder,String prefix)throws Exception{
        boolean local=src.startsWith("content://");
        source=prefix;firstTrack=processing=saving=0;
        stage(local?"Reading selected media":"Opening media",-1,"Checking file type");
        javax.net.ssl.HttpsURLConnection c=local?null:WebMedia.get(src);
        File tmp=new File(folder,"incoming.part");
        try{
            long length=local?-1:c.getContentLengthLong();
            long max=Math.min(512L*1024*1024,Math.max(0L,(folder.getUsableSpace()-16777216L)/2));
            if(length>max)throw new IOException("File exceeds import limit");
            java.security.MessageDigest hash=java.security.MessageDigest.getInstance("SHA-256");
            byte[] buf=new byte[65536];long written=0;String ext;
            try(InputStream raw=local?getContentResolver().openInputStream(Uri.parse(src)):c.getInputStream();
                DataInputStream in=new DataInputStream(new BufferedInputStream(raw));
                OutputStream out=new FileOutputStream(tmp)){
                in.readFully(buf,0,12);ext=WebMedia.kind(buf,12);
                if(ext.isEmpty())throw new IOException("Unsupported media type");
                boolean video=ext.equals("mp4");
                format=video?"MP4":"Image · "+ext.toUpperCase(Locale.ROOT);
                if(!video)max=Math.min(max,64L*1024*1024);
                int n=12,prev=-2;
                do{
                    if(cancelled)throw new InterruptedException();
                    written+=n;
                    if(written>max)throw new IOException("File exceeds import limit");
                    hash.update(buf,0,n);out.write(buf,0,n);
                    int pct=length>0?(int)Math.min(100,100*written/length):-1;
                    if(prev!=pct||SystemClock.elapsedRealtime()-last>1000){
                        stage(local?"Copying status":video?"Downloading video":"Downloading image",pct,android.text.format.Formatter.formatFileSize(this,written));
                        prev=pct;
                    }
                }while((n=in.read(buf))!=-1);
            }
            if(length>=0&&written!=length)throw new IOException("Incomplete file");
            if(!ext.equals("mp4")){
                android.graphics.BitmapFactory.Options o=new android.graphics.BitmapFactory.Options();
                o.inJustDecodeBounds=true;android.graphics.BitmapFactory.decodeFile(tmp.getPath(),o);
                if(o.outWidth<1||o.outHeight<1)throw new IOException("Unsupported media type");
            }else{
                android.media.MediaExtractor ex=new android.media.MediaExtractor();
                try{
                    ex.setDataSource(tmp.getPath());boolean ok=false;
                    for(int i=0;i<ex.getTrackCount();i++)if(ex.getTrackFormat(i).getString("mime").startsWith("video/"))ok=true;
                    if(!ok)throw new IOException("Unsupported media type");
                }finally{ex.release();}
            }
            mediaKey=android.util.Base64.encodeToString(hash.digest(),android.util.Base64.NO_WRAP);
            org.json.JSONArray items=new org.json.JSONArray(getSharedPreferences("save",0).getString("history","[]"));
            for(int i=0;i<items.length();i++){
                org.json.JSONObject item=items.optJSONObject(i);
                if(item!=null&&mediaKey.equals(item.optString("hash"))){
                    try(android.os.ParcelFileDescriptor fd=getContentResolver().openFileDescriptor(Uri.parse(item.getString("uri")),"r")){
                        if(fd!=null&&(fd.getStatSize()==written||fd.getStatSize()<0)){
                            savedName=item.getString("name");savedBytes=written;
                            return "Already saved · "+savedName;
                        }
                    }catch(Exception ignored){}
                }
            }
            if(cancelled)throw new InterruptedException();
            File target=new File(folder,(local?"Status_":ext.equals("mp4")?"Video_":"Image_")+System.currentTimeMillis()+"."+ext);
            if(!tmp.renameTo(target))throw new IOException();
            stage("Saving file",-1,"Adding to library");publish(target);return target.getName();
        }finally{if(c!=null)c.disconnect();mediaKey="";}
    }
