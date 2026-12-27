package app.jungeol.moment;

import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

final class Catalog {
    final String json;
    final int[] indexes;
    final float[][] vectors;
    final int version, count;
    Catalog(InputStream input) throws Exception {
        try(DataInputStream din=new DataInputStream(new BufferedInputStream(input))){
            version=din.readInt();int size=din.readInt(),n=din.readInt();
            if(version<1||size<5||size>4000000||n<1||n>16000)throw new IOException();
            byte[] payload=new byte[size]; din.readFully(payload);
            json=new String(payload,StandardCharsets.UTF_8);
            JSONArray a=new JSONArray(json);count=a.length();
            for(int i=0;i<count;i++){
                JSONObject s=a.getJSONObject(i);
                if(!s.getString("video").matches("[A-Za-z0-9_-]{11}")||
                   !s.getString("id").matches("[a-z0-9-]+")||s.getDouble("start")<0||
                  s.getDouble("end")<=s.getDouble("start")||s.getDouble("end")-s.getDouble("start")>40) throw new IOException();
                for(String key:new String[]{"title","category","before","after","en","channel","kind"}) s.getString(key);
                s.getJSONArray("keys");
            }
            indexes=new int[n];vectors=new float[n][384];
            for(int i=0;i<n;i++){
                indexes[i]=din.readInt();
                if(indexes[i]>=count||indexes[i]<0)throw new IOException();
                for(int j=0;j<384;j++)vectors[i][j]=din.readFloat();
            }
            if(din.read()!=-1)throw new IOException();
        }
    }
    double[] compare(float[] v){
        double[] scores=new double[count];
        for(int i=0;i<indexes.length;i++){
            float[] vec=vectors[i];double value=0;
            for(int k=0;k<vec.length;k++)value+=v[k]*vec[k];
            scores[indexes[i]]=Math.max(scores[indexes[i]],value);
        }
        return scores;
    }
}
