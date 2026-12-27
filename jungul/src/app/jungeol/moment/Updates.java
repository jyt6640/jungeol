package app.jungeol.moment;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.*;
import java.util.Arrays;
import java.util.concurrent.*;

final class Updates {
    private static final String BASE="https://jungeol-android-r8p5.jyt6640.chatgpt.site";
    private static final long INTERVAL=6*60*60*1000L;
    private static final int FLAGS=PackageManager.GET_SIGNING_CERTIFICATES;
    private final MainActivity app;
    private final SharedPreferences prefs;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final int current;
    private int staged;
    private boolean running=false;
    private String message="",button="";
    private Dialog login;
    private static class LoginRequired extends IOException {private static final long serialVersionUID=1L;}

    Updates(MainActivity a,int version){
        app=a;current=staged=version;prefs=a.getSharedPreferences("updater",0);
    }
    private boolean enabled(){return prefs.getBoolean("auto",true);}
    void setEnabled(boolean on){
        prefs.edit().putBoolean("auto",on).apply();
        if(on)check();else status("자동 확인이 꺼졌어요. ‘지금 확인’으로 직접 확인할 수 있어요.",button);
    }
    private void status(String info,String action){
        message=info;button=action;
        app.send("update","text",info,"action",action,"auto",enabled());
    }
    void onOpen(){
        long age=System.currentTimeMillis()-prefs.getLong("last",0);
        if(enabled()&&(!running&&(age>=INTERVAL||age<0||prefs.getBoolean("pending",false)&&message.isEmpty())))check();
        else if(message.isEmpty()){
            if(!enabled())status("자동 확인이 꺼져 있어요.","");
            else if(prefs.getBoolean("login",false))status("비공개 업데이트를 받으려면 로그인해 주세요.","로그인");
            else status("최근 6시간 안에 확인했습니다.","");
        }else status(message,button);
    }
    void check(){
        if(running){status(message,button);return;}
        running=true;status("앱과 장면 목록을 확인 중이에요.","");
        String cookie=CookieManager.getInstance().getCookie(BASE+"/latest.json");
        io.execute(()->{
            try{
                PackageInfo installed=app.getPackageManager().getPackageInfo(app.getPackageName(),FLAGS);
                byte[] identity=installed.signingInfo.getApkContentsSigners()[0].toByteArray();
                ByteArrayOutputStream raw=new ByteArrayOutputStream();
                fetch("latest.json",cookie,raw,32768);
                SignedRelease rel=new SignedRelease(raw.toByteArray(),identity);
                if(rel.catalog>staged){
                    File tmp=new File(app.getFilesDir(),"catalog.tmp");
                    try(FileOutputStream out=new FileOutputStream(tmp)){fetch("catalog.bin",cookie,out,30000000);}
                    SignedRelease.validate(tmp,rel.catalogHash);
                    Catalog next=new Catalog(new FileInputStream(tmp));
                    if(next.version!=rel.catalog||next.count==0)throw new SecurityException();
                    Files.move(tmp.toPath(),new File(app.getFilesDir(),"catalog.bin").toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
                    staged=next.version;
                }
                boolean hasApk=rel.code>installed.getLongVersionCode();
                if(hasApk){
                    if(rel.parts<1)throw new IOException();
                    File target=ReleaseProvider.file(app);
                    boolean cached=false;
                    if(target.isFile()){
                        try{SignedRelease.validate(target,rel.apkHash);cached=true;}catch(Exception bad){target.delete();}
                    }
                    if(!cached){
                        app.runOnUiThread(()->status("새 버전을 내려받고 있어요.",""));
                        File tmp=new File(app.getCacheDir(),"download.tmp");
                        try(FileOutputStream out=new FileOutputStream(tmp)){
                            for(int i=0;i<rel.parts;i++)fetch("apk-"+i+".bin",cookie,out,16000000);
                        }
                        SignedRelease.validate(tmp,rel.apkHash);
                        Files.move(tmp.toPath(),target.toPath(),StandardCopyOption.REPLACE_EXISTING);
                    }
                    PackageInfo candidate=app.getPackageManager().getPackageArchiveInfo(target.getPath(),FLAGS);
                    if(candidate==null||!app.getPackageName().equals(candidate.packageName)||candidate.getLongVersionCode()!=rel.code||
                       !Arrays.equals(identity,candidate.signingInfo.getApkContentsSigners()[0].toByteArray())){
                        target.delete();throw new SecurityException();
                    }
                }else ReleaseProvider.file(app).delete();
                prefs.edit().putLong("last",System.currentTimeMillis()).putBoolean("login",false)
                    .putBoolean("pending",hasApk).apply();
                finish(hasApk?"새 버전을 받았어요. 설치를 승인하면 업데이트됩니다.":staged>current?"새 장면 목록을 받았어요. 앱을 다시 열면 적용됩니다.":"앱과 장면 목록이 최신입니다.",
                    hasApk?"설치하기":staged>current?"다시 열기":"",hasApk||staged>current);
            } catch(LoginRequired e){
                prefs.edit().putBoolean("login",true).putLong("last",System.currentTimeMillis()).apply();
                finish("업데이트는 비공개예요. 본인 ChatGPT 계정으로 로그인하면 자동으로 확인합니다.","로그인",false);
            } catch(SecurityException ex){finish("업데이트를 검증하지 못해 기존 버전을 유지합니다.","",false);}
            catch(Exception ex){finish("업데이트를 확인하지 못했어요. 연결을 확인하고 다시 시도해 주세요.","",false);}
        });
    }
    private void finish(String text,String action,boolean notify){
        app.runOnUiThread(()->{
            if(app.isDestroyed()||app.isFinishing())return;
            running=false;status(text,action);
            if(notify)app.notice("중얼 설정에서 "+action+"를 눌러 주세요.");
        });
    }
    private static void fetch(String name,String cookie,OutputStream out,int limit)throws IOException{
        HttpURLConnection c=(HttpURLConnection)new URL(BASE+"/"+name).openConnection();
        try{
            c.setInstanceFollowRedirects(false);c.setUseCaches(false);
            c.setConnectTimeout(10000);c.setReadTimeout(20000);
            c.setRequestProperty("Cache-Control","no-cache");
            if(cookie!=null&&!cookie.isEmpty())c.setRequestProperty("Cookie",cookie);
            int code=c.getResponseCode();
            if(code==401||code==403||(code>=300&&code<400)||String.valueOf(c.getContentType()).startsWith("text/html"))throw new LoginRequired();
            if(code!=200||c.getContentLengthLong()>limit)throw new IOException();
            try(InputStream in=c.getInputStream()){
                byte[] buf=new byte[32768];int n;
                while((n=in.read(buf))!=-1){
                    if((limit-=n)<0||Thread.currentThread().isInterrupted())throw new IOException();
                    out.write(buf,0,n);
                }
            }
        }finally{c.disconnect();}
    }
    void action(){
        if(running)return;
        try{
            if("로그인".equals(button))signIn();
            if("다시 열기".equals(button))app.recreate();
            if("설치하기".equals(button)){
                if(!ReleaseProvider.file(app).isFile()){check();return;}
                if(!app.getPackageManager().canRequestPackageInstalls()){
                    app.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:"+app.getPackageName())),101);return;
                }
                app.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(ReleaseProvider.URI,ReleaseProvider.MIME)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
            }
        }catch(Exception ex){app.notice("업데이트 화면을 열 수 없어요. 설치 권한을 확인해 주세요.");}
    }
    private void signIn(){
        if(login!=null)return;
        Dialog dlg=new Dialog(app,android.R.style.Theme_Material_Light_NoActionBar);
        login=dlg;
        LinearLayout layout=new LinearLayout(app);layout.setOrientation(LinearLayout.VERTICAL);
        TextView origin=new TextView(app);origin.setPadding(32,16,32,16);origin.setText(BASE);
        layout.addView(origin);
        WebView w=new WebView(app);
        w.getSettings().setAllowFileAccess(false);w.getSettings().setAllowContentAccess(false);
        w.getSettings().setJavaScriptEnabled(true);w.getSettings().setDomStorageEnabled(true);
        layout.addView(w,new LinearLayout.LayoutParams(-1,0,1));
        Button close=new Button(app);close.setText("닫고 업데이트 다시 확인");
        close.setOnClickListener(v->dlg.dismiss());layout.addView(close);
        w.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){
                return !"https".equals(req.getUrl().getScheme());
            }
            @Override public void onPageStarted(WebView view,String url,android.graphics.Bitmap b){
                origin.setText("https://"+Uri.parse(url).getHost());
            }
            @Override public void onPageFinished(WebView view,String url){
                if((BASE+"/").equals(url)&&"중얼 업데이트".equals(view.getTitle()))dlg.dismiss();
            }
        });
        dlg.setContentView(layout);dlg.setOnDismissListener(d->{
            layout.removeView(w);w.destroy();login=null;
            if(!app.isDestroyed()&&!app.isFinishing()){
                CookieManager.getInstance().flush();check();
            }
        });dlg.show();w.loadUrl(BASE+"/");
    }
    void close(){if(login!=null)login.dismiss();io.shutdownNow();}
}
