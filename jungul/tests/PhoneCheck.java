package app.jungeol.moment;

import java.io.*;
import java.net.*;
import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public class PhoneCheck {
    static void check(boolean b){if(!b)throw new AssertionError();}
    interface Attempt {void run()throws Exception;}
    static void rejected(Attempt a)throws Exception{
        try{a.run();throw new AssertionError("accepted invalid response");}catch(ChatGPT.Problem ok){}
    }
    static int callback(String url)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection(Proxy.NO_PROXY);
        c.setConnectTimeout(1500);c.setReadTimeout(2000);
        try{return c.getResponseCode();}finally{c.disconnect();}
    }
    static String signed(KeyPair pair,JSONObject claims)throws Exception{
        String h=ChatGPT.b64("{\"alg\":\"RS256\",\"kid\":\"test\"}".getBytes(UTF_8));
        String body=h+"."+ChatGPT.b64(claims.toString().getBytes(UTF_8));
        Signature sig=Signature.getInstance("SHA256withRSA");
        sig.initSign(pair.getPrivate());sig.update(body.getBytes(UTF_8));
        return body+"."+ChatGPT.b64(sig.sign());
    }
    static JSONObject reply(String events)throws Exception{
        return ChatGPT.stream(new BufferedReader(new StringReader(events)));
    }
    public static void main(String[] args)throws Exception{
        String oldCallback,oldNonce,oldVerifier;
        FutureTask<Map<String,String>> abandoned;
        try(ChatGPT.Login first=new ChatGPT.Login("")){
            oldCallback="/auth/callback?state="+first.state+"&code=older&client_id=test";
            oldNonce=first.nonce;oldVerifier=first.verifier;
            abandoned=new FutureTask<>(first::await);
            Thread listener=new Thread(abandoned);listener.setDaemon(true);listener.start();
        }
        try{abandoned.get(3,TimeUnit.SECONDS);throw new AssertionError("cancelled login completed");}
        catch(ExecutionException ended){check(ended.getCause() instanceof IOException);}
        try(ChatGPT.Login retry=new ChatGPT.Login("")){
            check(!retry.nonce.equals(oldNonce)&&!retry.verifier.equals(oldVerifier));
            check(retry.parse(oldCallback)==null);
            FutureTask<Map<String,String>> fresh=new FutureTask<>(retry::await);
            Thread listener=new Thread(fresh);listener.setDaemon(true);listener.start();
            check(callback(retry.redirect+oldCallback.substring(oldCallback.indexOf('?')))==400);
            check(callback(retry.redirect+"?state="+retry.state+"&code=new&client_id=test")==200);
            check("new".equals(fresh.get(3,TimeUnit.SECONDS).get("code")));
        }
        System.out.println("PASS restart cancels old callback and isolates new login");
        KeyPairGenerator g=KeyPairGenerator.getInstance("RSA");g.initialize(2048);
        KeyPair pair=g.generateKeyPair();
        RSAPublicKey pub=(RSAPublicKey)pair.getPublic();
        JSONArray keys=new JSONArray().put(new JSONObject().put("kty","RSA").put("kid","test")
            .put("n",ChatGPT.b64(pub.getModulus().toByteArray())).put("e",ChatGPT.b64(pub.getPublicExponent().toByteArray())));
        try(ChatGPT.Login login=new ChatGPT.Login("")){
            String uri=login.url("urn:uuid:"+UUID.randomUUID());
            check(uri.startsWith("https://auth.openai.com/api/accounts/authorize?client_id=dynamic_agent_client"));
            check(uri.contains("code_challenge="+ChatGPT.b64(MessageDigest.getInstance("SHA-256").digest(login.verifier.getBytes(UTF_8)))));
            check(uri.contains(ChatGPT.DIRECT)&&!uri.contains(login.verifier));
            check(login.redirect.startsWith("http://127.0.0.1:"));
            FutureTask<Map<String,String>> task=new FutureTask<>(login::await);
            Thread listener=new Thread(task);listener.setDaemon(true);listener.start();
            check(callback(login.redirect+"?state=wrong&code=1")==400);
            check(callback(login.redirect+"?state="+login.state+"&code=sample&client_id=test")==200);
            Map<String,String> params=task.get(3,TimeUnit.SECONDS);
            check("test".equals(login.client(params)));
            check(login.parse("/auth/callback?state="+login.state+"&state="+login.state)==null);
            long now=System.currentTimeMillis()/1000;
            JSONObject claims=new JSONObject().put("nonce",login.nonce).put("sub","user").put("iss",ChatGPT.AUTH)
                .put("exp",now+3600).put("iat",now).put("aud","test");
            String jwt=signed(pair,claims);
            check(ChatGPT.verify(jwt,"test",login.nonce,keys).getString("sub").equals("user"));
            rejected(()->ChatGPT.verify(jwt,"other",login.nonce,keys));
            rejected(()->ChatGPT.verify(jwt,"test","other",keys));
            rejected(()->ChatGPT.verify(signed(pair,new JSONObject(claims.toString()).put("exp",now-1)),"test",login.nonce,keys));
            rejected(()->ChatGPT.verify(signed(g.generateKeyPair(),claims),"test",login.nonce,keys));
            JSONObject grant=new JSONObject().put("access_token","demo").put("refresh_token","one").put("id_token",jwt)
                .put("expires_in",3600).put("scope",ChatGPT.SCOPES);
            ChatGPT mock=new ChatGPT(){
                @Override JSONObject request(String path,String token,String body,boolean streaming)throws Exception{
                    check(token==null);
                    if(path.equals(AUTH+"/.well-known/jwks.json"))return new JSONObject().put("keys",keys);
                    check(path.equals(TOKEN)&&body.contains("client_id=test")&&!body.contains("client_secret"));
                    if(body.contains("grant_type=refresh_token")){
                        check(body.contains("refresh_token=one"));
                        return new JSONObject().put("access_token","renewed").put("refresh_token","two").put("expires_in",3600);
                    }
                    check(body.contains("code_verifier="+login.verifier)&&body.contains("code=sample"));
                    return grant;
                }
            };
            JSONObject account=mock.signIn(login,params,"");
            JSONObject next=mock.renew(account);
            check(next.getString("refresh").equals("two")&&next.getString("access").equals("renewed"));
            rejected(()->mock.signIn(login,params,"wrongUser"));
            rejected(()->ChatGPT.credentials(grant.put("scope","openid"),new JSONObject()));
            params.put("error","access_denied");
            rejected(()->login.client(params));
        }
        try(ChatGPT.Login returning=new ChatGPT.Login("old")){
            check(!returning.url("app").contains("agent_name_hint"));
            Map<String,String> params=returning.parse("/auth/callback?state="+returning.state+"&code=x");
            check("old".equals(returning.client(params)));
            params.put("client_id","different");rejected(()->returning.client(params));
        }
        check("visible".equals(ChatGPT.choose(new JSONArray("[{\"visibility\":\"hide\",\"slug\":\"x\"},{\"visibility\":\"list\",\"slug\":\"visible\"}]"))));
        JSONObject input=new JSONObject().put("situation","카페에서 주문").put("history",new JSONArray()).put("message","").put("extra","excluded");
        JSONObject body=ChatGPT.payload("demo",input);
        check(body.getBoolean("stream")&&!body.getBoolean("store")&&!body.toString().contains("excluded"));
        JSONObject a=new JSONObject().put("line","What would you like?").put("hint","한 잔").put("meaning","주문")
            .put("alternate","One latte, please.").put("expression","A latte, please.").put("feedback","");
        String part="data: "+new JSONObject().put("type","response.output_text.delta").put("delta",a.toString())+"\n\n";
        String complete="data: {\"type\":\"response.completed\"}\n\n";
        check(reply(part+complete).getString("expression").equals("A latte, please."));
        JSONObject edit=ChatGPT.payload("demo",new JSONObject().put("kind","journal").put("prompt","Please edit").put("secret","excluded"));
        check(!edit.getBoolean("store")&&edit.toString().contains("Please edit")&&!edit.toString().contains("excluded"));
        String journal=new JSONObject().put("journalText","I went home.").toString();
        String chunk=new JSONObject().put("type","response.output_text.delta").put("delta",journal).toString();
        check(reply("data: "+chunk+"\n\n"+complete).getString("journalText").equals("I went home."));
        rejected(()->reply(part));
        rejected(()->reply(part+"data: {\"type\":\"response.incomplete\"}\n\n"));
        rejected(()->reply(part+"data: {\"type\":\"response.failed\",\"response\":{\"error\":{\"code\":\"subscription_sharing_usage_limit_exceeded\"}}}\n\n"));
        System.out.println("PASS loopback, PKCE, ID checks, consent, refresh, model choice and streaming (test credentials)");
    }
}
