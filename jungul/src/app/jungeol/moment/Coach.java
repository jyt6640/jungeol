package app.jungeol.moment;

import android.app.*;
import android.content.*;
import android.text.*;
import android.widget.*;
import java.util.concurrent.*;
import javax.net.ssl.SSLException;
import org.json.*;

final class Coach {
    private final MainActivity app;
    private final SharedPreferences prefs;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile CoachClient client;
    private volatile int generation;

    Coach(MainActivity app){
        this.app=app;prefs=app.getSharedPreferences("coach_device",0);
    }
    void state(){
        app.send("coachState","linked",prefs.contains("token"),"provider",prefs.getString("provider",""),"host",prefs.getString("host",""));
    }
    void disconnect(){
        cancel();prefs.edit().clear().apply();state();
    }
    void cancel(){
        generation++;
        final CoachClient old=client;
        if(old!=null)new Thread(old::cancel).start();
    }
    void destroy(){cancel();worker.shutdownNow();}
    private static String detail(Exception e){
        if(e instanceof CoachClient.Problem)return e.getMessage();
        if(e instanceof SSLException)return "PC 인증서나 연결 번호가 달라요. PC에서 표시한 번호로 다시 연결하세요.";
        if(e instanceof java.net.SocketTimeoutException)return "PC 응답이 늦어요. 코치 실행 상태를 확인해 주세요.";
        return "PC에 연결할 수 없어요. 같은 Wi-Fi와 PC 코치 실행 상태를 확인하세요.";
    }
    void pairDialog(){
        LinearLayout panel=new LinearLayout(app);panel.setOrientation(LinearLayout.VERTICAL);
        int pad=(int)(24*app.getResources().getDisplayMetrics().density);
        panel.setPadding(pad,0,pad,0);
        TextView note=new TextView(app);
        note.setText("같은 Wi-Fi에서 PC의 중얼 코치를 실행하세요. 본인 PC에 표시된 주소와 번호만 입력하세요.");
        panel.addView(note);
        EditText address=new EditText(app),pin=new EditText(app);
        address.setHint("PC 주소  192.168.0.21");address.setSingleLine();address.setText(prefs.getString("host",""));
        address.setKeyListener(android.text.method.DigitsKeyListener.getInstance("0123456789."));
        pin.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pin.setHint("연결 번호 14자리");pin.setFilters(new InputFilter[]{new InputFilter.LengthFilter(14)});
        address.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
        pin.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
        panel.addView(address);panel.addView(pin);
        AlertDialog dlg=new AlertDialog.Builder(app).setTitle("내 PC 연결").setView(panel)
            .setNegativeButton("취소",null).setPositiveButton("연결",null).create();
        dlg.setOnShowListener(v->dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            String host=address.getText().toString(),code=pin.getText().toString();
            if(!CoachClient.local(host)){address.setError("사설 IPv4 주소를 입력하세요.");return;}
            if(code.length()!=14){pin.setError("숫자 14자리를 입력하세요.");return;}
            dlg.dismiss();connect(host,code);
        }));
        dlg.show();
    }
    private void connect(String host,String pin){
        cancel();int key=generation;
        app.send("pairProgress","busy",true);
        worker.execute(()->{
            if(key!=generation)return;
            try{
                client=new CoachClient(host,8765,null,null);
                JSONObject response=client.pair(pin);
                String token=response.getString("token"),fingerprint=response.getString("fingerprint");
                String provider=response.getString("provider");
                if(!token.matches("[a-zA-Z0-9_-]{43}"))throw new IllegalArgumentException();
                app.runOnUiThread(()->{
                    if(key!=generation)return;
                    prefs.edit().putString("host",host).putString("token",token).putString("fingerprint",fingerprint)
                       .putString("provider",provider).apply();
                    state();app.send("pairProgress","busy",false,"connected",true);
                });
            }catch(Exception e){
                if(key==generation)app.send("pairProgress","busy",false,"error",detail(e));
            }finally{client=null;}
        });
    }
    void ask(JSONObject m)throws Exception{
        int id=m.getInt("id");
        if(!prefs.contains("token")){app.send("coachError","id",id,"error","PC를 먼저 연결해 주세요.");return;}
        JSONObject body=new JSONObject().put("provider",prefs.getString("provider","")).put("situation",m.getString("situation"))
           .put("history",m.getJSONArray("history")).put("scene",m.optString("scene",""))
           .put("message",m.optString("message",""));
        final int key=generation;
        worker.execute(()->{
            if(key!=generation)return;
            try{
                client=new CoachClient(prefs.getString("host",""),8765,prefs.getString("fingerprint",null),prefs.getString("token",null));
                JSONObject response=client.ask(body);
                if(key!=generation)return;
                JSONObject result=new JSONObject();
                for(String field:new String[]{"line","feedback","hint","expression","meaning","alternate"})
                    result.put(field,response.getString(field));
                String provider=response.getString("provider");
                if(!provider.equals(prefs.getString("provider",""))){
                    prefs.edit().putString("provider",provider).apply();state();
                }
                app.send("coachAnswer","id",id,"reply",result,"provider",provider);
            }catch(Exception e){
                if(key==generation)app.send("coachError","id",id,"error",detail(e));
            }finally{client=null;}
        });
    }
}
