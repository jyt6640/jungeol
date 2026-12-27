from pathlib import Path
from base64 import b64encode
from cryptography.hazmat.primitives.serialization import pkcs12
from cryptography.hazmat.primitives import hashes,serialization
from cryptography.hazmat.primitives.asymmetric import padding
import hashlib,json,struct,sys,os
from xml.etree.ElementTree import parse
dest=Path(sys.argv[1]);dest.mkdir(exist_ok=True,parents=True)
def b64(b):return b64encode(b).decode('ascii')
def digest(b):return b64(hashlib.sha256(b).digest())
manifest=parse('AndroidManifest.xml').getroot()
ver=manifest.get('{http://schemas.android.com/apk/res/android}versionName')
code=int(manifest.get('{http://schemas.android.com/apk/res/android}versionCode'))
data=Path('build/catalog.bin').read_bytes()
cv,length,n=struct.unpack('>iii',data[:12])
lessons=json.loads(data[12:12+length])
assert len(lessons)==len({s['id'] for s in lessons}) and cv>0
(dest/'catalog.bin').write_bytes(data)
artifact=Path('dist/Jungeol-'+ver+'.apk').read_bytes()
size=10*1024**2
parts=[artifact[i:i+size] for i in range(0,len(artifact),size)] if '--catalog-only' not in sys.argv else []
for i,part in enumerate(parts):(dest/f'apk-{i}.bin').write_bytes(part)
payload=json.dumps(dict(package=manifest.get('package'),catalog=cv,catalogHash=digest(data),code=code,parts=len(parts),apkHash=digest(artifact)),separators=(',',':')).encode()
key=Path(os.getenv('SIGNING_DIR','../secure'))
signer,cert,c=pkcs12.load_key_and_certificates((key/'key.jks').read_bytes(),(key/'pass').read_bytes().strip())
assert cert.public_bytes(serialization.Encoding.DER)==(key/'key.cer').read_bytes()
sig=signer.sign(payload,padding.PKCS1v15(),hashes.SHA256())
cert.public_key().verify(sig,payload,padding.PKCS1v15(),hashes.SHA256())
(dest/'latest.json').write_text(json.dumps(dict(payload=b64(payload),signature=b64(sig))))
print('Android',ver,'catalog',cv,len(lessons),'scenes',len(parts),'parts',len(artifact),'bytes')
