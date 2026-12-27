# 중얼

한국어로 떠오른 한마디를 영어로 연습하는 Android 앱과 PC용 대화 코치입니다. “아침에 눈 뜨기가 너무 어려워”를 입력하면 비슷한 상황의 영어 영상 구간을 찾습니다. 내가 먼저 말한 뒤 표현을 열어 보고 다섯 번 따라 하거나 AI 코치의 질문에 답할 수 있습니다.

## PC에서 바로 연습하기

Python 3.10 이상과 로그인한 Codex CLI 또는 실행 중인 Ollama가 필요합니다.

~~~bash
python3 coach/jungeol.py "면접에서 질문을 다시 해 달라고 말하고 싶어"
python3 coach/jungeol.py --provider ollama --model qwen3:4b
~~~

/hint로 힌트를 확인합니다. /show는 자연스러운 표현과 이유, /new는 새 상황, /q는 종료입니다. 코치는 최근 대화를 참고합니다. 연습 예문은 영상 속 실제 대사와 다를 수 있습니다.

## 휴대폰에서 AI 코치 사용하기

1. PC와 휴대폰을 같은 개인 Wi-Fi에 연결합니다.
2. Windows에서는 coach/시작.cmd, macOS와 Linux에서는 bash coach/start.sh를 실행합니다. 휴대폰 연결을 선택한 뒤 AI를 고릅니다.
3. 중얼의 **AI 코치와 대화 → PC 연결**에서 PC 주소와 연결 번호 14자리를 입력합니다.
4. 한국어 상황을 입력한 뒤 영어로 대답하거나 표현 차이를 물어보세요. 장면을 찾지 못한 경우에도 대화할 수 있습니다.

Codex CLI는 대화와 관련 장면 제목을 PC를 통해 OpenAI로 보냅니다. Ollama는 PC에 설치한 로컬 모델을 사용합니다. 영상 검색은 스마트폰에서 처리하며 재생에는 인터넷 연결이 필요합니다.

[PC 코치 설치와 명령어 안내](coach/README.md)

## 빌드

기본 환경은 Linux, JDK 21, Android SDK Platform 35, Build Tools 35.0.0, Python 3.10 이상, Node.js, zip입니다. ANDROID_HOME을 SDK 위치로 설정하세요.

배포용 키와 비밀번호는 이 저장소에 없습니다. 개인용 빌드는 루트에서 아래와 같이 별도 키를 만듭니다. 기존 키가 있다면 건너뛰세요. 다른 키로 서명한 APK는 기존 배포판을 덮어쓸 수 없습니다.

~~~bash
umask 077
mkdir -p secure
test ! -e secure/pass && openssl rand -hex 32 > secure/pass
keytool -genkeypair -keystore secure/key.jks -storetype PKCS12 -storepass:file secure/pass -keypass:file secure/pass -alias scene -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Jungeol Local"
keytool -exportcert -keystore secure/key.jks -storepass:file secure/pass -alias scene -file secure/key.cer
~~~

아래 명령은 Maven Central과 Hugging Face에서 의존성과 검색 모델을 받아 SHA-256을 검증한 후 기본 장면 76개의 검색 데이터를 생성합니다.

~~~bash
python3 -m venv .venv
source .venv/bin/activate
python3 -m pip install numpy tokenizers==0.22.2 onnxruntime 'cryptography>=42'
python3 setup.py
python3 coach/test_coach.py
cd jungul
python3 prepare.py
python3 tests/add.py
bash tests/run.sh
node tests/check-queries.cjs
node tests/clip.cjs
bash build.sh
~~~

CATALOG_VERSION=2 python3 prepare.py를 실행하면 여행 표현 4개를 더한 전체 80개 장면의 업데이트 파일도 생성됩니다. 앱을 열 때 마지막 확인 후 6시간이 지났으면 비공개 업데이트 서비스에 새 버전을 요청합니다. APK는 사용자가 설치를 승인합니다. 원본 업데이트 서비스는 소유자 전용입니다. 포크에서는 Updates.java의 BASE를 직접 관리하는 서버로 바꾸고 자체 키를 사용하세요.

## 테스트와 라이선스

- coach/test_coach.py는 Java 클라이언트와 Python 서버 사이의 TLS 연결, 잘못된 인증 정보 거부, 두 차례 대화를 검사합니다. 응답은 테스트용입니다. Ollama에 qwen3:4b를 설치한 경우 --live를 추가해 로컬 모델로 실행할 수 있습니다.
- 모의 플레이어 테스트는 시작, 종료, 반복 동작을 검사합니다. YouTube 재생 가능성은 지역과 기기에 따라 다릅니다. 원본 열기는 지정한 시점부터 시작하며 자동으로 멈추지 않습니다.
- [KoEn E5 Tiny ONNX](https://huggingface.co/exp-models/dragonkue-KoEn-E5-Tiny-ONNX), Apache 2.0. 기기용으로 어휘를 변환합니다.
- [ONNX Runtime](https://onnxruntime.ai/), MIT. 라이선스 고지문은 jungul/assets에 있습니다.
- [YouTube IFrame Player](https://developers.google.com/youtube/iframe_api_reference). 영상 파일은 저장소에 포함하지 않습니다.
