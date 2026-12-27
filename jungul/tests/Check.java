package app.jungeol.moment;
import java.nio.file.*;
import java.io.*;
import java.util.*;
class Check {
    public static void main(String[] args) throws Exception{
        Catalog c=new Catalog(new FileInputStream("assets/catalog.bin"));
        try(Encoder e=new Encoder(new FileInputStream("assets/words.bin"),Files.readAllBytes(Paths.get("assets/meaning.onnx")))){
            for(String line:Files.readAllLines(Paths.get("tests/tokens.tsv"))){
                String[] parts=line.split("\\t");long[] ids=e.tokens.encode(parts[0]);
                String encoded=Arrays.toString(ids).replaceAll("[\\[\\],]","");
                if(!encoded.equals(parts[1])) throw new Exception(parts[0]+" "+encoded+" != "+parts[1]);
                double[] out=c.compare(e.vector(parts[0]));
                System.out.println(parts[0]+"\t"+Arrays.toString(out));
            }
        }
    }
}
