# sync-insight-tool

싱크인사이트 외부 도구 개발 가이드(v1.0)에 맞춘 도구 저장소입니다. `싱크인사이트_도구개발샘플.zip`의 챗봇 샘플에서 Backend·Core 두 축을 가져와 시작했습니다.

| 항목 | 내용 |
|------|------|
| toolCode | `SAMPLE_CHATBOT_TOOL` ([`tool-manifest.json`](tool-manifest.json)) |
| 기능 | 사용자 메시지 → Backend → Core → 봇 응답 |
| API 명세 | [`API_SPEC.md`](API_SPEC.md) |

## 디렉터리 구조

```text
sync-insight-tool/
├── backend/            # Java 17 · Spring Boot 3.3.10 · Gradle  (:18082)
├── core/               # Python 3.11 · FastAPI · Pydantic v2 · Poetry  (:8010)
├── deploy/             # 서버 배포 스크립트와 systemd 서비스
├── .github/workflows/  # CI/CD
├── API_SPEC.md
└── tool-manifest.json
```

축별 실행 방법: [`backend/README.md`](backend/README.md) · [`core/README.md`](core/README.md)

## 빌드·테스트 (SR 제출 전)

```bash
cd core && poetry install --extras dev && poetry run pytest -q
cd ../backend && ./gradlew clean build
```

## 자동 배포 (GitHub Actions → 오라클 서버)

```mermaid
flowchart LR
  A[push / PR] --> B[backend: ./gradlew clean build]
  A --> C[core: poetry install · pytest · export]
  B --> D{main 브랜치?}
  C --> D
  D -- 예 --> E[SSH로 release.tgz 전송]
  E --> F[deploy.sh: 새 릴리스 설치 · 재시작]
  F --> G{헬스체크<br>Backend → Core}
  G -- 성공 --> H[배포 완료]
  G -- 실패 --> I[직전 릴리스로 롤백 · 워크플로 실패]
```

- 워크플로: [`.github/workflows/ci-cd.yml`](.github/workflows/ci-cd.yml)
  - PR: Backend 빌드·테스트와 Core 테스트만 돈다.
  - `main` push, 수동 실행(Actions → CI/CD → Run workflow): 검증을 통과하면 배포한다.
- 서버: `gradbot-micro-2` (오라클 도쿄, E2.1.Micro 1GB, Ubuntu 24.04)
- 서버 스크립트: [`deploy/deploy.sh`](deploy/deploy.sh)
  - 처음 실행하면 Java 17, uv, Python 3.11, `syncinsight` 서비스 계정, systemd 서비스를 설치한다. 다음부터는 이미 된 단계를 건너뛴다.
  - `/opt/sync-insight/releases/<시각>-<커밋>`에 설치하고 `/opt/sync-insight/current` 링크를 바꾼 뒤 재시작한다. 최근 릴리스 3개만 남긴다.
  - Core venv는 `poetry.lock`에서 뽑은 `requirements.txt`(해시 고정)로 만든다.
  - 헬스체크로 Backend `/api/tools/sample-chatbot/messages`를 호출해서, Core까지 실제로 연결된 응답이 오는지 본다.

### GitHub Secrets

| 이름 | 값 |
|------|------|
| `DEPLOY_HOST` | 서버 공용 IP |
| `DEPLOY_USER` | 배포에 쓰는 SSH 계정 (sudo 필요) |
| `DEPLOY_SSH_KEY` | 배포 전용 개인키 (팀원 개인 키와 별도) |
| `DEPLOY_KNOWN_HOSTS` | 서버 호스트 키 (`ssh-keyscan` 결과가 아니라 미리 확인한 값) |

배포 키는 서버 `authorized_keys`에 `restrict` 옵션(포워딩·pty 금지)으로 등록되어 있다. 키가 유출되면 서버에서 `github-actions@...` 줄을 지우고 새 키로 Secret을 바꾼다.

### 서버에서 확인

```bash
systemctl status sync-insight-backend sync-insight-core
journalctl -u sync-insight-backend -f          # Ctrl+C로 종료
ls -l /opt/sync-insight/current                # 현재 릴리스
```

### 로컬에서 API 호출 (SSH 터널)

두 포트 모두 서버의 `127.0.0.1`에만 열려 있고 인터넷에는 열지 않았다. 내 PC에서 쓰려면 터널을 연다.

```bash
ssh -N -L 18082:127.0.0.1:18082 gradbot2
curl -X POST http://localhost:18082/api/tools/sample-chatbot/messages \
  -H 'Content-Type: application/json' -d '{"message":"안녕하세요"}'
```

### 서버 환경 변수

systemd 서비스에 기본값이 있고(`deploy/*.service`), 바꾸거나 비밀값을 넣을 때는 서버의 `/etc/sync-insight/backend.env`, `/etc/sync-insight/core.env`에 적는다. 저장소에는 실값을 커밋하지 않는다.

| 변수명 | 서버 기본값 |
|--------|------|
| `SERVER_ADDRESS` | `127.0.0.1` |
| `SERVER_PORT` | `18082` |
| `CORE_BASE_URL` | `http://127.0.0.1:8010` |
| `SAMPLE_CHATBOT_CORE_PATH` | `/tools/sample-chatbot/messages` (application.yml 기본값) |
| `JAVA_OPTS` | `-Xms128m -Xmx256m -XX:MaxMetaspaceSize=128m -XX:+UseSerialGC` |

값을 바꾼 뒤에는 `sudo systemctl restart sync-insight-backend`.
