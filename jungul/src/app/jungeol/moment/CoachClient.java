package app.jungeol.moment;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.*;
import javax.net.ssl.*;
import org.json.JSONObject;

/** Dedicated TLS client. No system-wide trust or proxy settings are changed. */
final class CoachClient {
    static final class Problem extends IOException {
        private static final long serialVersionUID=1L;
        Problem(String s){super(s);}
    }
    private final String host;
    private final int port;
    private final byte[] stored;
    private final String token;
    private volatile HttpsURLConnection running;
    private volatile boolean cancelled;

    static boolean local(String address) {
        if(address==null||!address.matches("(0|[1-9][0-9]{0,2})(\\.(0|[1-9][0-9]{0,2})){3}"))return false;
        String[] parts=address.split("\\.");
        for(String part:parts)if(Integer.parseInt(part)>255)return false;
        int a=Integer.parseInt(parts[0]),b=Integer.parseInt(parts[1]);
        return (a==10)||(a==192&&b==168)||(a==172&&b>=16&&b<32)||address.equals("127.0.0.1");
    }
    CoachClient(String ip,int port,String digest,String bearer)throws IOException {
        if(!local(ip)||port<1||port>65535)throw new Problem("PC의 사설 IPv4 주소를 확인하세요.");
        host=ip;this.port=port;
        stored=digest==null?null:Base64.getDecoder().decode(digest);token=bearer;
    }
    void cancel(){
        cancelled=true;
        HttpsURLConnection c=running;
        if(c!=null)c.disconnect();
    }
    JSONObject pair(String code)throws Exception{
        if(!code.matches("[0-9]{14}")||stored!=null)throw new Problem("PC의 연결 번호 14자리를 입력하세요.");
        return post("pair",new JSONObject().put("pin",code.substring(8)),code.substring(0,8));
    }
    JSONObject ask(JSONObject input)throws Exception{return post("coach",input,null);}
    JSONObject status()throws Exception{return post("status",new JSONObject(),null);}
    private JSONObject post(String action,JSONObject body,String check)throws Exception{
        if(check==null&&(stored==null||token==null||!token.matches("[a-zA-Z0-9_-]{43}")))
            throw new Problem("설정에서 PC를 연결해 주세요.");
        final class Trust implements X509TrustManager {
            byte[] actual;
            public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
            public void checkClientTrusted(X509Certificate[] chain,String type)throws CertificateException{
                throw new CertificateException();
            }
            public void checkServerTrusted(X509Certificate[] chain,String type)throws CertificateException{
                if(chain==null||chain.length<1)throw new CertificateException();
                try{
                    X509Certificate cert=chain[0];cert.checkValidity();
                    boolean validIP=false;
                    for(List<?> alt:cert.getSubjectAlternativeNames()){
                        if(Integer.valueOf(7).equals(alt.get(0))&&host.equals(alt.get(1)))validIP=true;
                    }
                    if(!validIP)throw new CertificateException();
                    byte[] hash=MessageDigest.getInstance("SHA-256").digest(cert.getEncoded());
                    if(stored!=null){
                        if(!MessageDigest.isEqual(stored,hash))throw new CertificateException();
                    }else{
                        long v=0;for(int i=0;i<4;i++)v=(v<<8)|(hash[i]&255);
                        if(!String.format(Locale.US,"%08d",v%100000000L).equals(check))throw new CertificateException();
                    }
                    actual=hash;
                }catch(Exception e){throw new CertificateException("PC 확인 실패",e);}
            }
        }
        Trust cert=new Trust();
        SSLContext tls=SSLContext.getInstance("TLS");
        tls.init(null,new TrustManager[]{cert},null);
        HttpsURLConnection c=(HttpsURLConnection)new URL("https",host,port,"/"+action).openConnection(Proxy.NO_PROXY);
        running=c;
        try{
            if(cancelled)throw new InterruptedIOException();
            c.setSSLSocketFactory(tls.getSocketFactory());
            c.setUseCaches(false);c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(5500);c.setReadTimeout(check!=null?9000:115000);
            c.setRequestMethod("POST");c.setDoOutput(true);
            c.setRequestProperty("Content-Type","application/json");
            c.setRequestProperty("Connection","close");
            if(token!=null)c.setRequestProperty("Authorization","Bearer "+token);
            byte[] payload=body.toString().getBytes(StandardCharsets.UTF_8);
            if(payload.length>32768)throw new Problem("대화 길이가 길어요. 새 대화를 시작하세요.");
            c.setFixedLengthStreamingMode(payload.length);
            try(OutputStream out=c.getOutputStream()){out.write(payload);}
            int status=c.getResponseCode();
            if(cert.actual==null)throw new SSLHandshakeException("PC not verified");
            if(status==401)throw new Problem("PC 연결이 바뀌었어요. 설정에서 다시 연결하세요.");
            if(status>=300&&status<400)throw new Problem("PC 주소를 다시 확인하세요.");
            try(InputStream in=status==200?c.getInputStream():c.getErrorStream()){
                if(in==null)throw new IOException();
                ByteArrayOutputStream buf=new ByteArrayOutputStream();
                byte[] bytes=new byte[4096];int read;
                while((read=in.read(bytes))!=-1){
                    if(buf.size()+read>32768)throw new IOException();
                    buf.write(bytes,0,read);
                }
                JSONObject answer=new JSONObject(buf.toString("UTF-8"));
                if(status!=200)throw new Problem(answer.optString("error","응답을 받을 수 없어요."));
                if(check!=null)answer.put("fingerprint",Base64.getEncoder().encodeToString(cert.actual));
                return answer;
            }
        }finally{running=null;c.disconnect();}
    }
}
