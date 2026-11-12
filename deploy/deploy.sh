#!/usr/bin/env bash
# 서버에서 root로 실행한다: sudo bash deploy/deploy.sh <릴리스 디렉터리> [커밋 SHA]
# 릴리스 디렉터리 구성 (GitHub Actions가 만든다):
#   app.jar
#   deploy/{deploy.sh,sync-insight-backend.service}
# 처음 실행하면 서버 준비(Java 17·서비스 계정·systemd)까지 한다. 이후에는 이미 된 단계를 건너뛴다.
# 헬스체크에 실패하면 직전 릴리스로 되돌리고 실패로 끝난다.
set -euo pipefail

STAGE=$(realpath "$1")
RELEASE_SHA=${2:-manual}
BASE=/opt/sync-insight/backend
APP_USER=syncinsight
UNIT=sync-insight-backend.service
KEEP_RELEASES=3

log() { echo "[deploy:backend] $*"; }

setup_server() {
  if ! command -v java >/dev/null || ! command -v curl >/dev/null; then
    log "Java 17 · curl 설치"
    apt-get update -q
    DEBIAN_FRONTEND=noninteractive apt-get install -y -q --no-install-recommends openjdk-17-jre-headless curl ca-certificates
  fi
  # Core 저장소의 deploy.sh도 같은 계정을 쓴다
  id "$APP_USER" >/dev/null 2>&1 || useradd --system --home-dir /opt/sync-insight --shell /usr/sbin/nologin "$APP_USER"
  install -d -m 755 /opt/sync-insight "$BASE" "$BASE/releases"
  install -d -m 750 /etc/sync-insight
  install -m 644 "$STAGE/deploy/$UNIT" /etc/systemd/system/
  systemctl daemon-reload
  systemctl enable "$UNIT" >/dev/null
}

health_check() {
  local deadline=$((SECONDS + 240)) body
  until body=$(curl -fsS -X POST http://127.0.0.1:18082/api/tools/sample-chatbot/messages \
      -H 'Content-Type: application/json' -d '{"message":"배포 헬스체크"}' 2>/dev/null) \
      && grep -q '"success":true' <<<"$body"; do
    ((SECONDS < deadline)) || { log "헬스체크 실패: ${body:-응답 없음}"; return 1; }
    sleep 5
  done
  # Core가 꺼져 있으면 Backend는 "[Backend] ..." 안내 응답을 준다. Backend 배포 자체는 성공으로 본다.
  if grep -q '\[Backend\]' <<<"$body"; then
    log "경고: Backend는 정상이지만 Core(:8010)에 연결되지 않음"
  fi
  log "Backend 정상: $body"
}

switch_to() {
  ln -sfn "$1" "$BASE/current.new" && mv -T "$BASE/current.new" "$BASE/current"
  systemctl restart "$UNIT"
}

setup_server

RELEASE=$BASE/releases/$(date +%Y%m%d%H%M%S)-$RELEASE_SHA
log "릴리스 $RELEASE 준비"
install -d -m 755 "$RELEASE"
install -m 644 "$STAGE/app.jar" "$RELEASE/app.jar"

PREVIOUS=$(readlink -f "$BASE/current" 2>/dev/null || true)
switch_to "$RELEASE"

if ! health_check; then
  journalctl -u "$UNIT" -n 80 --no-pager || true
  if [[ -n "$PREVIOUS" && -d "$PREVIOUS" ]]; then
    log "직전 릴리스로 되돌림: $PREVIOUS"
    switch_to "$PREVIOUS"
  fi
  rm -rf "$RELEASE"
  exit 1
fi

# 현재 릴리스를 포함해 최근 KEEP_RELEASES개만 남긴다
ls -1dt "$BASE"/releases/*/ | tail -n +$((KEEP_RELEASES + 1)) | while read -r old; do
  [[ "$(realpath "$old")" == "$(readlink -f "$BASE/current")" ]] || rm -rf "$old"
done
log "배포 완료: $(readlink -f "$BASE/current")"
