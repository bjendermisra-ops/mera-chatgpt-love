from pathlib import Path
from tempfile import TemporaryDirectory
import subprocess
s=(Path(__file__).parent/'tools/standalone/offers.inc').read_text()
with TemporaryDirectory() as t:
 p=Path(t)/'Test.java'
 p.write_text('''class Test {
 static class Transfer {static long started;}
 static class SharedPreferences {
 int value;
 int getInt(String key,int fallback){return value;}
 SharedPreferences edit(){return this;}
 SharedPreferences putInt(String key,int v){value=v;return this;}
 void apply(){}
 }
 '''+s[:s.index('        void completionOffer')].replace('LinearLayout sponsor;','')+'''
 public static void main(String[] args){
 SharedPreferences prefs = new SharedPreferences();
 for(int i=1;i<=12;i++){
 Transfer.started=i;
 recordBatch(prefs,0,1,false,true);
 recordBatch(prefs,1,2,false,true);
 recordBatch(prefs,1,1,true,true);
 recordBatch(prefs,1,1,false,false);
 if(prefs.value!=(i-1)%3||dueTransfer!=-1)throw new AssertionError();
 recordBatch(prefs,15,15,false,true);
 if(prefs.value!=i%3||dueTransfer!=(i%3==0?i:-1))throw new AssertionError();
 }
 System.out.println("PASS 12 successful batches, 48 excluded batches");
 }}
 ''')
 subprocess.run(['java',str(p)],check=True)
