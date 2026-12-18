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
project.update(my_app_name='FlowSave Lite',my_ws_name='FlowSaveLite',sc_ver_name='1.1',sc_ver_code='2')
files['project']=crypt(json.dumps(project))
source=Path('src/main/java/com/my/newproject59/MainActivity.java').read_text()
snippet=source[source.index('static class Home'):source.index('        void begin')].replace('static class Home','class Home')
for section in ('FORMAT','STATUS'):
    snippet=re.sub('// '+section+'.*?// END '+section,'',snippet,flags=re.S)
snippet=snippet.replace('Video & audio  /  On this device','Lite  /  Direct media links only')
snippet+=r'''
        void begin(String link){
            String ext=android.webkit.MimeTypeMap.getFileExtensionFromUrl(link).toLowerCase(java.util.Locale.ROOT);
            if(!ext.matches("mp4|webm|mkv|m4a|mp3|wav|ogg|mov|flac|aac")){
                info.setText("Use a direct media URL, or use the full APK for page links.");return;
            }
            if(android.os.Build.VERSION.SDK_INT<29){info.setText("Android 10+ required.");return;}
            android.app.DownloadManager.Request r=new android.app.DownloadManager.Request(android.net.Uri.parse(link));
            String file="FlowSave-"+System.currentTimeMillis()+"."+ext;
            r.setTitle(file);
            r.setNotificationVisibility(1);
            r.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS,"FlowSave/"+file);
            ((android.app.DownloadManager)a.getSystemService("download")).enqueue(r);
            info.setText("Queued · Check Downloads for progress.");
        }
    }
    new Home(MainActivity.this).show();
'''
snippet=re.sub(r'(?<![.\w])Activity\b','android.app.Activity',snippet)
snippet=re.sub(r'(?<![.\w])GradientDrawable\b','android.graphics.drawable.GradientDrawable',snippet)
block=dict(color=-11371042,id='10',nextBlock=-1,opCode='addSourceDirectly',parameters=[snippet],spec='add source directly %s',subStack1=-1,subStack2=-1,type=' ',typeName='')
files['data/logic']=crypt('@MainActivity.java_onCreate_initializeLogic\n'+json.dumps(block)+'\n\n')
view=crypt(files['data/view'],True)
web=json.loads(view.splitlines()[1])
web.update(id='webview1',type=7,parent='root',parentType=0,index=0)
web['layout'].update(width=1,height=1,gravity=0,layoutGravity=0)
files['data/view']=crypt('@main.xml\n'+json.dumps(web)+'\n\n'+view)
with zipfile.ZipFile('FlowSave-Lite.swb','w',zipfile.ZIP_DEFLATED) as z:
    for k,v in files.items():z.writestr(k,v)
with zipfile.ZipFile('FlowSave-Lite.swb') as z:
    assert json.loads(crypt(z.read('data/logic'),True).splitlines()[1])['parameters']==[snippet]
    assert z.testzip() is None
