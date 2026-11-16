# sync-insight-tool-backend

싱크인사이트 외부 도구 개발 가이드(v1.0)에 맞춘 도구의 **Backend 축**입니다. Spring Boot API가 요청을 받아 Core에 위임합니다.
`싱크인사이트_도구개발샘플.zip`의 챗봇 샘플 backend에서 시작했습니다.

| 항목 | 내용 |
|------|------|
| toolCode | `SAMPLE_CHATBOT_TOOL` ([`tool-manifest.json`](tool-manifest.json)) |
| 기술 | Java 17 · Spring Boot 3.3.10 · Gradle 8.13 |
| 포트 | 18082 |
| Core 저장소 | [Practical-Project-Lab/sync-insight-tool-core](https://github.com/Practical-Project-Lab/sync-insight-tool-core) (:8010) |
| API 명세 | [`API_SPEC.md`](API_SPEC.md) |
| 병합 위치 | `sync-insight-backend/src/main/java/kr/co/plani/sysncinsight/api/tools/samplechatbot/` |

## 역할

- Frontend → `POST /api/tools/sample-chatbot/messages`
- Core → `POST /tools/sample-chatbot/messages` (WebClient)
- `CommonResponse`로 감싸서 반환
- Core에 연결되지 않으면 안내 fallback 응답

## 로컬 실행

Core(`:8010`)를 먼저 띄운다 ([Core README](https://github.com/Practical-Project-Lab/sync-insight-tool-core#로컬-실행)).

```bash
./gradlew bootRun --console=plain        # Windows: .\gradlew.bat bootRun --console=plain
```

- `80% EXECUTING`은 서버가 실행 중이라는 뜻이다. 종료는 `Ctrl+C`
- 정상 기동 로그: `Sample Chatbot → Core 연동: http://localhost:8010/tools/sample-chatbot/messages`

```bash
curl -X POST http://localhost:18082/api/tools/sample-chatbot/messages \
  -H 'Content-Type: application/json' -d '{"sessionId":null,"message":"서비스 소개해줘"}'
```

```json
{
  "success": true,
  "code": "200",
  "message": "SUCCESS",
  "data": { "sessionId": "sess-...", "reply": "...", "processedAt": "2026-06-08T09:00:00" }
}
```

## 빌드·테스트 (SR 제출 전)

```bash
./gradlew clean build
./gradlew test
```

## 환경 변수

| 변수명 | 설명 | 로컬 기본값 | 서버 값 |
|--------|------|-------------|---------|
| `CORE_BASE_URL` | Backend → Core | `http://localhost:8010` | `http://127.0.0.1:8010` |
| `SAMPLE_CHATBOT_CORE_PATH` | Core 경로 | `/tools/sample-chatbot/messages` | 같음 |
| `SERVER_PORT` | Backend 포트 | `18082` | `18082` |
| `SERVER_ADDRESS` | 바인딩 주소 | 모든 주소 | `127.0.0.1` |
| `JAVA_OPTS` | JVM 옵션 (서버만) | - | `-Xms128m -Xmx256m -XX:MaxMetaspaceSize=128m -XX:+UseSerialGC` |

서버 값은 [`deploy/sync-insight-backend.service`](deploy/sync-insight-backend.service)에 있다. 바꾸거나 비밀값을 넣을 때는 서버의 `/etc/sync-insight/backend.env`에 적고 `sudo systemctl restart sync-insight-backend`. 저장소에는 실값을 커밋하지 않는다.

## 자동 배포 (GitHub Actions → 오라클 서버)

```mermaid
flowchart LR
  A[push / PR] --> B[./gradlew clean build]
  B --> C{release 브랜치?}
  C -- 예 --> D[SSH로 app.jar + deploy/ 전송]
  D --> E[deploy.sh: 새 릴리스 설치 · 재시작]
  E --> F{헬스체크}
  F -- 성공 --> G[배포 완료]
  F -- 실패 --> H[직전 릴리스로 롤백 · 워크플로 실패]
```

- 워크플로: [`.github/workflows/ci-cd.yml`](.github/workflows/ci-cd.yml)
  - PR, `main` push: 빌드·테스트만 돈다.
  - `release` push, `release`에서 수동 실행(Actions → CI/CD → Run workflow → 브랜치 `release`): 통과하면 배포한다. `main`에서 검증한 뒤 `release`로 올리면 배포된다.
- 서버: `gradbot-micro-2` (오라클 도쿄, E2.1.Micro 1GB, Ubuntu 24.04). Core도 같은 서버에 따로 배포된다.
- 서버 스크립트: [`deploy/deploy.sh`](deploy/deploy.sh)
  - 처음 실행하면 2GB 스왑(`/swapfile`), Java 17, `syncinsight` 서비스 계정, systemd 서비스를 설치한다. 다음부터는 이미 된 단계를 건너뛴다.
  - 1GB 서버를 4명이 같이 쓰므로(VS Code Server 하나가 500MB 넘게 쓴다) 스왑이 없으면 배포 중 메모리가 바닥나 SSH가 끊긴다.
  - `/opt/sync-insight/backend/releases/<시각>-<커밋>`에 설치하고 `/opt/sync-insight/backend/current` 링크를 바꾼 뒤 재시작한다. 최근 릴리스 3개만 남긴다.
  - 헬스체크: `/api/tools/sample-chatbot/messages`가 `"success":true`를 돌려줘야 성공이다. Core가 꺼져 있으면 경고만 남긴다.

### GitHub Secrets

| 이름 | 값 |
|------|------|
| `DEPLOY_HOST` | 서버 공용 IP |
| `DEPLOY_USER` | 배포에 쓰는 SSH 계정 (sudo 필요) |
| `DEPLOY_SSH_KEY` | 이 저장소 전용 배포 개인키 (팀원 키, Core 저장소 키와 별도) |
| `DEPLOY_KNOWN_HOSTS` | 서버 호스트 키 (미리 확인한 값) |

배포 키는 서버 `authorized_keys`에 `restrict` 옵션(포워딩·pty 금지)으로 등록되어 있다. 유출되면 서버에서 `github-actions@Practical-Project-Lab/sync-insight-tool-backend` 줄을 지우고 새 키로 Secret을 바꾼다.

### 서버에서 확인

```bash
systemctl status sync-insight-backend
journalctl -u sync-insight-backend -f          # Ctrl+C로 종료
ls -l /opt/sync-insight/backend/current        # 현재 릴리스
```

### 내 PC에서 서버 API 호출 (SSH 터널)

포트는 서버의 `127.0.0.1`에만 열려 있고 인터넷에는 열지 않았다.

```bash
ssh -N -L 18082:127.0.0.1:18082 gradbot2
curl -X POST http://localhost:18082/api/tools/sample-chatbot/messages \
  -H 'Content-Type: application/json' -d '{"message":"안녕하세요"}'
```

## 자주 나는 오류

| 증상 | 해결 |
|------|------|
| `Port 18082 was already in use` | 이미 실행 중. 그대로 쓰거나 기존 프로세스를 끄고 다시 실행 |
| `[Backend] Core(:8010)에 연결되지 않았습니다` | Core를 `:8010`으로 먼저 실행 |
| PowerShell에서 `gradlew.bat` 인식 안 됨 | `.\gradlew.bat`처럼 `.\`를 붙인다 |
