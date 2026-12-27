package app.jungeol.moment;

import java.io.*;
import java.security.*;
import java.security.cert.CertificateFactory;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.json.JSONObject;

final class SignedRelease {
    final int catalog, code, parts;
    final String catalogHash, apkHash;
    SignedRelease(byte[] raw,byte[] cert)throws Exception {
        JSONObject manifest=new JSONObject(new String(raw,StandardCharsets.UTF_8));
        byte[] payload=Base64.getDecoder().decode(manifest.getString("payload"));
        Signature verify=Signature.getInstance("SHA256withRSA");
        verify.initVerify(CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(cert)).getPublicKey());
        verify.update(payload);
        if(!verify.verify(Base64.getDecoder().decode(manifest.getString("signature"))))throw new SecurityException();
        JSONObject data=new JSONObject(new String(payload,StandardCharsets.UTF_8));
        if(!"app.jungeol.moment".equals(data.getString("package")))throw new SecurityException();
        catalog=data.getInt("catalog");catalogHash=data.getString("catalogHash");
        code=data.getInt("code");parts=data.getInt("parts");apkHash=data.getString("apkHash");
        if(code<1||parts<0||parts>16||catalog<1)throw new SecurityException();
    }
    static void validate(File file,String expected)throws Exception{
        MessageDigest digest=MessageDigest.getInstance("SHA-256");
        try(InputStream in=new FileInputStream(file)){
            byte[] buffer=new byte[65536];int n;
            while((n=in.read(buffer))!=-1)digest.update(buffer,0,n);
        }
        if(!MessageDigest.isEqual(Base64.getDecoder().decode(expected),digest.digest()))throw new SecurityException();
    }
}
