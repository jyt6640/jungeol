# 중얼

내가 쓴 영어를 다듬고 표현이나 문법을 한국어로 질문하는 Android 앱입니다. 장면 검색에서 한국어로 상황을 입력하면 비슷한 영상 구간을 찾아 다섯 번 따라 말할 수 있습니다.

## 영어 기록 · 1.3.0

1. 앱을 열고 **영어 기록**에 영어를 쓰거나 **영어로 말하기**를 누릅니다. 기기에 자동 저장되며 **내 기록**에서 다시 열 수 있습니다.
2. **AI로 다듬기**를 누릅니다. 원문은 그대로 남고 아래에 교정문과 한국어 설명이 표시됩니다.
3. **궁금한 점**에 “여기서 왜 while을 써?”처럼 질문합니다. 현재 원문과 같은 글에 대한 최근 답변 최대 3개를 참고합니다. 교정 전에 질문해도 됩니다.

기본 코치는 [Google ML Kit Prompt API](https://developers.google.com/ml-kit/genai/prompt/android/get-started)를 통해 휴대폰에서 실행하는 Gemini Nano입니다. PC나 중얼에서의 ChatGPT 로그인은 필요 없습니다. 사용 가능 여부는 휴대폰의 AICore 및 모델 상태에 따라 달라집니다. 다운로드 안내가 뜨면 Wi-Fi에서 승인하고 준비가 끝난 뒤 다시 누르세요. 답변 생성 중에는 앱을 화면에 열어 두세요.

- 기기 AI를 사용할 수 없으면 **ChatGPT에서 직접 이어가기**를 열어 복사 내용을 확인하고 ChatGPT에 붙여넣습니다. 받은 답을 직접 붙여넣어 보관할 수 있습니다. 이미 계정을 연결했다면 **ChatGPT로 전환**으로 직접 요청할 수도 있습니다. 이 경우 원문, 질문과 관련 답변을 OpenAI로 보내고 요금제 사용량을 사용합니다. 자동으로 외부 코치로 전환하지 않습니다.
- 기록과 답변은 이 앱의 기기 저장소에 남습니다. 기록 삭제, 앱 삭제 또는 앱 데이터 초기화 시 복구할 수 없습니다. 음성 입력에는 휴대폰의 음성 인식 서비스가 사용됩니다.

## 선택 사항 · 장면 검색에서 ChatGPT로 대화하기

1. **AI 코치와 대화 → 휴대폰에서 바로 → Continue with ChatGPT**를 선택합니다.
2. 휴대폰 기본 브라우저에서 계정과 워크스페이스를 확인하고 중얼의 요금제 사용을 승인합니다. “중얼로 돌아가세요”가 보이면 브라우저 창을 닫거나 뒤로 가기를 누릅니다.
3. 한국어로 상황을 적고 **ChatGPT로 대화 시작**을 누릅니다. 먼저 대답한 뒤 필요할 때 힌트와 표현을 열어 보세요. 영어로 말하거나 한국어로 추가 질문을 할 수 있습니다.
4. 설정에서 사용량을 관리하거나 로그아웃할 수 있습니다. 다른 계정으로 바꾸려면 로그아웃 후 **다른 계정으로 로그인**을 누르세요.

### 브라우저에서 세션이 만료됐다고 나올 때

1. 만료된 탭을 닫고 중얼로 돌아와 **새 Chrome 세션으로 로그인**을 누르세요. 이전 연결 대기는 취소되고 새 인증 요청이 열립니다. Chrome 136 이상에서 일회성 탭을 지원하면 기존 쿠키와 분리됩니다.
2. 계속 실패하면 **계속 안 될 때 → 1. Chrome에서 ChatGPT 열기**로 먼저 로그인하세요. 중얼로 돌아와 **2. 일반 Chrome에서 중얼 연결**을 누르면 같은 브라우저의 로그인 상태를 사용할 수 있습니다.
3. 과거 탭에서 새로고침하거나 뒤로 가지 마세요. 5분 안에 새 탭에서 승인하세요. 오류를 공유할 때는 주소창, 이메일과 인증 코드를 가려 주세요.

PC와 별도 API 키는 필요 없습니다. 인터넷이 필요하며 지원 계정의 ChatGPT 사용량 또는 크레딧이 차감됩니다. 계정이나 워크스페이스에서 허용하지 않는 경우 다른 방식으로 자동 전환하지 않습니다. 앱 업데이트 페이지 로그인은 별개입니다.

[OpenAI의 로컬 앱 로그인 절차](https://developers.openai.com/siwc/token-sharing-open-source/sign-in)에 따라 기본 브라우저에서 OAuth 인증을 진행합니다. 인증하는 동안에만 휴대폰 내부 127.0.0.1의 임시 포트를 엽니다. 인증 정보는 Android Keystore로 보호한 키로 암호화해 앱 안에 저장합니다. 로그인 정보는 WebView로 전달하지 않습니다. 코칭 요청에는 상황, 관련 장면 제목, 최근 대화 최대 9개와 새 메시지를 담고 OpenAI Responses API로 직접 보냅니다. 앱에서는 영상이나 대화 내용을 GitHub에 올리지 않습니다.

## 선택 사항 · PC에서 바로 연습하기

Python 3.10 이상과 로그인한 Codex CLI 또는 실행 중인 Ollama가 필요합니다.

~~~bash
python3 coach/jungeol.py "면접에서 질문을 다시 해 달라고 말하고 싶어"
python3 coach/jungeol.py --provider ollama --model qwen3:4b
~~~

/hint로 힌트를 확인합니다. /show는 자연스러운 표현과 이유, /new는 새 상황, /q는 종료입니다. 코치는 최근 대화를 참고합니다. 연습 예문은 영상 속 실제 대사와 다를 수 있습니다.

## 선택 사항 · 휴대폰에서 PC 코치 사용하기

1. PC와 휴대폰을 같은 개인 Wi-Fi에 연결합니다.
2. Windows에서는 coach/시작.cmd, macOS와 Linux에서는 bash coach/start.sh를 실행합니다. 휴대폰 연결을 선택한 뒤 AI를 고릅니다.
3. 중얼의 **AI 코치와 대화 → PC 연결** 탭에서 연결 버튼을 누르고 PC 주소와 연결 번호 14자리를 입력합니다.
4. 한국어 상황을 입력한 뒤 영어로 대답하거나 표현 차이를 물어보세요. 장면을 찾지 못한 경우에도 대화할 수 있습니다.

Codex CLI는 대화와 관련 장면 제목을 PC를 통해 OpenAI로 보냅니다. Ollama는 PC에 설치한 로컬 모델을 사용합니다. 영상 검색은 스마트폰에서 처리하며 재생에는 인터넷 연결이 필요합니다.

[PC 코치 설치와 명령어 안내](coach/README.md)

## 빌드

기본 환경은 Linux, JDK 21, Gradle 8.13, Android SDK Platform 35, Build Tools 35.0.0, Python 3.10 이상, Node.js, zip입니다. ANDROID_HOME을 SDK 위치로 설정하세요. 빌드에는 Google Maven과 Maven Central에 연결할 수 있어야 합니다. Gradle 실행 파일은 GRADLE 환경 변수로 지정할 수 있습니다.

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
java -jar ../toolchain/ecj.jar -17 -proc:none -classpath ../toolchain/json.jar -d tests/classes src/app/jungeol/moment/ChatGPT.java tests/PhoneCheck.java
java -cp tests/classes:../toolchain/json.jar app.jungeol.moment.PhoneCheck
bash build.sh
~~~

CATALOG_VERSION=2 python3 prepare.py를 실행하면 여행 표현 4개를 더한 전체 80개 장면의 업데이트 파일도 생성됩니다. 앱을 열 때 마지막 확인 후 6시간이 지났으면 비공개 업데이트 서비스에 새 버전을 요청합니다. APK는 사용자가 설치를 승인합니다. 원본 업데이트 서비스는 소유자 전용입니다. 포크에서는 Updates.java의 BASE를 직접 관리하는 서버로 바꾸고 자체 키를 사용하세요.

## 테스트와 라이선스

- PhoneCheck는 임시 키와 모의 응답으로 로그인 콜백, ID 토큰 검증, 권한 거절, 갱신 및 스트림 중단을 검사합니다. 빌드 후 jungul 폴더에서 jsdom 26을 설치한 환경으로 node tests/phone.cjs를 실행하면 모의 앱 연결로 영어 기록, 교정과 후속 질문, 답변 붙여넣기, 기록 삭제, 기존 대화 화면을 검사합니다. 기기 AI 생성은 지원 기기에서 별도로 확인해야 합니다. 실제 계정 사용 권한은 휴대폰에서 로그인하고 첫 응답을 받아 확인합니다.

- coach/test_coach.py는 Java 클라이언트와 Python 서버 사이의 TLS 연결, 잘못된 인증 정보 거부, 두 차례 대화를 검사합니다. 응답은 테스트용입니다. Ollama에 qwen3:4b를 설치한 경우 --live를 추가해 로컬 모델로 실행할 수 있습니다.
- 모의 플레이어 테스트는 시작, 종료, 반복 동작을 검사합니다. YouTube 재생 가능성은 지역과 기기에 따라 다릅니다. 원본 열기는 지정한 시점부터 시작하며 자동으로 멈추지 않습니다.
- [KoEn E5 Tiny ONNX](https://huggingface.co/exp-models/dragonkue-KoEn-E5-Tiny-ONNX), Apache 2.0. 기기용으로 어휘를 변환합니다.
- [ONNX Runtime](https://onnxruntime.ai/), MIT. 라이선스 고지문은 jungul/assets에 있습니다.
- [YouTube IFrame Player](https://developers.google.com/youtube/iframe_api_reference). 영상 파일은 저장소에 포함하지 않습니다.
