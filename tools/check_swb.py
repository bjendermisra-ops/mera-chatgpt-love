"""Compile the code actually recovered from a Sketchware backup at Java level 7."""
import json,sys,subprocess,tempfile,zipfile,pathlib
from Crypto.Cipher import AES
from Crypto.Util.Padding import unpad
swb,ecj,android=sys.argv[1:]
key=b'sketchwaresecure'
with zipfile.ZipFile(swb) as z:
    assert z.testzip() is None
    logic=unpad(AES.new(key,AES.MODE_CBC,key).decrypt(z.read('data/logic')),16).decode()
    snippet=json.loads(logic.splitlines()[1])['parameters'][0]
source="""package com.my.newproject59;
import android.content.*;
import android.view.*;
import android.widget.*;
public class MainActivity extends android.app.Activity {
    protected void onCreate(android.os.Bundle b){super.onCreate(b);initializeLogic();}
    private void initializeLogic(){
"""+snippet+"\n}}"
with tempfile.TemporaryDirectory() as d:
    file=pathlib.Path(d)/'MainActivity.java'
    file.write_text(source)
    subprocess.run(['java','-jar',ecj,'-proc:none','-warn:none','-1.7','-encoding','UTF-8','-cp',android,'-d',d,str(file)],check=True)
    assert snippet.isascii() and '->' not in snippet
    classes=list(pathlib.Path(d).rglob('*.class'))
    assert classes and all(f.read_bytes()[6:8]==bytes([0,51]) for f in classes)
    print('Java 7 OK:',len(classes),'classes')
