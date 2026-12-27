from pathlib import Path
import os,subprocess,tempfile,threading,sys,unittest
from unittest.mock import patch
import jungeol as j
root=Path(__file__).resolve().parent.parent

def example(obj, provider, model):
    d=j.clean_input(obj)
    assert d["situation"]=="카페에서 라떼를 주문하고 싶어"
    if d["message"]:
        assert d["history"][0]["text"]=="What can I get you?"
    return {"line":"Which size?" if d["message"] else "What can I get you?", "feedback":"단수 명사 앞에 a를 넣어 보세요." if d["message"] else "",
        "expression":"Can I get a latte, please?","meaning":"주문하는 표현이에요.","hint":"음료 이름","alternate":"A latte, please."}

def integration(live=False):
    with tempfile.TemporaryDirectory() as tmp:
        cp=str(root/"toolchain/json.jar")
        java=root/"jungul/src/app/jungeol/moment/CoachClient.java"
        test=root/"jungul/tests/ConnectionCheck.java"
        subprocess.run(["java","-jar",str(root/"toolchain/ecj.jar"),"-17","-proc:none","-classpath",cp,"-d",tmp,str(java),str(test)],check=True)
        with j.CoachServer("127.0.0.1","ollama",os.environ.get("COACH_MODEL","qwen3:4b"),Path(tmp),0) as srv:
            t=threading.Thread(target=srv.serve_forever,daemon=True)
            t.start()
            try:
                with patch.object(j,"generate",j.generate if live else example):
                    subprocess.run(["java","-cp",tmp+os.pathsep+cp,"app.jungeol.moment.ConnectionCheck",str(srv.server_port)],
                        input=(srv.check+srv.pin+"\n").encode(),check=True,timeout=245)
            finally:
                srv.shutdown();t.join()

class TestCoach(unittest.TestCase):
    def test_secure_transport(self):
        integration()
    def test_article_feedback_only_for_single_edit(self):
        self.assertIn("한 잔",j.article_feedback("I'd like espresso","I'd like an espresso."))
        self.assertIn("a pen",j.article_feedback("Do you have pen?","Do you have a pen?"))
        self.assertIsNone(j.article_feedback("I like coffee","Can I get a coffee?"))
        self.assertIsNone(j.article_feedback("왜 a가 들어가?", "A coffee, please."))
    def test_coach_roles_and_language(self):
        data=j.clean_input({"situation":"카페에서 라떼를 주문하고 싶어"})
        fields,_,msgs=j.local_prompt(data)
        self.assertNotIn("feedback",fields)
        self.assertIn("barista",msgs[0]["content"])
        self.assertNotIn("barista",j.roles({"situation":"친구에게 카페에서 만나자고 할래"}))
        self.assertIn("interviewer",j.roles({"situation":"영어 면접에서 질문을 못 들었어"}))
        data.update(message="How much is it?",history=[{"role":"partner","text":"Anything else?"}])
        fields,schema,msgs=j.local_prompt(data)
        self.assertEqual(set(fields),set(j.FIELDS))
        self.assertIn(fields["feedback"],schema["required"])
        self.assertEqual(msgs[-2],{"role":"assistant","content":"Anything else?"})
        self.assertIn(data["message"],msgs[-1]["content"])
        self.assertIn("한국어",msgs[-1]["content"])
    def test_no_shell_or_personal_config(self):
        def run(cmd,**kw):
            self.assertNotIn("&&",cmd)
            self.assertIn("--ephemeral",cmd)
            self.assertIn("--ignore-user-config",cmd)
            self.assertIn("features.shell_tool=false",cmd)
            self.assertIn("read-only",cmd)
            self.assertIn(b"&&",kw["input"])
            self.assertFalse(kw.get("shell"))
            Path(kw["cwd"],"answer.json").write_bytes(j.encode({**dict.fromkeys(j.FIELDS,"answer"),"expression":"I can help."}))
            return subprocess.CompletedProcess(cmd,0,b"",b"")
        with patch.object(j.shutil,"which",return_value="codex"),patch.object(j.subprocess,"run",side_effect=run):
            self.assertEqual("answer",j.generate({"situation":"coffee && tea"},"codex",None)["line"])
    def test_invalid(self):
        for bad in [{},[],{"situation":"x","history":[{"role":"system"}]},{"situation":"x","message":"x"*601}]:
            with self.assertRaises(ValueError):j.clean_input(bad)
        with self.assertRaises(j.CoachError):j.ollama_answer({},'example:cloud')
if __name__=="__main__":
    if "--live" in sys.argv:integration(True)
    else:unittest.main()
