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
project.update(my_app_name='FlowSave Lite',my_ws_name='FlowSaveLite',sc_ver_name='1.2',sc_ver_code='3')
files['project']=crypt(json.dumps(project))
source=Path('src/main/java/com/my/newproject59/MainActivity.java').read_text()
snippet=source[source.index('static class Home'):source.index('        void begin')].replace('static class Home','class Home')
for section in ('FORMAT','STATUS'):
    snippet=re.sub('// '+section+'.*?// END '+section,'',snippet,flags=re.S)
snippet=snippet.replace('Up to 10 links  ·  One format per batch','Lite  /  Direct media links only')
helper=Path('src/main/java/com/my/newproject59/Links.java').read_text()
helper=helper[helper.index('static final Pattern'):helper.index('static String failure')].replace('static ','')
for word,package in [('URI','java.net'),('Pattern','java.util.regex'),('Matcher','java.util.regex'),('ArrayList','java.util'),('LinkedHashSet','java.util')]:
    helper=re.sub(r'\b'+word+r'\b',package+'.'+word,helper)
snippet=snippet.replace('Links.parse','parse')
snippet+=helper+r'''
        void begin(String batch){
            int queued=0;
            for(String link:parse(batch)){
            String ext=android.webkit.MimeTypeMap.getFileExtensionFromUrl(link).toLowerCase(java.util.Locale.ROOT);
            if(!ext.matches("mp4|webm|mkv|m4a|mp3|wav|ogg|mov|flac|aac")){
                continue;
            }
            if(android.os.Build.VERSION.SDK_INT<29){info.setText("Android 10+ required.");return;}
            android.app.DownloadManager.Request r=new android.app.DownloadManager.Request(android.net.Uri.parse(link));
            String file="FlowSave-"+java.util.UUID.randomUUID()+"."+ext;
            r.setTitle(file);
            r.setNotificationVisibility(1);
            r.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS,"FlowSave/"+file);
            ((android.app.DownloadManager)a.getSystemService("download")).enqueue(r);
            queued++;
            }
            info.setText("Queued "+queued+" direct files. Page links need the full APK.");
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
