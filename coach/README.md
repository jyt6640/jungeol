# 중얼 PC 코치 1.1

휴대폰과 PC를 같은 개인 Wi-Fi에 연결하세요. PC에 Python 3.10 이상과 사용하려는 AI를 설치합니다. 터미널에서만 연습할 때는 휴대폰이 필요 없습니다.

## 시작하기

1. Windows에서는 압축을 풀고 시작.cmd를 실행하세요. macOS나 Linux에서는 이 폴더의 터미널에서 bash start.sh를 실행하세요.
2. 휴대폰 연결은 1번, 터미널에서 바로 대화하려면 2번을 고르세요.
3. Codex CLI 또는 Ollama를 선택하세요. 휴대폰 연결을 처음 실행하면 사용자 홈의 .jungeol/venv에 cryptography를 설치합니다.
4. 휴대폰에서 중얼 → AI 코치와 대화 → PC 연결을 누르세요. PC에 표시되는 주소와 숫자 14자리를 공백 없이 입력하세요. 번호는 10분 동안 한 번만 쓸 수 있습니다. PC 창은 연습 중에 열어 두세요.
5. 상황을 한국어로 적고 대화를 시작하세요. 영어로 말해 보거나 답변란에 “이때 would가 더 자연스러워?”처럼 질문해도 됩니다. 힌트를 누르고 내 답을 먼저 떠올린 뒤 표현을 확인하세요.

## AI 선택

- Codex CLI는 PC에 설치된 Codex를 호출합니다. Node.js가 있다면 터미널에서 npm install -g @openai/codex 를 실행한 다음 codex login 으로 로그인하세요. 연습 문장, 관련 장면 제목, 최근 대화가 OpenAI로 전송되고 계정의 사용량이 소모됩니다. 앱에 비밀번호나 API 키를 붙여넣지 마세요. https://developers.openai.com/codex/cli/
- Ollama는 PC에서 실행한 로컬 모델에 요청합니다. https://ollama.com/download 에서 설치하고 Ollama를 실행하세요. 기본 모델 qwen3:4b는 처음에 수 GB를 다운로드합니다. 한 번 받아 두면 오프라인에서도 대화할 수 있어요. 모델에 따라 답변 품질과 속도가 달라집니다. 영상 재생은 별도로 인터넷이 필요합니다.

## 명령어로 실행하기

터미널 창에서 다음 중 하나를 실행하세요. Windows에서 python3 대신 py -3를 사용할 수 있습니다.

~~~bash
python3 jungeol.py "친구한테 약속을 내일로 미루자고 말하고 싶어"
python3 jungeol.py --once "회의에서 방금 질문을 못 들었어"
python3 jungeol.py --provider ollama --model qwen3:4b
python3 jungeol.py --serve
python3 jungeol.py --serve --provider ollama --model qwen3:4b
~~~

- /hint 로 힌트, /show 로 연습 표현과 설명, /new 로 다른 상황, /q 로 종료를 선택합니다.
- PC 주소가 잘못 잡히면 --host 뒤에 PC의 개인 Wi-Fi IPv4 주소를 지정하세요. 직접 --serve 명령을 쓸 때는 해당 Python 환경에 cryptography 42 이상을 설치해야 합니다.
- 휴대폰 연결에는 PC의 로컬 TCP 8765 포트를 사용합니다. 관리하는 개인 네트워크에서만 사용하고 공유기 포트를 외부에 열지 마세요. 사내 또는 게스트 Wi-Fi는 기기 간 연결이 차단될 수 있습니다. IP가 바뀌거나 AI 모드를 변경하면 다시 연결하세요.
- 연결 정보는 사용자 홈의 .jungeol과 휴대폰 앱 전용 저장소에 남습니다. 새 기기를 연결하면 이전 기기의 연결이 무효화됩니다. 서버를 종료하려면 Ctrl+C를 누르세요. 대화는 중얼 서버에서 파일로 저장하지 않습니다. AI 제공자와 기기 음성 인식 서비스의 데이터 처리 여부는 각각의 설정을 따릅니다.
