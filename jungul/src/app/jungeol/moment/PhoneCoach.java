package app.jungeol.moment;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.security.keystore.*;
import java.io.*;
import java.net.SocketTimeoutException;
import java.security.KeyStore;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Own all ChatGPT credentials on the native side. Only practice content crosses the web channel. */
final class PhoneCoach {
    private static final String KEY="jungeol.phone.v1";
    private final MainActivity app;
    private final SharedPreferences prefs;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile ChatGPT.Login pending;
    private volatile ChatGPT network;
    private volatile boolean busy,closed,waitingForBrowser;
    private volatile int sequence;
    private String model="";
    private boolean welcome;

    PhoneCoach(MainActivity app){
        this.app=app;
        prefs=app.getSharedPreferences("phone_v1",0);
    }
    private SecretKey key()throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(ks.containsAlias(KEY))return (SecretKey)ks.getKey(KEY,null);
        KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(KEY,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build());
        return g.generateKey();
    }
    private JSONObject load()throws Exception{
        if(!prefs.contains("sealed"))return new JSONObject();
        String[] sealed=prefs.getString("sealed","").split("\\.");
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,ChatGPT.un64(sealed[0])));
        return new JSONObject(new String(c.doFinal(ChatGPT.un64(sealed[1])),UTF_8));
    }
    private void save(JSONObject account)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());
        String value=ChatGPT.b64(c.getIV())+"."+ChatGPT.b64(c.doFinal(account.toString().getBytes(UTF_8)));
        if(!prefs.edit().putString("sealed",value).putBoolean("signed",account.has("access")).commit())
            throw new IOException();
    }
    private void forget(){
        model="";prefs.edit().remove("sealed").remove("signed").commit();
    }
    private void clearSession(JSONObject old)throws Exception{
        model="";
        try{save(new JSONObject().put("client",old.getString("client")).put("sub",old.getString("sub")));}
        catch(Exception e){forget();}
    }
    void state(String error){
        if(!closed)app.send("phoneState","signed",prefs.getBoolean("signed",false),"busy",busy,
            "registered",prefs.contains("sealed"),"waiting",waitingForBrowser,"error",error);
    }
    private String message(Exception e){
        if(e instanceof ChatGPT.Problem)return e.getMessage();
        if(e instanceof SocketTimeoutException)return "응답 시간이 지났어요. 잠시 후 다시 시도해 주세요.";
        if(e instanceof IOException)return "ChatGPT에 연결하지 못했어요. 휴대폰 인터넷 연결을 확인해 주세요.";
        return "ChatGPT 연결 정보를 확인하지 못했어요. 다시 로그인해 주세요.";
    }
    private static final String CHROME="com.android.chrome";
    void openWeb(){
        if(waitingForBrowser)cancelLogin();
        try{
            app.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://chatgpt.com/"))
                .addCategory(Intent.CATEGORY_BROWSABLE).setPackage(CHROME));
        }catch(ActivityNotFoundException|SecurityException e){app.notice("Chrome을 설치하거나 활성화해 주세요.");}
    }
    private void openLogin(String url,String mode){
        boolean fresh="fresh".equals(mode),chrome=fresh||"chrome".equals(mode);
        Intent browser=new Intent(Intent.ACTION_VIEW,Uri.parse(url));
        browser.addCategory(Intent.CATEGORY_BROWSABLE);
        if(chrome)browser.setPackage(CHROME);
        if(!"chrome".equals(mode)){
            Bundle extras=new Bundle();
            extras.putBinder("android.support.customtabs.extra.SESSION",null);
            browser.putExtras(extras);
        }
        if(fresh){
            // A fresh tab uses its own cookies without deleting the user's browser data.
            browser.putExtra("androidx.browser.customtabs.extra.ENABLE_EPHEMERAL_BROWSING",true);
        }
        try{app.startActivity(browser);}
        catch(ActivityNotFoundException|SecurityException e){
            cancelLogin();
            state(chrome?"Chrome을 설치하거나 활성화한 뒤 다시 시도하세요. 기본 브라우저로도 로그인할 수 있어요.":"기본 브라우저를 확인하거나 새 Chrome 세션을 선택하세요.");
        }
    }
    void login(boolean different,String mode){
        if(!"default".equals(mode)&&busy&&waitingForBrowser)cancelLogin();
        if(busy||closed||prefs.getBoolean("signed",false))return;
        busy=true;state("");int id=++sequence;
        worker.execute(()->{
            String failure="";
            try{
                if(id!=sequence)return;
                JSONObject old=different?new JSONObject():load();
                String host=prefs.getString("host","");
                if(host.isEmpty()){
                    host="urn:uuid:"+UUID.randomUUID();
                    if(!prefs.edit().putString("host",host).commit())throw new IOException();
                }
                try(ChatGPT.Login attempt=new ChatGPT.Login(old.optString("client"))){
                    pending=attempt;
                    String url=attempt.url(host);
                    app.runOnUiThread(()->{
                        if(closed||sequence!=id)return;
                        waitingForBrowser=true;state("");
                        openLogin(url,mode);
                    });
                    if(id!=sequence)return;
                    Map<String,String> params=attempt.await();
                    pending=null;
                    attempt.close();
                    if(id!=sequence)return;
                    waitingForBrowser=false;state("");
                    ChatGPT api=network=new ChatGPT();
                    JSONObject account;
                    try{
                        account=api.signIn(attempt,params,old.optString("sub"));
                    }catch(ChatGPT.Problem e){
                        if("invalid_grant".equals(e.code)&&id==sequence){
                            if(!different&&!old.has("client"))save(new JSONObject().put("client",attempt.client(params)));
                            throw new ChatGPT.Problem("code_expired","브라우저에서 받은 일회용 코드가 만료됐어요. 새 Chrome 세션으로 다시 시도하세요.");
                        }
                        throw e;
                    }
                    if(id!=sequence)return;
                    save(account);model="";
                    app.runOnUiThread(()->{
                        if(closed)return;
                        welcome=!prefs.getBoolean("welcome",false);resume();
                    });
                }
            }catch(Exception e){
                failure=e instanceof SocketTimeoutException&&waitingForBrowser
                    ?"5분 동안 브라우저에서 결과가 오지 않았어요. 이전 탭을 닫고 다시 시작하세요.":message(e);
            }
            finally{
                network=null;pending=null;
                final String result=failure;
                app.runOnUiThread(()->{
                    if(id==sequence&&!closed){waitingForBrowser=false;busy=false;state(result);}
                });
            }
        });
    }
    void resume(){
        if(!welcome||closed||app.isFinishing()||!app.hasWindowFocus())return;
        welcome=false;
        new AlertDialog.Builder(app).setTitle("ChatGPT 연결 완료")
            .setMessage("이제 PC 없이 대화할 수 있어요. 연습할 상황과 최근 대화는 OpenAI로 전송되고 ChatGPT 요금제의 사용량이나 크레딧이 차감돼요. ChatGPT 설정에서 사용량을 관리할 수 있어요.")
            .setPositiveButton("확인",null).show();
        prefs.edit().putBoolean("welcome",true).apply();
    }
    void cancelLogin(){
        if(!busy)return;
        cancel();waitingForBrowser=false;busy=false;state("");
    }
    void logout(){
        if(busy||closed)return;
        new AlertDialog.Builder(app).setTitle("ChatGPT에서 로그아웃할까요?")
            .setMessage("이 휴대폰의 중얼에서 연결을 해제해요. 다시 로그인하면 사용할 수 있어요.")
            .setNegativeButton("취소",null).setPositiveButton("로그아웃",(d,i)->signOut()).show();
    }
    private void signOut(){
        busy=true;state("");worker.execute(()->{
            boolean revoked=false;
            try{
                JSONObject old=load();
                clearSession(old);
                if(old.has("refresh")){
                    ChatGPT api=network=new ChatGPT();
                    for(int t=0;t<2;t++){
                        try{api.revoke(old);revoked=true;break;}
                        catch(IOException e){if(t==0)Thread.sleep(750);}
                    }
                }else revoked=true;
            }catch(Exception ignored){forget();}
            finally{
                network=null;busy=false;
                state(revoked?"":"기기에서 로그아웃했어요. 원격 해제를 확인하지 못했으니 ChatGPT 설정에서 중얼 연결을 확인하세요.");
            }
        });
    }
    void ask(JSONObject input)throws Exception{
        int id=input.getInt("id"),task=++sequence;
        if(busy||!prefs.getBoolean("signed",false)){
            app.send("coachError","id",id,"error","먼저 ChatGPT 로그인을 완료해 주세요.");return;
        }
        worker.execute(()->{
            JSONObject account=null;
            try{
                if(task!=sequence)return;
                account=load();
                ChatGPT api=network=new ChatGPT();
                boolean renewed=account.getLong("expires")<System.currentTimeMillis()+90000;
                if(renewed){
                    account=api.renew(account);save(account);
                }
                if(task!=sequence)return;
                for(;;){
                    try{
                        if(model.isEmpty())model=api.model(account);
                        if(task!=sequence)return;
                        JSONObject answer=api.ask(account,model,input);
                        if(task==sequence)app.send("coachAnswer","id",id,"reply",answer,"provider","chatgpt");
                        break;
                    }catch(ChatGPT.Problem problem){
                        if(task!=sequence||renewed||problem.status!=401||problem.invalidSession())throw problem;
                        account=api.renew(account);save(account);renewed=true;
                        if(task!=sequence)return;
                    }
                }
            }catch(Exception e){
                if(task!=sequence)return;
                String error=message(e);model="";
                if(e instanceof ChatGPT.Problem){
                    ChatGPT.Problem problem=(ChatGPT.Problem)e;
                    if(problem.invalidSession()||problem.code.equals("no_scope")||problem.status==401){
                        try{clearSession(account);}catch(Exception ignored){forget();}
                        error=ChatGPT.REAUTH;state("");
                    }
                }
                app.send("coachError","id",id,"error",error);
            }finally{network=null;}
        });
    }
    void cancel(){
        sequence++;
        ChatGPT.Login login=pending;
        if(login!=null)try{login.close();}catch(IOException ignored){}
        ChatGPT api=network;if(api!=null)api.cancel();
    }
    void destroy(){
        closed=true;cancel();worker.shutdownNow();
    }
}
