package app.jungeol.moment;
import org.json.*;
import javax.net.ssl.SSLException;

public class ConnectionCheck {
    public static void main(String[] args)throws Exception{
        int port=Integer.parseInt(args[0]);
        String code=new java.io.BufferedReader(new java.io.InputStreamReader(System.in)).readLine();
        String ip="127.0.0.1";
        for(String wrong:new String[]{"8.8.8.8","example.com","192.168.0.2/path","127.0.0.2","192.168.0.999"})
            if(CoachClient.local(wrong))throw new AssertionError(wrong);
        try{
            new CoachClient(ip,port,null,null).pair((code.startsWith("0")?"1":"0")+code.substring(1));
            throw new AssertionError("wrong PC accepted");
        }catch(SSLException expected){}
        JSONObject paired=new CoachClient(ip,port,null,null).pair(code);
        try{
            new CoachClient(ip,port,null,null).pair(code);
            throw new AssertionError("reused PIN");
        }catch(CoachClient.Problem expected){}
        String digest=paired.getString("fingerprint"),token=paired.getString("token");
        CoachClient api=new CoachClient(ip,port,digest,token);
        if(!api.status().getString("provider").equals("ollama"))throw new AssertionError("wrong provider");
        try{
            new CoachClient(ip,port,digest,(token.startsWith("a")?"b":"a")+token.substring(1)).status();
            throw new AssertionError("bad token accepted");
        }catch(CoachClient.Problem expected){}
        JSONObject body=new JSONObject().put("situation","카페에서 라떼를 주문하고 싶어").put("message","")
            .put("scene","카페").put("provider","codex").put("history",new JSONArray());
        try{api.ask(body);throw new AssertionError("provider switch");}catch(CoachClient.Problem expected){}
        body.put("provider","ollama");
        JSONObject answer=api.ask(body);
        System.out.println("AI: "+answer.getString("line"));
        body.put("history",new JSONArray().put(new JSONObject().put("role","partner").put("text",answer.getString("line"))));
        body.put("message","Can I get latte please?");
        JSONObject reply=api.ask(body);
        if(reply.getString("feedback").isEmpty()||reply.getString("line").isEmpty())throw new AssertionError();
        System.out.println("Feedback: "+reply.getString("feedback"));
        System.out.println("Expression: "+reply.getString("expression"));
        System.out.println("Next: "+reply.getString("line"));
        System.out.println("PASS TLS, pairing, rejected invalid credentials, enforced provider, two turns");
    }
}
