"""Build from the original Sketchware backup, project sources and pinned Android AARs."""
import json,sys,zipfile,hashlib,stat,io,urllib.request,re
from pathlib import Path
from Crypto.Cipher import AES
from Crypto.Util.Padding import pad,unpad
abi=sys.argv[3] if len(sys.argv)>3 else 'arm64-v8a'
assert abi in ('arm64-v8a','armeabi-v7a','x86','x86_64')
suffix='' if abi=='arm64-v8a' else '-'+abi
root=Path(__file__).resolve().parents[2]
src=root/'src/main/java/com/my/newproject59'
assets='data/files/assets/'
key=b'sketchwaresecure'
def crypt(x):return AES.new(key,AES.MODE_CBC,key).encrypt(pad(x.encode(),16))
def read(x):return unpad(AES.new(key,AES.MODE_CBC,key).decrypt(x),16).decode()
with zipfile.ZipFile(sys.argv[1]) as z: files={n:z.read(n) for n in z.namelist()}
project=json.loads(read(files['project']))
assert project['my_sc_pkg_name']=='com.my.newproject59' and not read(files['data/logic']).strip()
package=sys.argv[4] if len(sys.argv)>4 else 'com.devsantosh.flowsave'
assert package in ('com.devsantosh.flowsave','com.allinone.pdf.image.tools.calculator')
if package=='com.allinone.pdf.image.tools.calculator':
    print("Existing SpendGrid package. Isolated testing only. Do not update SpendGrid.")
    suffix='-RequestedID'+suffix
project.update(my_sc_pkg_name=package,my_app_name='FlowSave',my_ws_name='FlowSave55',sc_ver_name='5.5',sc_ver_code='31')
files['project']=crypt(json.dumps(project))
launch='startActivity(new android.content.Intent(MainActivity.this, com.my.newproject59.FlowActivity.class));\nfinish();'
block=dict(color=-11371042,id='10',nextBlock=-1,opCode='addSourceDirectly',parameters=[launch],spec='add source directly %s',subStack1=-1,subStack2=-1,type=' ',typeName='')
block['parameters']=[launch.replace('com.my.newproject59',package)]
files['data/logic']=crypt('@MainActivity.java_onCreate_initializeLogic\n'+json.dumps(block)+'\n\n')
manifest='data/Injection/androidmanifest/'
attrs=[dict(name='_application_permissions',value='android:name="android.permission.'+n+'"') for n in ['INTERNET','ACCESS_NETWORK_STATE','POST_NOTIFICATIONS','FOREGROUND_SERVICE','FOREGROUND_SERVICE_DATA_SYNC']]
attrs.append(dict(name='_application_attrs',value='android:extractNativeLibs="true"'))
# Sketchware writes raw permission attributes. Emit a sibling queries element between two permissions.
attrs[0]['value']+=' /><queries><package android:name="com.whatsapp"/><package android:name="com.whatsapp.w4b"/></queries><uses-permission '+attrs.pop(1)['value']
files[manifest+'attributes.json']=json.dumps(attrs).encode()
files[manifest+'app_components.txt']=b'''<activity android:name="com.my.newproject59.FlowActivity" android:theme="@android:style/Theme.Material.NoActionBar" android:windowSoftInputMode="adjustResize" android:exported="true">
<intent-filter><action android:name="android.intent.action.SEND"/><category android:name="android.intent.category.DEFAULT"/><data android:mimeType="text/plain"/></intent-filter></activity>
<service android:name="com.my.newproject59.Transfer" android:exported="false" android:foregroundServiceType="dataSync"/>'''
files[manifest+'app_components.txt']=files[manifest+'app_components.txt'].replace(b'com.my.newproject59',package.encode())
def add(name,s):
    assert '->' not in s and 'com.my.newproject59.engine' not in s
    s=s.replace('com.my.newproject59',package)
    files['data/files/java/'+name+'.java']=''.join(c if ord(c)<128 else '\\u%04x'%ord(c) for c in s).encode('ascii')
add('YouTubeFormats',Path(__file__).with_name('YouTubeFormats.java').read_text())
add('MediaRuntime',Path(__file__).with_name('MediaRuntime.java').read_text())
add('Links',(src/'Links.java').read_text().replace('if(s.contains("403"))','if(s.contains("folder unavailable")||e instanceof SecurityException)return "Choose a writable folder in Settings";if(s.contains("import limit"))return "File too large or insufficient space";if(s.contains("unsupported media"))return "Unsupported or damaged media";if(s.contains("403"))').replace('if(s.contains("403"))','if(s.contains("output mismatch"))return "Requested tracks or resolution missing. Try another format.";\n        if(s.contains("403"))').replace('String s=String.valueOf','if("Missing native runtime".equals(e.getMessage()))return "Native libraries unavailable. Check device and native packaging.";\n        String s=String.valueOf'))
from dashboard import service
s=Path(__file__).with_name('FlowActivity.java').read_text()
s=s.replace('        // GUIDE',Path(__file__).with_name('hybrid.inc').read_text())
s=s.replace('        // PRIVACY_CONTROLS',Path(__file__).with_name('privacy.inc').read_text())
s=s.replace('        // SPONSORED_OFFER',Path(__file__).with_name('offers.inc').read_text())
add('FlowActivity',s)
s=(src/'Transfer.java').read_text().replace('MainActivity','FlowActivity')
s=re.sub('import com.yausername.*?;','',s)
s=s[:s.index('    static volatile String active')]+'''    static void cancel(){
        cancelled=true;
        MediaRuntime.cancel();
    }
    '''+s[s.index('@Override public void onTimeout'):]
s=s.replace('@Override public void onTimeout','public void onTimeout').replace('onStartCommand(Intent intent','onStartCommand(final Intent intent')
s=s.replace('manager=getSystemService(NotificationManager.class);','manager=(NotificationManager)getSystemService("notification");')
s=s.replace('new Thread(()->{','new Thread(new Runnable(){public void run(){').replace('},"media-worker").start();','}},"media-worker").start();')
s=s.replace('post(()->{','post(new Runnable(){public void run(){').replace('stopSelf();\n            });','stopSelf();\n            }});')
s=s[:s.index('                YoutubeDL dl=')]+'''                MediaRuntime dl=new MediaRuntime(Transfer.this);
'''+s[s.index('                for(int i=0;'):]
s=s.replace('active=java.util.UUID.randomUUID().toString();','').replace('active=null;','').replace('link,prefix,active','link,prefix')
s=s.replace('YoutubeDL dl,File folder,int mode,String link,String prefix,String id','MediaRuntime dl,File folder,int mode,String link,final String prefix').replace('YoutubeDLRequest','MediaRuntime.Request')
s=s.replace('dl.execute(req,id,false,(progress,eta,line)->{','dl.run(req,new MediaRuntime.Listener(){public void update(float progress){').replace('return kotlin.Unit.INSTANCE;','}')
s=s.replace('folder.listFiles(f->f.isFile()', 'folder.listFiles(new FileFilter(){public boolean accept(File f){return f.isFile()').replace('3gp|ogv)"));','3gp|ogv)");}});')
s=s.replace('new MediaRuntime(Transfer.this)','MediaRuntime.open(Transfer.this)')
s=s.replace('    private String tree=', '    private int exactHeight;\n    private String tree=')
s=s.replace('        tree=intent.getStringExtra', '        exactHeight=intent.getIntExtra("exactHeight",0);\n        tree=intent.getStringExtra')
s=s.replace('        if(mode==6) req', '        if(mode==7||mode==5||YouTubeFormats.matches(link))YouTubeFormats.apply(req,mode,exactHeight);\n        else if(mode==6) req')
s=s.replace('        message="Saving file',Path(__file__).with_name('verify.inc').read_text()+'        message="Saving file')
s=s.replace('if(!tree.isEmpty())return;','if(!tree.isEmpty()){remember(f,uri);return;}')
s=s.replace('if(cr.update(uri,values,null,null)!=1)throw new IOException();','if(cr.update(uri,values,null,null)!=1)throw new IOException();remember(f,uri);')
s=s.replace('    void publish(File f)',Path(__file__).with_name('history.inc').read_text()+'    void publish(File f)')

s=service(s).replace("firstTrack=processing=0","firstTrack=processing=saving=0")
s=s.replace('final String status=summary+"   ·   "+((SystemClock.elapsedRealtime()-started)/1000)+"s";','long seconds=(SystemClock.elapsedRealtime()-started)/1000;final String status=summary+"   ·   "+(seconds>=60?seconds/60+"m ":"")+seconds%60+"s";')
s=s[:s.index('    Notification note(')]+Path(__file__).with_name('notification.inc').read_text()+s[s.index('    public int onStartCommand'):]
s=s.replace('        if(busy)return START_NOT_STICKY;',"""        if(intent==null||"stop".equals(intent.getAction())){
            if(!busy)stopSelf();
            else if(intent!=null&&intent.getLongExtra("job",-1)==started)cancel();
            return START_NOT_STICKY;
        }
        if(busy)return START_NOT_STICKY;
        int selection=intent.getIntExtra("mode",0);
        format=selection==7?"MP3 · 160 kbps":selection==4?"MP3 · HQ":selection==5?"M4A":selection==6?"MP4":"Media";
        count=total=0;""")
s=s.replace('int mode=intent','total=urls.size();int mode=intent').replace('saved++;','saved++;count=saved;')
s=s.replace('void remember(File f,Uri uri){','void remember(File f,Uri uri){savedName=f.getName();savedBytes=f.length();')

s=s.replace('if(YouTubeFormats.matches(link)){','if(mode==7)mode=4;\n        if(YouTubeFormats.matches(link)){')
s=s.replace('byte[] block=new byte[65536];int n;', 'long copied=0;int prev=-1;byte[] block=new byte[262144];int n;')
s=s.replace('out.write(block,0,n);','out.write(block,0,n);copied+=n;int pct=(int)(100L*copied/f.length());if(prev!=pct){prev=pct;stage("Saving file",pct,android.text.format.Formatter.formatFileSize(this,copied)+" of "+android.text.format.Formatter.formatFileSize(this,f.length()));}')
s=s.replace('    private String format,',Path(__file__).with_name('import.inc').read_text()+'    private String format,')
s=s.replace('java.util.ArrayList<String> urls=Links.parse(intent.getStringExtra("url"));',"""java.util.ArrayList<String> urls=intent.getStringArrayListExtra("media");
                boolean importing=urls!=null;
                if(!importing)urls=Links.parse(intent.getStringExtra("url"));
                if(urls.isEmpty()||urls.size()>WebMedia.LIMIT)throw new IOException();""")
s=s.replace("MediaRuntime dl=MediaRuntime.open(Transfer.this);","MediaRuntime dl=null;")
s=s.replace('String name=download(dl,folder,mode,link,prefix);',"""boolean direct=importing||WebMedia.image(link);
                        if(!direct&&dl==null)dl=MediaRuntime.open(Transfer.this);
                        String name=direct?importMedia(link,folder,prefix):download(dl,folder,mode,WebMedia.resolveReddit(link),prefix);""")
s=s.replace('java.net.URI.create(link).getHost()', '(link.startsWith("content://")?"Local media":Uri.parse(link).getHost())')
s=s.replace('item.put("uri",uri.toString())','item.put("hash",mediaKey).put("uri",uri.toString())')
s=s.replace('format=selection==7?', 'format=selection==8?"Media":selection==7?')

for cls in ['StatusSource','InstagramPost','SocialPost']:add(cls,Path(__file__).with_name(cls+'.java').read_text())
add('WebMedia',Path(__file__).with_name('WebMedia.java').read_text())
add('MediaHub',Path(__file__).with_name('MediaHub.java').read_text())
s=s.replace('    private String mediaKey=', Path(__file__).with_name('recovery.inc').read_text()+'    private String mediaKey=')
s=s.replace('count=total=0;', 'count=total=0;retry=null;')
s=s.replace('startForeground(12,note(message,true));','try{startForeground(12,note(message,true));}catch(RuntimeException e){message="Open FlowSave and try again";report=message;busy=false;stopSelf();return START_NOT_STICKY;}')
s=s.replace('manager.notify(13,note(status,false));','notifySafe(13,status,false);')
s=s.replace('MediaRuntime dl=null;','MediaRuntime dl=null;java.util.ArrayList<String> failed=new java.util.ArrayList<String>();')
s=s.replace('direct?importMedia(link,folder,prefix)','direct?fetch(link,folder,prefix)')
s=s.replace('report+=prefix+"  ·', 'failed.add(link);report+=prefix+"  ·')
s=s.replace('summary=(cancelled?', 'failedItems(intent,importing,failed);summary=(cancelled?')
s=s.replace('if(cr.update(uri,values,null,null)!=1)', 'if(cancelled)throw new IOException();if(cr.update(uri,values,null,null)!=1)')
s=s.replace('if(!tree.isEmpty()){remember','if(cancelled)throw new IOException();if(!tree.isEmpty()){remember')
s=s.replace('long copied=0;', 'if(cancelled)throw new IOException();long copied=0;')
s=s.replace('if(uri==null)throw new IOException();','if(uri==null)throw new IOException("Folder unavailable");')

s=s.replace('count=total=0;retry=null;', 'count=total=0;retry=null;hasSaved=false;failedSource=null;failureReason="";')
s=s.replace('failed.add(link);report+=prefix', """String reason=Links.failure(e);
                        if(!cancelled){
                            if(failureReason.isEmpty())failureReason=reason;
                            if(!importing&&failedSource==null&&link.startsWith("https://"))failedSource=link;
                            if(Links.retryable(reason))failed.add(link);
                        }
                        report+=prefix""")
s=s.replace('saved++;count=saved;', 'saved++;count=saved;hasSaved=true;')
s=s.replace('summary=(cancelled?', 'summary=saved==0?(cancelled?"Download stopped":"Download failed"):(cancelled?')
s=s.replace('summary="Cannot start · "+Links.failure(e);','failureReason=Links.failure(e);report=failureReason;summary="Cannot start";')
assert 'int saved=0;' in s and 'saved++;count=saved;' in s
s=s.replace('int saved=0;', 'int saved=0;boolean fresh=false;').replace('saved++;count=saved;', 'if(link.startsWith("https://")&&!name.startsWith("Already saved "))fresh=true;saved++;count=saved;')
hook='failedItems(intent,importing,failed);'
assert s.count(hook)==1
s=s.replace(hook, hook+"""
                FlowActivity.Home.recordBatch(getSharedPreferences("save",0),saved,urls.size(),cancelled,fresh);
                """)
add('Transfer',s.replace('extends Service {','extends android.app.Service {'))
files['data/local_library']=b'[{"pgRulesPath": "/storage/emulated/0/.sketchware/libs/local_libs/unity-ads-v4.22.0/proguard.txt", "assetsPath": "/storage/emulated/0/.sketchware/libs/local_libs/unity-ads-v4.22.0/assets", "dependency": "com.unity3d.ads:unity-ads", "dexPath": "/storage/emulated/0/.sketchware/libs/local_libs/unity-ads-v4.22.0/classes.dex", "jarPath": "/storage/emulated/0/.sketchware/libs/local_libs/unity-ads-v4.22.0/classes.jar", "name": "unity-ads-v4.22.0", "manifestPath": "/storage/emulated/0/.sketchware/libs/local_libs/unity-ads-v4.22.0/AndroidManifest.xml", "packageName": "com.unity3d.ads"}]'
files['data/build_config']=b'{"dexer":"D8","classpath":"","enable_logcat":"false","no_http_legacy":"true","compile_sdk":"37","android_jar":"","no_warn":"false","java_ver":"1.8"}'
# SketchwareX stores its Unity settings in @admob and its exported SDK under local_libs.
import os
with zipfile.ZipFile(os.environ["UNITY_TEMPLATE_SWB"]) as template:
    prefix="local_libs/unity-ads-v4.22.0/"
    for path in template.namelist():
        if path.startswith(prefix) and '..' not in path:
            files[path]=template.read(path)
    for part in ('classes.jar','classes.dex','AndroidManifest.xml','assets/ad-viewer/omsdk-v1.js'):
        assert files[prefix+part]
    cfg=json.loads(read(template.read('data/library')).split('@admob')[1].split('@')[0].strip())
    assert cfg["configurations"]["unity_game_id"]=="6088062"
    cfg["configurations"]["unity_test_mode"]=True
    cfg["configurations"]["admob_enabled"]=False
    cfg["configurations"]["unity_enabled"]=True
    cfg["useYn"]="Y"
    library=read(files["data/library"]).splitlines()
    library[library.index("@admob")+1]=json.dumps(cfg)
    files["data/library"]=crypt(chr(10).join(library)+chr(10))
    config=json.loads(template.read("data/project_config"))
    config.pop("app_class",None)
    config['min_sdk']='26'
    files['data/project_config']=json.dumps(config).encode()
    files['data/excluded_library']=template.read("data/excluded_library")
    files['data/permission']=json.dumps(["com.google.android.gms.permission.AD_ID"]).encode()
# SketchwareX generates RequestNetworkController even without a network block.
import subprocess,tempfile
gson=Path(os.environ["GSON_JAR"])
assert hashlib.sha256(gson.read_bytes()).hexdigest()=="dd0ce1b55a3ed2080cb70f9c655850cda86c206862310009dcb5e5c95265a5e0"
name="gson-v2.13.2"
base="local_libs/"+name+"/"
files[base+"classes.jar"]=gson.read_bytes()
with tempfile.TemporaryDirectory() as tmp:
    subprocess.run(["java","-cp",os.environ["R8_JAR"],"com.android.tools.r8.D8","--lib",os.environ["ANDROID_JAR"],"--min-api","26","--output",tmp,str(gson)],check=True)
    files[base+"classes.dex"]=(Path(tmp)/"classes.dex").read_bytes()
files[base+"AndroidManifest.xml"]=b'<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.google.gson"><application /></manifest>'
files[base+"config"]=b"com.google.gson"
files[base+"dependency"]=b"com.google.code.gson:gson:2.13.2"
files[base+"R.txt"]=b""
with zipfile.ZipFile(gson) as gz:files[base+"proguard.txt"]=gz.read("META-INF/proguard/gson.pro")
libs=json.loads(files["data/local_library"])
path="/storage/emulated/0/.sketchware/libs/local_libs/"+name+"/"
libs.append(dict(name=name,dependency="com.google.code.gson:gson",packageName="com.google.gson",jarPath=path+"classes.jar",dexPath=path+"classes.dex",manifestPath=path+"AndroidManifest.xml",pgRulesPath=path+"proguard.txt"))
files["data/local_library"]=json.dumps(libs).encode()
def write_backup(name, entries):
    # Emit explicit parents before children for sequential Android extractors.
    # Stored entries avoid an inflater and data descriptors during restore.
    seen=set()
    with zipfile.ZipFile(name,'w',allowZip64=False) as out:
        def emit(path, data):
            if path in seen:
                if path.endswith('/'): return
                raise ValueError(path)
            info=zipfile.ZipInfo(path)
            info.create_system=0
            info.external_attr=0x10 if path.endswith('/') else 0x20
            info.compress_type=zipfile.ZIP_STORED
            out.writestr(info,data)
            seen.add(path)
        for path,data in entries.items():
            parts=path.rstrip('/').split('/')
            if any(part in ('','.','..') for part in parts) or chr(92) in path or chr(0) in path:
                raise ValueError(path)
            for i in range(1,len(parts)):
                emit('/'.join(parts[:i])+'/',b'')
            emit(path,data)
    with zipfile.ZipFile(name) as result:
        if result.testzip() is not None: raise IOError("SWB CRC check failed")

import base64
files[assets+'brands.png']=base64.b64decode(Path(__file__).with_name('brands.b64').read_text())
files[assets+'media.pyz']=(root/'src/main/res/raw/ytdlp').read_bytes()
pins={'library':'579b5fb480892b1abc2b218c2089699d52759cc8d7ba256bf876453f0365faef','ffmpeg':'0a87ffa6cf912b0fe76c1a99b9107f543ee2f247935fae2c71f0822eb7bc5f49'}
for name,pin in pins.items():
    data=(Path(sys.argv[2])/(name+'.aar')).read_bytes() if len(sys.argv)>2 else urllib.request.urlopen(f'https://repo.maven.apache.org/maven2/io/github/junkfood02/youtubedl-android/{name}/0.18.1/{name}-0.18.1.aar').read()
    if hashlib.sha256(data).hexdigest()!=pin:raise ValueError('Dependency digest mismatch')
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        for n in z.namelist():
            if not n.startswith('jni/'+abi+'/') or not n.endswith('.so'):continue
            if n.endswith('.zip.so'):
                keyname='python' if name=='library' else 'ffmpeg'
                blob=z.read(n)
                files[assets+keyname+'.zip']=blob
                with zipfile.ZipFile(io.BytesIO(blob)) as lib:
                    files[assets+keyname+'.links']='\n'.join(i.filename for i in lib.infolist() if stat.S_ISLNK(i.external_attr>>16)).encode()
            else:files['data/files/native_libs/'+n[4:]]=z.read(n)
write_backup('FlowSave-Studio-5.5'+suffix+'.swb',files)
