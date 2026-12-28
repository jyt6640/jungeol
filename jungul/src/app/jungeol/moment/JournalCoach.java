package app.jungeol.moment;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.PersistableBundle;
import com.google.mlkit.genai.common.DownloadCallback;
import com.google.mlkit.genai.common.FeatureStatus;
import com.google.mlkit.genai.prompt.GenerateContentRequest;
import com.google.mlkit.genai.prompt.GenerateContentResponse;
import com.google.mlkit.genai.prompt.Generation;
import com.google.mlkit.genai.prompt.TextPart;
import com.google.mlkit.genai.prompt.java.GenerativeModelFutures;
import java.util.concurrent.*;
import org.json.*;

/** The journal stays in app storage. Only an explicit edit or question reaches a model. */
final class JournalCoach {
    private final MainActivity app;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private GenerativeModelFutures model;
    private volatile Future<?> call;
    private volatile int sequence;
    private volatile boolean closed, downloading;

    JournalCoach(MainActivity activity){app=activity;}

    void submit(JSONObject message)throws Exception{
        int id=message.getInt("id");
        String prompt=message.getString("prompt");
        if(prompt.length()>6500||prompt.trim().isEmpty())throw new JSONException("prompt length");
        if("external".equals(message.optString("engine"))){
            handoff(prompt,id);return;
        }
        if(downloading){
            app.send("journalError","id",id,"message","기기 AI를 준비하고 있어요. 완료 후 다시 눌러 주세요.");return;
        }
        int current=++sequence;
        worker.execute(()->run(id,current,prompt,false));
    }

    void requestDownload(){
        if(downloading)return;
        new AlertDialog.Builder(app).setTitle("기기 AI를 준비할까요?")
            .setMessage("Android의 AI 코어에서 Gemini Nano를 내려받아요. 용량이 클 수 있어 Wi-Fi를 권장해요. 완료 후 원래 요청을 다시 눌러 주세요.")
            .setNegativeButton("취소",null).setPositiveButton("다운로드",(d,i)->{
                downloading=true;
                int current=++sequence;
                app.send("journalInstall","message","기기 AI를 준비하고 있어요. 완료되면 다시 시도하세요.");
                worker.execute(()->{try{run(-1,current,"",true);}finally{downloading=false;}});
            }).show();
    }
    private <T> T waitFor(Future<T> task,int current,int seconds)throws Exception{
        call=task;
        if(sequence!=current||closed){task.cancel(true);throw new CancellationException();}
        try{return task.get(seconds,TimeUnit.SECONDS);}
        catch(TimeoutException e){task.cancel(true);throw e;}
        finally{call=null;}
    }
    private void finish(int id,int current,String error,boolean offer){
        if(current!=sequence||closed)return;
        if(id<0)app.send("journalInstall","message",error);
        else app.send("journalError","id",id,"message",error,"install",offer);
    }
    private void run(int id,int current,String prompt,boolean download){
        if(current!=sequence||closed)return;
        try{
            if(model==null)model=GenerativeModelFutures.from(Generation.INSTANCE.getClient());
            int status=waitFor(model.checkStatus(),current,18);
            if(status==FeatureStatus.DOWNLOADABLE&&download){
                waitFor(model.download(new DownloadCallback(){}),current,900);
                status=waitFor(model.checkStatus(),current,18);
            }
            if(status!=FeatureStatus.AVAILABLE){
                if(status==FeatureStatus.DOWNLOADABLE)
                    finish(id,current,"처음 한 번 기기 AI를 내려받아야 해요.",true);
                else if(status==FeatureStatus.DOWNLOADING)
                    finish(id,current,"기기 AI를 내려받고 있어요. 완료 후 다시 시도하세요.",false);
                else finish(id,current,"지금 이 기기에서 Gemini Nano를 사용할 수 없어요. Android와 AICore 업데이트를 확인하거나 ChatGPT로 이어가세요.",false);
                return;
            }
            if(download){finish(id,current,"준비됐어요. 다듬기나 질문을 다시 눌러 주세요.",false);return;}
            GenerateContentRequest.Builder builder=new GenerateContentRequest.Builder(new TextPart(prompt));
            builder.setTemperature(0.2f);
            builder.setMaxOutputTokens(768);
            GenerateContentResponse response=waitFor(model.generateContent(builder.build()),current,85);
            String answer=response.getCandidates().isEmpty()?"":response.getCandidates().get(0).getText();
            if(current!=sequence||closed)return;
            if(answer==null||answer.trim().isEmpty()){
                finish(id,current,"빈 답변을 받았어요. 글이나 질문을 조금 줄여 다시 시도하세요.",false);
                return;
            }
            app.send("journalResult","id",id,"text",answer.trim());
        }catch(TimeoutException e){
            finish(id,current,"기기 AI 준비가 오래 걸려요. 잠시 후 다시 시도하세요.",false);
        }catch(Exception|LinkageError e){
            finish(id,current,"기기 AI가 응답하지 않았어요. 앱을 화면에 열어 둔 상태에서 다시 시도하거나 ChatGPT로 이어가세요.",false);
        }
    }
    private void handoff(String prompt,int id){
        new AlertDialog.Builder(app).setTitle("ChatGPT에서 이어가기")
            .setMessage("아래 내용만 복사하고 ChatGPT를 열어요. 붙여넣어 전송하고 답변을 복사해 중얼에 저장할 수 있어요.\n\n"+prompt)
            .setNegativeButton("취소",(d,i)->app.send("journalDismiss","id",id))
            .setOnCancelListener(d->app.send("journalDismiss","id",id))
            .setPositiveButton("복사하고 열기",(d,i)->{
                ClipData data=ClipData.newPlainText("중얼",prompt);
                PersistableBundle extras=new PersistableBundle();
                extras.putBoolean("android.content.extra.IS_SENSITIVE",true);
                data.getDescription().setExtras(extras);
                app.getSystemService(ClipboardManager.class).setPrimaryClip(data);
                app.send("journalCopied","id",id);
                app.open("https://chatgpt.com/");
            }).show();
    }
    void cancel(){
        sequence++;
        Future<?> f=call;
        if(f!=null)f.cancel(true);
    }
    void close(){
        closed=true;cancel();
        worker.execute(()->{if(model!=null)model.getGenerativeModel().close();});
        worker.shutdown();
    }
}
