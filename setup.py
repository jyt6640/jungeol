from pathlib import Path
import hashlib,urllib.request,os,zipfile,shutil
os.chdir(Path(__file__).parent)
target=Path('toolchain')
target.mkdir(exist_ok=True)
repo='https://repo.maven.apache.org/maven2/'
deps={
'ecj.jar':'org/eclipse/jdt/ecj/3.40.0/ecj-3.40.0.jar',
'json.jar':'org/json/json/20240303/json-20240303.jar',
'ort.aar':'com/microsoft/onnxruntime/onnxruntime-android/1.23.2/onnxruntime-android-1.23.2.aar',
'ort-linux.jar':'com/microsoft/onnxruntime/onnxruntime/1.23.2/onnxruntime-1.23.2.jar'}
ref={k:v for v,k in (l.split() for l in Path('dependencies.sha256').read_text().splitlines())}
for k,url in deps.items():
    dest=target/k
    if not dest.exists():
        with urllib.request.urlopen(repo+url) as remote,dest.open('wb') as f:shutil.copyfileobj(remote,f)
    if hashlib.sha256(dest.read_bytes()).hexdigest()!=ref[k]:raise ValueError(k)
with zipfile.ZipFile(target/'ort.aar') as z:
    for k in z.namelist():
        if k=='classes.jar' or (k.startswith('jni/arm64-v8a/') and k.endswith('.so')):z.extract(k,target/'ort')
print('OK')

model='https://huggingface.co/exp-models/dragonkue-KoEn-E5-Tiny-ONNX/resolve/5cf599a8cd6577f2f12a026130ad50132e472cfd/'
for dest,name,expected in [
    (target/'tokenizer.json','tokenizer.json','a6dd38d692ac1caa6d5dbc195d92f1f978b5c74ec60e02ed15fdf04404742fe3'),
    (Path('jungul/assets/meaning.onnx'),'onnx/model_qint8_arm64.onnx','d463c9b1c29f3202d510e2836265d60f9e6e6dd518c5930ba865700646489bd4')]:
    if not dest.exists():
        with urllib.request.urlopen(model+name) as response,dest.open('wb') as f:shutil.copyfileobj(response,f)
    if hashlib.sha256(dest.read_bytes()).hexdigest()!=expected:raise ValueError(name)
Path('jungul/build').mkdir(exist_ok=True)
