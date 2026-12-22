    void remember(File f,Uri uri){
        try{synchronized(Transfer.class){
            SharedPreferences p=getSharedPreferences("save",0);
            org.json.JSONArray a=new org.json.JSONArray(p.getString("history","[]"));
            org.json.JSONArray next=new org.json.JSONArray();
            org.json.JSONObject item=new org.json.JSONObject();
            item.put("uri",uri.toString()).put("name",f.getName()).put("bytes",f.length()).put("time",System.currentTimeMillis());
            next.put(item);
            for(int i=0;i<a.length()&&next.length()<120;i++)next.put(a.get(i));
            p.edit().putString("history",next.toString()).apply();
        }}catch(Exception ignored){}
    }
