"""Build a direct-download Sketchware backup from the supplied blank template."""
import re, sys, json, zipfile
from pathlib import Path
from Crypto.Cipher import AES
from Crypto.Util.Padding import pad, unpad
key=b'sketchwaresecure'
def crypt(data,decode=False):
    cipher=AES.new(key,AES.MODE_CBC,key)
    if decode:return unpad(cipher.decrypt(data),16).decode()
    return cipher.encrypt(pad(data.encode(),16))
with zipfile.ZipFile(sys.argv[1]) as z:
    files={name:z.read(name) for name in z.namelist()}
project=json.loads(crypt(files['project'],True))
assert project['my_sc_pkg_name']=='com.my.newproject59' and not crypt(files['data/logic'],True).strip()
project.update(my_app_name='FlowSave',my_ws_name='FlowSaveJava7',sc_ver_name='1.4',sc_ver_code='5')
files['project']=crypt(json.dumps(project))
source=Path('src/main/java/com/my/newproject59/MainActivity.java').read_text()
snippet=source[source.index('static class Home'):source.index('        void begin')].replace('static class Home','class Home')
for section in ('STATUS','FOLDER'):
    snippet=re.sub('// '+section+'.*?// END '+section,'',snippet,flags=re.S)
snippet=snippet.replace('Up to 10 links  ·  One format per batch','Up to 10 links  /  Direct or engine')
snippet=snippet.replace('TextView folder;', 'TextView folder; boolean viaEngine=false;')
snippet=snippet.replace('String uri=a.getSharedPreferences("save",0).getString("tree","");','if(viaEngine)return "Choose in FlowSave Engine"; String uri="";')
snippet=snippet.replace('// END FORMAT', """folder=action("Save to   /   "+location(),0xff23354b);
            folder.setOnClickListener(new android.view.View.OnClickListener(){
                public void onClick(android.view.View v){
                    new android.app.AlertDialog.Builder(a)
                        .setTitle("Choose download location")
                        .setMessage("Direct files can save to Downloads without extra permissions. To select a different folder, use Save to in FlowSave Engine 1.4 after sending your links.")
                        .setPositiveButton("Use Engine",new android.content.DialogInterface.OnClickListener(){
                            public void onClick(android.content.DialogInterface d,int n){
                                viaEngine=true;folder.setText("Save to   /   "+location());
                            }
                        })
                        .setNeutralButton("Downloads",new android.content.DialogInterface.OnClickListener(){
                            public void onClick(android.content.DialogInterface d,int n){
                                viaEngine=false;folder.setText("Save to   /   "+location());
                            }
                        })
                        .setNegativeButton("Cancel",null).show();
                }
            });""")
helper=Path('src/main/java/com/my/newproject59/Links.java').read_text()
helper=helper[helper.index('static final Pattern'):helper.index('static String failure')].replace('static ','')
for word,package in [('URI','java.net'),('Pattern','java.util.regex'),('Matcher','java.util.regex'),('ArrayList','java.util'),('LinkedHashSet','java.util')]:
    helper=re.sub(r'\b'+word+r'\b',package+'.'+word,helper)
snippet=snippet.replace('Links.parse','parse')
snippet+=helper+r'''
        String extension(String link){
            String path=android.net.Uri.parse(link).getPath();
            if(path==null)return "";
            int dot=path.lastIndexOf('.');
            if(dot<0)return "";
            String ext=path.substring(dot+1).toLowerCase(java.util.Locale.ROOT);
            return ext.matches("mp4|webm|mkv|m4a|mp3|wav|ogg|mov|flac|aac|ogv|opus|m4v|3gp")?ext:"";
        }
        long lastTap;
        void begin(String batch){
            if(android.os.Build.VERSION.SDK_INT<29){info.setText("Android 10+ required.");return;}
            long now=android.os.SystemClock.elapsedRealtime();
            if(lastTap!=0 && now-lastTap<1500)return;
            lastTap=now;
            java.util.ArrayList<String> links=parse(batch);
            boolean engine=mode!=0;
            if(mode==6){engine=false;for(String link:links)if(!extension(link).equals("mp4"))engine=true;}
            for(String link:links)if(extension(link).length()==0)engine=true;
            if(engine||viaEngine){
                android.content.Intent send=new android.content.Intent(android.content.Intent.ACTION_SEND);
                send.setClassName("com.my.newproject59.engine14","com.my.newproject59.MainActivity");
                send.setType("text/plain");
                send.putExtra(android.content.Intent.EXTRA_TEXT,batch);
                send.putExtra("flow_format",mode);
                try{
                    a.startActivity(send);
                    info.setText("Review and confirm in FlowSave Engine.");
                }catch(android.content.ActivityNotFoundException e){
                    info.setText("Install FlowSave Engine 1.4 for page links and conversion. Direct files work with Best available.");
                }
                return;
            }
            int queued=0;
            android.app.DownloadManager dm=(android.app.DownloadManager)a.getSystemService("download");
            for(String link:links){
                try{
                    android.app.DownloadManager.Request r=new android.app.DownloadManager.Request(android.net.Uri.parse(link));
                    String file="FlowSave-"+java.util.UUID.randomUUID()+"."+extension(link);
                    r.setTitle(file);
                    r.setNotificationVisibility(1);
                    r.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS,"FlowSave/"+file);
                    if(dm.enqueue(r)>0)queued++;
                }catch(RuntimeException ignored){}
            }
            info.setText("Queued "+queued+" of "+links.size()+" files. Check Downloads for progress.");
        }
    }
    new Home(MainActivity.this).show();
'''
snippet=re.sub(r'(?<![.\w])Activity\b','android.app.Activity',snippet)
snippet=re.sub(r'(?<![.\w])GradientDrawable\b','android.graphics.drawable.GradientDrawable',snippet)
# Keep source ASCII across Sketchware import and device-specific encodings.
snippet=snippet.encode('ascii','backslashreplace').decode('ascii').replace(r'\xb7',r'\u00b7')
assert '->' not in snippet and '::' not in snippet and snippet.isascii()
block=dict(color=-11371042,id='10',nextBlock=-1,opCode='addSourceDirectly',parameters=[snippet],spec='add source directly %s',subStack1=-1,subStack2=-1,type=' ',typeName='')
files['data/logic']=crypt('@MainActivity.java_onCreate_initializeLogic\n'+json.dumps(block)+'\n\n')
view=crypt(files['data/view'],True)
web=json.loads(view.splitlines()[1])
web.update(id='webview1',type=7,parent='root',parentType=0,index=0)
web['layout'].update(width=1,height=1,gravity=0,layoutGravity=0)
files['data/view']=crypt('@main.xml\n'+json.dumps(web)+'\n\n'+view)
with zipfile.ZipFile('FlowSave-Java7-1.4.swb','w',zipfile.ZIP_DEFLATED) as z:
    for k,v in files.items():z.writestr(k,v)
with zipfile.ZipFile('FlowSave-Java7-1.4.swb') as z:
    assert json.loads(crypt(z.read('data/logic'),True).splitlines()[1])['parameters']==[snippet]
    assert z.testzip() is None
