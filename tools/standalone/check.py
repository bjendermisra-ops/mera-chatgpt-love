"""Check the Java and manifest in the final SWB using a minimal launcher shell."""
import sys,zipfile,json,subprocess
from pathlib import Path
from Crypto.Cipher import AES
from Crypto.Util.Padding import unpad
swb,target,ecj,android=sys.argv[1:]
out=Path(target);out.mkdir(parents=True,exist_ok=True)
key=b'sketchwaresecure'
with zipfile.ZipFile(swb) as z:
    assert not z.testzip()
    sdk=out/'unity-4.22.jar'
    sdk.write_bytes(z.read('local_libs/unity-ads-v4.22.0/classes.jar'))
    import os
    gson=out/"gson-2.13.2.jar"
    gson.write_bytes(z.read("local_libs/gson-v2.13.2/classes.jar"))
    assert b'Lcom/google/gson/Gson;' in z.read("local_libs/gson-v2.13.2/classes.dex")
    assert any(x["dependency"]=="com.google.code.gson:gson" for x in json.loads(z.read("data/local_library")))
    android+=os.pathsep+str(sdk)+os.pathsep+str(gson)
    lib=unpad(AES.new(key,AES.MODE_CBC,key).decrypt(z.read('data/library')),16).decode()
    ad=json.loads(lib.split('@admob')[1].split('@')[0])
    assert ad['useYn']=='Y' and ad['configurations']['unity_enabled'] and ad['configurations']['unity_test_mode']
    pkg=json.loads(unpad(AES.new(key,AES.MODE_CBC,key).decrypt(z.read("project")),16))["my_sc_pkg_name"]
    assert pkg==("com.allinone.pdf.image.tools.calculator" if "-RequestedID" in swb else "com.devsantosh.flowsave")
    assert all(b'com.my.newproject59' not in z.read(n) for n in z.namelist() if n.endswith('.java'))
    logic=unpad(AES.new(key,AES.MODE_CBC,key).decrypt(z.read('data/logic')),16).decode()
    code=json.loads(logic.splitlines()[1])['parameters'][0]
    for n in z.namelist():
        if n.startswith('data/files/'):
            target=out/n
            assert out.resolve() in target.resolve().parents
            z.extract(n,out)
    attrs=json.loads(z.read('data/Injection/androidmanifest/attributes.json'))
    app=z.read('data/Injection/androidmanifest/app_components.txt').decode()
perms=''.join('<uses-permission '+a['value']+'/>' for a in attrs if a['name']=='_application_permissions')
flags=' '.join(a['value'] for a in attrs if a['name']=='_application_attrs')
(out/'AndroidManifest.xml').write_text('<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="'+pkg+'">'+perms+'<application '+flags+'><activity android:name=".MainActivity" android:exported="true"><intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter></activity>'+app+'</application></manifest>')
java=out/'data/files/java'
(java/'MainActivity.java').write_text('package '+pkg+'; public class MainActivity extends android.app.Activity { protected void onCreate(android.os.Bundle b){super.onCreate(b);'+code+'}}')
files=list(java.glob('*.java'))
assert len(files)==11
subprocess.run(['java','-jar',ecj,'-1.8','-proc:none','-warn:none','-cp',android,'-d',str(out/'classes')]+list(map(str,files)),check=True)
classes=list((out/'classes').rglob('*.class'))
assert classes and all(f.read_bytes()[6:8]==bytes([0,52]) for f in classes)
print('Java 8:',len(classes),'class files')
