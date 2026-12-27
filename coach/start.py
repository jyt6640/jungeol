"""Minimal interactive launcher, also used by 시작.cmd and start.sh."""
import os
import shutil
import subprocess
import sys
from pathlib import Path

def run(*command):
    subprocess.run(command,check=True)

def start():
    if sys.version_info < (3,10):
        raise SystemExit("Python 3.10 이상이 필요합니다.")
    print("\n중얼  |  영어로 한마디\n")
    phone=input("1. 휴대폰 연결   2. 여기서 대화하기   [1] > ").strip()!="2"
    offline=input("1. Codex CLI (OpenAI에 전송)   2. Ollama (PC에서 처리)   [1] > ").strip()=="2"
    engine="ollama" if offline else "codex"
    binary=shutil.which(engine)
    if not binary:
        raise SystemExit("PC에 Ollama를 설치해 주세요. https://ollama.com/download" if offline else
                         "Codex CLI가 필요합니다. Node.js 설치 후 npm install -g @openai/codex 및 codex login을 실행하세요.")
    model=""
    if offline:
        model=input("로컬 모델 이름   [qwen3:4b] > ").strip() or "qwen3:4b"
        if model.startswith("-") or any(x in model.lower() for x in ("cloud", " ", "&", "|", ";", ">", "<", "^", "%")):
            raise SystemExit("로컬 모델 이름을 다시 확인하세요.")
        status=subprocess.run([binary,"show",model],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
        if status.returncode:
            if input("로컬 모델을 받으시겠어요? 모델에 따라 수 GB를 사용할 수 있어요. [y/N] > ").lower()!="y":
                return
            run(binary,"pull",model)
    elif subprocess.run([binary,"login","status"]).returncode:
        print("PC에서 Codex에 로그인한 뒤 다시 시작하세요.")
        run(binary,"login")
    python=sys.executable
    flags=["--provider",engine]
    if model:
        flags.extend(["--model",model])
    if phone:
        env=Path.home()/".jungeol"/"venv"
        python=str(env/("Scripts/python.exe" if os.name=="nt" else "bin/python"))
        if not Path(python).exists():
            run(sys.executable,"-m","venv",str(env))
        if subprocess.run([python,"-c","import cryptography; assert int(cryptography.__version__.split('.')[0])>=42"],stderr=subprocess.DEVNULL).returncode:
            print("처음 한 번 PC와 휴대폰 연결에 필요한 패키지를 설치합니다.")
            run(python,"-m","pip","install","cryptography>=42")
        flags.append("--serve")
    run(python,str(Path(__file__).resolve().with_name("jungeol.py")),*flags)

if __name__=="__main__":
    try:
        start()
    except KeyboardInterrupt:
        pass
    except subprocess.CalledProcessError:
        print("위의 안내를 확인하고 다시 시작해 주세요.")
        sys.exit(1)
