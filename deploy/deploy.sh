#!/usr/bin/env bash
# 서버에서 root로 실행한다: sudo bash deploy/deploy.sh <릴리스 디렉터리> [커밋 SHA]
# 릴리스 디렉터리 구성 (GitHub Actions가 만든다):
#   backend/app.jar
#   core/{app/,pyproject.toml,poetry.lock,requirements.txt}
#   deploy/{deploy.sh,*.service}
# 처음 실행하면 서버 준비(Java·uv·Python 3.11·서비스 계정·systemd)까지 한다. 이후에는 이미 된 단계를 건너뛴다.
# 헬스체크에 실패하면 직전 릴리스로 되돌리고 실패로 끝난다.
set -euo pipefail

STAGE=$(realpath "$1")
RELEASE_SHA=${2:-manual}
BASE=/opt/sync-insight
APP_USER=syncinsight
KEEP_RELEASES=3
PYTHON_VERSION=3.11
export UV_PYTHON_INSTALL_DIR=$BASE/python
export UV_CACHE_DIR=/var/cache/sync-insight/uv

log() { echo "[deploy] $*"; }

setup_server() {
  if ! command -v java >/dev/null || ! command -v curl >/dev/null; then
    log "Java 17 · curl 설치"
    apt-get update -q
    DEBIAN_FRONTEND=noninteractive apt-get install -y -q --no-install-recommends openjdk-17-jre-headless curl ca-certificates
  fi
  if ! command -v uv >/dev/null; then
    log "uv 설치"
    curl -LsSf https://astral.sh/uv/install.sh | env UV_INSTALL_DIR=/usr/local/bin UV_NO_MODIFY_PATH=1 sh
  fi
  id "$APP_USER" >/dev/null 2>&1 || useradd --system --home-dir "$BASE" --shell /usr/sbin/nologin "$APP_USER"
  install -d -m 755 "$BASE" "$BASE/releases" "$UV_PYTHON_INSTALL_DIR" "$UV_CACHE_DIR"
  install -d -m 750 /etc/sync-insight
  # Ubuntu 24.04 기본 python3는 3.12라서 가이드 기준(3.11.x)을 uv로 따로 둔다
  uv python install "$PYTHON_VERSION"
  install -m 644 "$STAGE"/deploy/sync-insight-core.service "$STAGE"/deploy/sync-insight-backend.service /etc/systemd/system/
  systemctl daemon-reload
  systemctl enable sync-insight-core.service sync-insight-backend.service >/dev/null
}

health_check() {
  local deadline=$((SECONDS + 240)) body
  until curl -fsS -o /dev/null http://127.0.0.1:8010/openapi.json; do
    ((SECONDS < deadline)) || { log "Core 응답 없음"; return 1; }
    sleep 3
  done
  log "Core 정상"
  # Backend → Core 전체 경로를 확인한다. Core 연결 실패 시 Backend는 "[Backend] ..." fallback을 돌려준다
  until body=$(curl -fsS -X POST http://127.0.0.1:18082/api/tools/sample-chatbot/messages \
      -H 'Content-Type: application/json' -d '{"message":"배포 헬스체크"}' 2>/dev/null) \
      && grep -q '"success":true' <<<"$body" && ! grep -q '\[Backend\]' <<<"$body"; do
    ((SECONDS < deadline)) || { log "Backend 헬스체크 실패: ${body:-응답 없음}"; return 1; }
    sleep 5
  done
  log "Backend → Core 정상: $body"
}

restart_services() {
  systemctl restart sync-insight-core.service
  systemctl restart sync-insight-backend.service
}

setup_server

RELEASE=$BASE/releases/$(date +%Y%m%d%H%M%S)-$RELEASE_SHA
log "릴리스 $RELEASE 준비"
install -d -m 755 "$RELEASE"
cp -a "$STAGE"/backend "$STAGE"/core "$RELEASE"/
uv venv --quiet --python "$PYTHON_VERSION" "$RELEASE/core/.venv"
uv pip install --quiet --python "$RELEASE/core/.venv/bin/python" -r "$RELEASE/core/requirements.txt"
chown -R root:root "$RELEASE"

PREVIOUS=$(readlink -f "$BASE/current" 2>/dev/null || true)
ln -sfn "$RELEASE" "$BASE/current.new" && mv -T "$BASE/current.new" "$BASE/current"
restart_services

if ! health_check; then
  journalctl -u sync-insight-core -u sync-insight-backend -n 60 --no-pager || true
  if [[ -n "$PREVIOUS" && -d "$PREVIOUS" ]]; then
    log "직전 릴리스로 되돌림: $PREVIOUS"
    ln -sfn "$PREVIOUS" "$BASE/current.new" && mv -T "$BASE/current.new" "$BASE/current"
    restart_services
  fi
  rm -rf "$RELEASE"
  exit 1
fi

# 현재 릴리스를 포함해 최근 KEEP_RELEASES개만 남긴다
ls -1dt "$BASE"/releases/*/ | tail -n +$((KEEP_RELEASES + 1)) | while read -r old; do
  [[ "$(realpath "$old")" == "$(readlink -f "$BASE/current")" ]] || rm -rf "$old"
done
log "배포 완료: $(readlink -f "$BASE/current")"
