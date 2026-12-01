from pathlib import Path
import subprocess, zipfile
root=Path(__file__).parent
sdk=Path('D:/Android/sdk'); bt=sdk/'build-tools/37.0.0'; android=sdk/'platforms/android-37.0/android.jar'
jdk=Path('C:/Program Files/Microsoft/jdk-25.0.5.102-hotspot/bin')
out=root/'instrumentation';out.mkdir(exist_ok=True);classes=out/'classes';classes.mkdir(exist_ok=True)
manifest=out/'AndroidManifest.xml'
manifest.write_text('''<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="org.example.tgx.pr1117test"><uses-sdk android:minSdkVersion="33" android:targetSdkVersion="37"/><application android:debuggable="true" android:label="PR1117 renderer fixtures"/><instrumentation android:name="org.example.tgx.pr1117test.RendererInstrumentation" android:targetPackage="org.example.tgx"/></manifest>''')
def run(*args):subprocess.run(list(map(str,args)),check=True)
run(jdk/'javac.exe','--release','8','-cp',android,'-d',classes,root/'RendererInstrumentation.java')
run(jdk/'java.exe','-cp',bt/'lib/d8.jar','com.android.tools.r8.D8','--lib',android,'--output',out,*classes.rglob('*.class'))
run(bt/'aapt2.exe','link','-I',android,'--manifest',manifest,'-o',out/'unsigned.apk')
with zipfile.ZipFile(out/'unsigned.apk','a') as z:z.write(out/'classes.dex','classes.dex')
run(bt/'zipalign.exe','-f','4',out/'unsigned.apk',out/'aligned.apk')
run(jdk/'java.exe','-jar',bt/'lib/apksigner.jar','sign','--ks','C:/Users/ridro_nr05yut/.android/debug.keystore','--ks-pass','pass:android','--key-pass','pass:android','--out',out/'renderer-test.apk',out/'aligned.apk')
print('Instrumentation APK:',out/'renderer-test.apk')
