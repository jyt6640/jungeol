package app.jungeol.moment;

import android.app.*;
import android.content.*;
import android.graphics.Insets;
import android.net.Uri;
import android.os.*;
import android.speech.RecognizerIntent;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

public final class MainActivity extends Activity {
    private static final String SITE = "https://app.jungeol.moment";
    private final ExecutorService computer=Executors.newSingleThreadExecutor();
    private WebView browser;
    private WebMessagePort port;
    private Catalog catalog;
    private Encoder encoder;
    private Updates updates;
    private Coach coach;
    private PhoneCoach phone;
    private JournalCoach journal;
    private boolean ready;

    byte[] asset(String name) throws IOException {
        try(DataInputStream in=new DataInputStream(getAssets().open(name))){
            byte[] bytes=new byte[in.available()];
            in.readFully(bytes);
            return bytes;
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setDecorFitsSystemWindows(false);
        FrameLayout frame=new FrameLayout(this);
        frame.setOnApplyWindowInsetsListener((v,w)->{
            Insets s=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(s.left,s.top,s.right,s.bottom);
            return WindowInsets.CONSUMED;
        });
        browser=new WebView(this);frame.addView(browser);
        setContentView(frame);
        try {
            Catalog stock=new Catalog(getAssets().open("catalog.bin"));
            catalog=stock;
            File saved=new File(getFilesDir(),"catalog.bin");
            if(saved.isFile()){
                try {
                    Catalog fresh=new Catalog(new FileInputStream(saved));
                    if(fresh.version>stock.version)catalog=fresh;
                } catch(Exception ignored){saved.delete();}
            }
            updates=new Updates(this,catalog.version);
            coach=new Coach(this);phone=new PhoneCoach(this);journal=new JournalCoach(this);
            String ui=new String(asset("ui.html"),StandardCharsets.UTF_8)
                .replace("/*VERSION*/1",String.valueOf(catalog.version))
                .replace("/*CATALOG*/[]",catalog.json.replace("<","\\u003c"));
            WebSettings web=browser.getSettings();
            web.setJavaScriptEnabled(true);web.setDomStorageEnabled(true);
            web.setMediaPlaybackRequiresUserGesture(false);
            web.setAllowFileAccess(false);web.setAllowContentAccess(false);
            web.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
            browser.setWebChromeClient(new WebChromeClient());
            browser.setWebViewClient(new WebViewClient() {
                @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                    Uri url=r.getUrl();
                    if(!"https".equals(url.getScheme()))return true;
                    if(!r.isForMainFrame())return false;
                    if(r.hasGesture())open(url.toString());
                    return true;
                }
                @Override public void onPageFinished(WebView v,String url) {
                    if(port!=null)return; // postWebMessage targets the local HTTPS origin only
                    WebMessagePort[] pair=v.createWebMessageChannel();
                    port=pair[0];
                    port.setWebMessageCallback(new WebMessagePort.WebMessageCallback(){
                        @Override public void onMessage(WebMessagePort p,WebMessage m){
                            if(p==port&&m.getData()!=null&&m.getData().length()<24576){
                                try{receive(new JSONObject(m.getData()));}
                                catch(Exception e){notice("다시 한 번 시도해 주세요.");}
                            }
                        }
                    });
                    v.postWebMessage(new WebMessage("jungeol-local",new WebMessagePort[]{pair[1]}),Uri.parse(SITE));
                }
            });
            browser.loadDataWithBaseURL(SITE+"/",ui,"text/html","UTF-8",SITE+"/");
        } catch(Exception e) {
            new AlertDialog.Builder(this).setTitle("앱을 시작할 수 없어요")
                .setMessage("중얼을 다시 설치해 주세요.").setPositiveButton("닫기",(d,i)->finish()).show();
        }
    }

    void open(String url) {
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
        catch(ActivityNotFoundException e){notice("링크를 열 수 있는 앱이 없어요.");}
    }
    void notice(String text) {
        if(!isDestroyed()&&!isFinishing())Toast.makeText(this,text,Toast.LENGTH_LONG).show();
    }
    void send(String kind,Object... items) {
        runOnUiThread(()->{
            if(port==null||isDestroyed()||isFinishing())return;
            try{
                JSONObject obj=new JSONObject().put("kind",kind);
                for(int i=0;i<items.length;i+=2)obj.put((String)items[i],items[i+1]);
                port.postMessage(new WebMessage(obj.toString()));
            }catch(Exception ignored){}
        });
    }

    private void receive(JSONObject m)throws Exception {
        switch(m.getString("kind")){
            case "ready":ready=true;coach.state();phone.state("");updates.onOpen();break;
            case "journal":
                if("direct".equals(m.getString("engine")))phone.ask(m);
                else journal.submit(m);
                break;
            case "journalInstall":journal.requestDownload();break;
            case "journalCancel":
                if("direct".equals(m.optString("engine")))phone.cancel();else journal.cancel();
                break;
            case "phoneLogin":phone.login(m.optBoolean("different",false),m.optString("browser","default"));break;
            case "phoneWeb":phone.openWeb();break;
            case "phoneCancel":phone.cancelLogin();break;
            case "phoneLogout":phone.logout();break;
            case "usage":open("https://chatgpt.com/settings/usage");break;
            case "pair":coach.pairDialog();break;
            case "unpair":coach.disconnect();break;
            case "askCoach":
                if("chatgpt".equals(m.getString("via")))phone.ask(m);
                else if("pc".equals(m.getString("via")))coach.ask(m);
                break;
            case "cancelCoach":
                if("chatgpt".equals(m.optString("via")))phone.cancel();else coach.cancel();
                break;
            case "search":
                int id=m.getInt("id");String q=m.getString("text");
                if(!q.isEmpty()&&q.length()<=180)computer.execute(()->{
                    try{
                        if(encoder==null)encoder=new Encoder(getAssets().open("words.bin"),asset("meaning.onnx"));
                        send("result","id",id,"scores",new JSONArray(catalog.compare(encoder.vector(q))));
                    }catch(Exception|LinkageError error){
                        send("result","id",id,"scores",new JSONArray());
                        send("toast","text","지금은 단어가 비슷한 장면으로 찾아요.");
                    }
                });break;
            case "close":finish();break;
            case "micEn":
            case "mic":
                boolean english="micEn".equals(m.getString("kind"));
                try{
                    startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                       .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                       .putExtra(RecognizerIntent.EXTRA_LANGUAGE,english?"en-US":"ko-KR")
                       .putExtra(RecognizerIntent.EXTRA_PROMPT,english?"영어로 답해 보세요":"한국어로 상황을 말해 보세요"),english?102:100);
                } catch(ActivityNotFoundException e){notice("키보드의 음성 입력을 사용해 주세요.");}
                break;
            case "terms":open("https://www.youtube.com/t/terms");break;
            case "privacy":open("https://policies.google.com/privacy?hl=ko");break;
            case "licenses":licenses();break;
            case "toggle":updates.setEnabled(m.getBoolean("on"));break;
            case "check":updates.check();break;
            case "updateAction":updates.action();break;
            case "source":
            case "chat":
                JSONArray db=new JSONArray(catalog.json);
                for(int i=0;i<db.length();i++){
                    JSONObject s=db.getJSONObject(i);
                    if(!s.getString("id").equals(m.getString("id")))continue;
                    if("source".equals(m.getString("kind"))){
                        open("https://www.youtube.com/watch?v="+s.getString("video")+"&t="+(int)s.getDouble("start")+"s");
                    } else chat(s);
                    break;
                }break;
        }
    }

    private void chat(JSONObject scene)throws JSONException{
        String prompt="영어 회화를 연습하자. 상황은 ‘"+scene.getString("title")+"’야. 내가 말할 차례가 오도록 너부터 영어로 짧게 한마디 해 줘. 정답이나 번역을 먼저 알려주지 말고 한 번에 한 질문씩만 해 줘. 내가 영어로 말하면 더 자연스러운 표현 하나와 이유를 짧게 설명해 주고 상황을 살짝 바꿔서 다시 물어봐 줘. 세 번 대화 후 내가 혼자 말할 수 있도록 복습 질문을 내 줘.";
        new AlertDialog.Builder(this).setTitle("ChatGPT와 상황 연습")
            .setMessage("장면에 맞춘 연습 요청을 클립보드에 복사하고 ChatGPT를 엽니다. 대화창에 붙여넣어 보내세요.\n\n"+prompt)
            .setNegativeButton("취소",null).setPositiveButton("복사하고 열기",(d,i)->{
                getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("중얼 영어 연습",prompt));
                open("https://chatgpt.com/");
            }).show();
    }
    private void licenses()throws IOException{
        TextView text=new TextView(this);text.setPadding(40,20,40,20);text.setTextSize(12);
        text.setText(new String(asset("LICENSE.txt"),StandardCharsets.UTF_8)+"\n\n"+new String(asset("ORT.txt"),StandardCharsets.UTF_8));
        ScrollView contents=new ScrollView(this);contents.addView(text);
        new AlertDialog.Builder(this).setTitle("라이선스").setView(contents).setPositiveButton("닫기",null).show();
    }
    @Override protected void onActivityResult(int req,int rc,Intent data){
        super.onActivityResult(req,rc,data);
        if((req==100||req==102)&&rc==RESULT_OK&&data!=null){
            ArrayList<String> results=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(results!=null&&!results.isEmpty())send(req==102?"voiceEn":"voice","text",results.get(0));
        }
        if(req==101&&updates!=null&&getPackageManager().canRequestPackageInstalls())updates.action();
    }
    @Override public void onBackPressed(){
        if(ready)browser.evaluateJavascript("window.appBack()",null);else finish();
    }
    @Override protected void onPause(){
        if(browser!=null){browser.evaluateJavascript("window.pauseNow && window.pauseNow()",null);browser.onPause();}
        super.onPause();
    }
    @Override protected void onResume(){
        super.onResume();if(browser!=null)browser.onResume();
        if(ready&&updates!=null)updates.onOpen();
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);if(focus&&phone!=null)phone.resume();
    }
    @Override protected void onDestroy(){
        if(port!=null){port.close();port=null;}
        if(updates!=null)updates.close();
        if(coach!=null)coach.destroy();
        if(phone!=null)phone.destroy();
        if(journal!=null)journal.close();
        if(browser!=null){((ViewGroup)browser.getParent()).removeView(browser);browser.destroy();}
        computer.execute(()->{try{if(encoder!=null)encoder.close();}catch(Exception ignored){}});
        computer.shutdown();super.onDestroy();
    }
}
