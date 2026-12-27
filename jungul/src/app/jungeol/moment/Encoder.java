package app.jungeol.moment;

import ai.onnxruntime.*;
import java.io.*;
import java.text.Normalizer;
import java.util.*;

final class Encoder implements AutoCloseable {
    static class Tokens {
        final HashMap<String,Integer> vocab = new HashMap<>(57000);
        final float[] costs;
        int longest=1;
        Tokens(InputStream input) throws IOException {
            try(DataInputStream in=new DataInputStream(new BufferedInputStream(input))){
                int count=in.readInt();
                costs=new float[count];
                for(int i=0;i<count;i++){
                    byte[] buf=new byte[in.readUnsignedShort()]; in.readFully(buf);
                    String token=new String(buf,"UTF-8"); costs[i]=in.readFloat();
                    if(i>3){vocab.put(token,i); longest=Math.max(longest,token.length());}
                }
            }
        }
        long[] encode(String query){
            String text=Normalizer.normalize("query: "+query.trim(),Normalizer.Form.NFKC).replaceAll("\\s+"," ");
            long[] ids=new long[100]; int p=1;
            for(String word:text.split(" ")){
                String normalized="▁"+word;
                int size=normalized.length();
                float[] best=new float[size+1]; Arrays.fill(best,Float.NEGATIVE_INFINITY);best[0]=0;
                int[] prev=new int[size+1], token=new int[size+1];
                for(int i=0;i<size;i++){
                    if(best[i]==Float.NEGATIVE_INFINITY)continue;
                    int width=Character.charCount(normalized.codePointAt(i));
                    for(int j=i+width;j<=size && j<=i+longest;j++){
                        Integer idx=vocab.get(normalized.substring(i,j));
                        if(idx==null&&j!=i+width)continue;
                        float s=best[i]+(idx==null?-35f:costs[idx]);
                        if(s>best[j]){best[j]=s;prev[j]=i;token[j]=idx==null?3:idx;}
                    }
                }
                int[] out=new int[size];int len=0;
                for(int j=size;j>0;j=prev[j])out[len++]=token[j];
                for(int j=len-1;j>=0&&p<99;j--){
                    if(out[j]!=3||ids[p-1]!=3)ids[p++]=out[j];
                }
                if(p>=99)break;
            }
            ids[p++]=2;
            return Arrays.copyOf(ids,p);
        }
    }
    final Tokens tokens;
    final OrtEnvironment env;
    final OrtSession session;
    Encoder(InputStream vocab,byte[] bytes) throws Exception {
        tokens=new Tokens(vocab);env=OrtEnvironment.getEnvironment();
        try(OrtSession.SessionOptions config=new OrtSession.SessionOptions()){
            config.setIntraOpNumThreads(2);config.setInterOpNumThreads(1);
            session=env.createSession(bytes,config);
        }
    }
    float[] vector(String query) throws Exception {
        long[] ids=tokens.encode(query), mask=new long[ids.length];Arrays.fill(mask,1);
        try(OnnxTensor input=OnnxTensor.createTensor(env,new long[][]{ids});
            OnnxTensor att=OnnxTensor.createTensor(env,new long[][]{mask});
            OnnxTensor types=OnnxTensor.createTensor(env,new long[1][ids.length])){
            Map<String,OnnxTensor> inputs=new HashMap<>();
            inputs.put("input_ids",input); inputs.put("attention_mask",att);inputs.put("token_type_ids",types);
            try(OrtSession.Result result=session.run(inputs)){
                float[][] vec=((float[][][])result.get(0).getValue())[0];
                float[] v=new float[384];double norm=0;
                for(float[] token:vec)for(int i=0;i<v.length;i++)v[i]+=token[i];
                for(float val:v)norm+=val*val;
                norm=Math.sqrt(Math.max(norm,1e-12));
                for(int i=0;i<v.length;i++)v[i]/=norm;
                return v;
            }
        }
    }
    public void close() throws OrtException {session.close();}
}
