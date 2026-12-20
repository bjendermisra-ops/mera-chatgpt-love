"""Build from the original Sketchware backup, project sources and pinned Android AARs."""
import json,sys,zipfile,hashlib,stat,io,urllib.request,re
from pathlib import Path
from Crypto.Cipher import AES
from Crypto.Util.Padding import pad,unpad
root=Path(__file__).resolve().parents[2]
src=root/'src/main/java/com/my/newproject59'
assets='data/files/assets/'
key=b'sketchwaresecure'
def crypt(x):return AES.new(key,AES.MODE_CBC,key).encrypt(pad(x.encode(),16))
def read(x):return unpad(AES.new(key,AES.MODE_CBC,key).decrypt(x),16).decode()
with zipfile.ZipFile(sys.argv[1]) as z: files={n:z.read(n) for n in z.namelist()}
project=json.loads(read(files['project']))
assert project['my_sc_pkg_name']=='com.my.newproject59' and not read(files['data/logic']).strip()
project.update(my_app_name='FlowSave',my_ws_name='FlowSaveOne',sc_ver_name='2.2',sc_ver_code='13')
files['project']=crypt(json.dumps(project))
launch='startActivity(new android.content.Intent(MainActivity.this, com.my.newproject59.FlowActivity.class));\nfinish();'
block=dict(color=-11371042,id='10',nextBlock=-1,opCode='addSourceDirectly',parameters=[launch],spec='add source directly %s',subStack1=-1,subStack2=-1,type=' ',typeName='')
files['data/logic']=crypt('@MainActivity.java_onCreate_initializeLogic\n'+json.dumps(block)+'\n\n')
manifest='data/Injection/androidmanifest/'
attrs=[dict(name='_application_permissions',value='android:name="android.permission.'+n+'"') for n in ['INTERNET','POST_NOTIFICATIONS','FOREGROUND_SERVICE','FOREGROUND_SERVICE_DATA_SYNC']]
attrs.append(dict(name='_application_attrs',value='android:extractNativeLibs="true"'))
files[manifest+'attributes.json']=json.dumps(attrs).encode()
files[manifest+'app_components.txt']=b'''<activity android:name="com.my.newproject59.FlowActivity" android:theme="@android:style/Theme.Material.NoActionBar" android:windowSoftInputMode="adjustResize" android:exported="true">
<intent-filter><action android:name="android.intent.action.SEND"/><category android:name="android.intent.category.DEFAULT"/><data android:mimeType="text/plain"/></intent-filter></activity>
<service android:name="com.my.newproject59.Transfer" android:exported="false" android:foregroundServiceType="dataSync"/>'''
def add(name,s):
    assert '->' not in s and 'com.my.newproject59.engine' not in s
    files['data/files/java/'+name+'.java']=''.join(c if ord(c)<128 else '\\u%04x'%ord(c) for c in s).encode('ascii')
add('YouTubeFormats',Path(__file__).with_name('YouTubeFormats.java').read_text())
add('MediaRuntime',Path(__file__).with_name('MediaRuntime.java').read_text())
add('Links',(src/'Links.java').read_text().replace('if(s.contains("403"))','if(s.contains("output mismatch"))return "Requested tracks or resolution missing. Try another format.";\n        if(s.contains("403"))').replace('String s=String.valueOf','if("Missing ARM64 runtime".equals(e.getMessage()))return "ARM64 libraries unavailable. Check device and native packaging.";\n        String s=String.valueOf'))
s=(src/'MainActivity.java').read_text().replace('MainActivity','FlowActivity')
s=s.replace('(dialog,which)->((FlowActivity)a).selectTree()', 'new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){((FlowActivity)a).selectTree();}}')
s=s.replace('(dialog,which)->destination("")','new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){destination("");}}')
s=s.replace('v->pick()', 'new View.OnClickListener(){public void onClick(View v){pick();}}')
s=s.replace('if(Transfer.busy){info.setText("Wait for the current download.");return;}', '''if(android.os.Build.VERSION.SDK_INT<29){info.setText("Android 10 or newer required.");return;}
            if(Transfer.busy){info.setText("Wait for the current download.");return;}''')
s=s.replace('        void review(final String batch', '        int exactHeight;\n        void review(final String batch')
s=s.replace('            final android.app.Dialog sheet=', '            exactHeight=0;\n            final android.app.Dialog sheet=')
s=s.replace('                    mode=group.getCheckedRadioButtonId()-100;', """                    int selected=group.getCheckedRadioButtonId();
                    exactHeight=selected>=10000?selected-10000:0;
                    mode=exactHeight>0?6:selected-100;""")
s=s.replace('            final String path=android.net.Uri.parse(link).getPath();', Path(__file__).with_name('quality.inc').read_text()+'            final String path=android.net.Uri.parse(link).getPath();')
s=s.replace('.putExtra("mode",mode)', '.putExtra("mode",mode).putExtra("exactHeight",exactHeight)')
from dashboard import home, service
from dashboard import theme
s=theme(home(s))
s=s.replace('        void show(){',Path(__file__).with_name('hybrid.inc').read_text()+'        void show(){')
s=s[:s.index('            TextView samples=action')]+'''            action("Formats & media guide",0xff0d2021).setOnClickListener(new View.OnClickListener(){public void onClick(View v){showGuide(false);}});
'''+s[s.index('            label("Use only media'):]
s=s.replace('    static class Home {','    protected void onDestroy(){if(home!=null&&home.guide!=null)home.guide.dismiss();super.onDestroy();}\n    static class Home {')
assert 'showGuide(false)' in s and 'void openGuide(' in s and 'onDestroy()' in s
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
s=s.replace('        if(mode==6) req', '        if(YouTubeFormats.matches(link))YouTubeFormats.apply(req,mode,exactHeight);\n        else if(mode==6) req')
s=s.replace('        message="Saving file',Path(__file__).with_name('verify.inc').read_text()+'        message="Saving file')
add('Transfer',service(s))
files[assets+'media.pyz']=(root/'src/main/res/raw/ytdlp').read_bytes()
pins={'library':'579b5fb480892b1abc2b218c2089699d52759cc8d7ba256bf876453f0365faef','ffmpeg':'0a87ffa6cf912b0fe76c1a99b9107f543ee2f247935fae2c71f0822eb7bc5f49'}
for name,pin in pins.items():
    data=(Path(sys.argv[2])/(name+'.aar')).read_bytes() if len(sys.argv)>2 else urllib.request.urlopen(f'https://repo.maven.apache.org/maven2/io/github/junkfood02/youtubedl-android/{name}/0.18.1/{name}-0.18.1.aar').read()
    if hashlib.sha256(data).hexdigest()!=pin:raise ValueError('Dependency digest mismatch')
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        for n in z.namelist():
            if not n.startswith('jni/arm64-v8a/') or not n.endswith('.so'):continue
            if n.endswith('.zip.so'):
                keyname='python' if name=='library' else 'ffmpeg'
                blob=z.read(n)
                files[assets+keyname+'.zip']=blob
                with zipfile.ZipFile(io.BytesIO(blob)) as lib:
                    files[assets+keyname+'.links']='\n'.join(i.filename for i in lib.infolist() if stat.S_ISLNK(i.external_attr>>16)).encode()
            else:files['data/files/native_libs/'+n[4:]]=z.read(n)
with zipfile.ZipFile('FlowSave-Hybrid-2.2.swb','w',zipfile.ZIP_DEFLATED) as z:
    for n,v in files.items():z.writestr(n,v)
