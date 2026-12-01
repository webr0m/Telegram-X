from pathlib import Path
import subprocess, json, hashlib, zipfile
root=Path(__file__).parent
adb=Path('D:/Android/sdk/platform-tools/adb.exe')
repo=Path('D:/Descargas/tgx-pr-folder-color')
def run(*args,**kwargs):return subprocess.run([str(adb),'-s','emulator-5562',*map(str,args)],check=True,**kwargs)
apkdir=repo/'app/build/outputs/apk/latest/debug'
output=json.loads((apkdir/'output-metadata.json').read_text())
assert output['applicationId']=='org.example.tgx'
assert len(output['elements'])==1
assert output['elements'][0]['versionName']=='0.29.2.1835-x64-debug'
apk=apkdir/output['elements'][0]['outputFile']
with zipfile.ZipFile(apk) as z: assert 'lib/x86_64/libtgxjni.so' in z.namelist()
run('install','-r',apk)
run('install','-r',root/'instrumentation/renderer-test.apk')
run('logcat','-c')
with (root/'instrumentation.log').open('wb') as stream:
    run('shell','am','instrument','-r','-w','org.example.tgx.pr1117test/org.example.tgx.pr1117test.RendererInstrumentation',stdout=stream,stderr=subprocess.STDOUT)
log=(root/'instrumentation.log').read_text(encoding='utf-8',errors='replace')
print(log)
assert 'INSTRUMENTATION_CODE: -1' in log and 'TOTAL 64 checks' in log, 'Read instrumentation.log and logcat'
for name in ['pr1117-renderer.png','pr1117-renderer.txt']:
    with (root/name).open('wb') as stream:run('exec-out','run-as','org.example.tgx','cat','files/'+name,stdout=stream)
with (root/'emulator-logcat.txt').open('wb') as stream:run('logcat','-d',stdout=stream)
metadata={'head':subprocess.check_output(['git','-C',str(repo),'rev-parse','HEAD'],text=True).strip(),'base':subprocess.check_output(['git','-C',str(repo),'rev-parse','upstream/main'],text=True).strip(),'checks':64,'renders':24,'paths':4,'placements':2,'android':subprocess.check_output([str(adb),'-s','emulator-5562','shell','getprop','ro.build.version.release'],text=True).strip(),'apk_sha256':hashlib.file_digest(apk.open('rb'),'sha256').hexdigest(),'fixture_sha256':hashlib.file_digest((root/'pr1117-renderer.png').open('rb'),'sha256').hexdigest()}
(root/'validation.json').write_text(json.dumps(metadata,indent=2),encoding='utf-8')
print(json.dumps(metadata,indent=2))
