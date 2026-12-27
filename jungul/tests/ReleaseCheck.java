package app.jungeol.moment;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

public class ReleaseCheck {
    public static void main(String[] args)throws Exception{
        Path d=Paths.get(args[0]);
        byte[] cert=Files.readAllBytes(Paths.get("../secure/key.cer"));
        byte[] data=Files.readAllBytes(d.resolve("latest.json"));
        SignedRelease signed=new SignedRelease(data,cert);
        File file=d.resolve("catalog.bin").toFile();
        SignedRelease.validate(file,signed.catalogHash);
        Catalog newc=new Catalog(new FileInputStream(file));
        Catalog old=new Catalog(new FileInputStream("assets/catalog.bin"));
        if(signed.catalog!=newc.version||old.version>=newc.version||old.count+4!=newc.count)throw new Exception();
        if(signed.parts>0){
            File apk=new File("build/reassembled.apk");
            try(FileOutputStream out=new FileOutputStream(apk)){
                for(int i=0;i<signed.parts;i++)Files.copy(d.resolve("apk-"+i+".bin"),out);
            }
            SignedRelease.validate(apk,signed.apkHash);
        }
        JSONObject broken=new JSONObject(new String(data,"UTF-8"));
        byte[] raw=Base64.getDecoder().decode(broken.getString("payload"));
        raw[3]^=1;
        broken.put("payload",Base64.getEncoder().encodeToString(raw));
        try{new SignedRelease(broken.toString().getBytes("UTF-8"),cert);throw new Exception("tamper accepted");}
        catch(SecurityException ok){}
        try{SignedRelease.validate(new File("assets/catalog.bin"),signed.catalogHash);throw new Exception("old catalog accepted");}
        catch(SecurityException ok){}
        System.out.println("Verified update v"+old.version+" -> "+newc.version+" ("+old.count+" -> "+newc.count+"), apk parts "+signed.parts+", signed payload and file integrity checks passed.");
    }
}
