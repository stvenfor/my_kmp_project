#!/usr/bin/env bash
# 上传 Android APK 到蒲公英（Pgyer），输出安装地址与二维码地址。
#
# Usage:
#   ./scripts/upload-pgyer.sh [--apk FILE] [--build] [--env dev|test|staging|prod]
#                             [--desc "更新说明"] [--install-type 1|2|3|4]
#                             [--password 密码] [--channel SHORTCUT]
#
# 环境变量：
#   PGYER_API_KEY           必填，蒲公英 API Key（CI 从 Secrets 注入）
#   PGYER_API_HOST          可选，默认 https://www.pgyer.com
#   PGYER_INSTALL_TYPE      安装方式 1公开 2密码 3邀请 4实名（默认 1）
#   PGYER_PASSWORD          安装密码（--install-type 2 时必填）
#   PGYER_CHANNEL_SHORTCUT  渠道短链标识（可选）
#   PGYER_DESC              更新说明（等价 --desc）
#
# 产物：dist/pgyer-result.json（蒲公英返回的关键字段）
# 退出码：0 成功；1 构建/上传失败；2 参数或密钥缺失。
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

API_HOST="${PGYER_API_HOST:-https://www.pgyer.com}"
APK=""
DO_BUILD=0
ENV_NAME="dev"
DESC="${PGYER_DESC:-}"
INSTALL_TYPE="${PGYER_INSTALL_TYPE:-1}"
PASSWORD="${PGYER_PASSWORD:-}"
CHANNEL="${PGYER_CHANNEL_SHORTCUT:-}"
HOST_URL=""

usage() {
  awk 'NR==1{next} /^#/{sub(/^# ?/,""); print; next} {exit}' "$0"
  exit 0
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --apk) APK="${2:-}"; shift 2 ;;
    --build) DO_BUILD=1; shift ;;
    --env) ENV_NAME="${2:-}"; shift 2 ;;
    --desc) DESC="${2:-}"; shift 2 ;;
    --install-type) INSTALL_TYPE="${2:-}"; shift 2 ;;
    --password) PASSWORD="${2:-}"; shift 2 ;;
    --channel) CHANNEL="${2:-}"; shift 2 ;;
    --api-host) HOST_URL="${2:-}"; shift 2 ;;
    -h|--help) usage ;;
    *) echo "Unknown option: $1" >&2; exit 2 ;;
  esac
done

case "$ENV_NAME" in
  dev|test|staging|prod) ;;
  *) echo "Error: --env must be dev|test|staging|prod" >&2; exit 2 ;;
esac
case "$INSTALL_TYPE" in
  1|2|3|4) ;;
  *) echo "Error: --install-type must be 1|2|3|4" >&2; exit 2 ;;
esac

if [[ -n "$HOST_URL" ]]; then
  API_HOST="$HOST_URL"
fi

if [[ -z "${PGYER_API_KEY:-}" ]]; then
  cat >&2 <<'MSG'
Error: PGYER_API_KEY is not set.
  CI: 在仓库 Secrets 中新增 PGYER_API_KEY（蒲公英 → 账号设置 → API 信息）。
  本机: export PGYER_API_KEY=xxxx 后再执行。
MSG
  exit 2
fi

if ! command -v python3 >/dev/null 2>&1; then
  echo "Error: python3 is required to parse the Pgyer response." >&2
  exit 2
fi

# ------------------------------------------------------------------ build
if (( DO_BUILD == 1 )); then
  echo "==> assembleDebug (env=$ENV_NAME)"
  JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home 2>/dev/null || true)}"
  export JAVA_HOME
  ./gradlew :composeApp:assembleDebug -PandroidOnly=true "-Papp.env=$ENV_NAME" --console=plain
fi

if [[ -z "$APK" ]]; then
  shopt -s nullglob
  CANDIDATES=(composeApp/build/outputs/apk/debug/*.apk)
  shopt -u nullglob
  if (( ${#CANDIDATES[@]} == 0 )); then
    echo "Error: no debug APK found. Run with --build or pass --apk <file>." >&2
    exit 1
  fi
  # 取最新产物（Gradle 可能同时留 unaligned 包）
  APK="$(ls -t "${CANDIDATES[@]}" | head -1)"
fi

if [[ ! -f "$APK" ]]; then
  echo "Error: APK not found: $APK" >&2
  exit 1
fi

echo "==> Uploading $(basename "$APK") ($(du -h "$APK" | cut -f1)) to $API_HOST"

# ------------------------------------------------------------------ upload
DIST="$ROOT/dist"
mkdir -p "$DIST"
RESP="$DIST/pgyer-response.json"
RESULT="$DIST/pgyer-result.json"

CURL_ARGS=(
  -sS --max-time 600
  -F "_api_key=${PGYER_API_KEY}"
  -F "buildType=android"
  -F "file=@${APK}"
  -F "buildInstallType=${INSTALL_TYPE}"
)
[[ -n "$DESC" ]] && CURL_ARGS+=(-F "buildUpdateDescription=${DESC}")
[[ -n "$PASSWORD" ]] && CURL_ARGS+=(-F "buildPassword=${PASSWORD}")
[[ -n "$CHANNEL" ]] && CURL_ARGS+=(-F "buildChannelShortcut=${CHANNEL}")

if ! curl "${CURL_ARGS[@]}" "${API_HOST}/apiv2/app/upload" -o "$RESP"; then
  echo "Error: Pgyer upload request failed (network or HTTP error)." >&2
  exit 1
fi

python3 - "$RESP" "$RESULT" <<'PY'
import json
import sys

raw = open(sys.argv[1], encoding="utf-8").read()
try:
    payload = json.loads(raw)
except json.JSONDecodeError:
    print("Error: Pgyer returned a non-JSON response:", file=sys.stderr)
    print(raw[:800], file=sys.stderr)
    sys.exit(1)

code = payload.get("code")
if code != 0:
    print(f"Error: Pgyer API code={code} message={payload.get('message')}", file=sys.stderr)
    sys.exit(1)

data = payload.get("data") or {}
keys = (
    "buildKey", "buildName", "buildVersion", "buildVersionNo", "buildBuildVersion",
    "buildShortcutUrl", "buildQRCodeURL", "buildIcon", "buildCreated",
)
result = {k: data.get(k) for k in keys}
with open(sys.argv[2], "w", encoding="utf-8") as fh:
    json.dump(result, fh, ensure_ascii=False, indent=2)
    fh.write("\n")
PY

json_get() {
  python3 -c 'import json,sys; v=json.load(open(sys.argv[1],encoding="utf-8")).get(sys.argv[2]) or ""; print(v)' "$RESULT" "$1"
}

BUILD_KEY="$(json_get buildKey)"
SHORTCUT="$(json_get buildShortcutUrl)"
QR_URL="$(json_get buildQRCodeURL)"
VERSION="$(json_get buildVersion)"
BUILD_NO="$(json_get buildBuildVersion)"

INSTALL_URL=""
[[ -n "$SHORTCUT" ]] && INSTALL_URL="${API_HOST}/${SHORTCUT}"

echo "OK: uploaded to Pgyer"
echo "    version : ${VERSION:-unknown} (build ${BUILD_NO:-?})"
echo "    install : ${INSTALL_URL:-n/a}"
echo "    qrcode  : ${QR_URL:-n/a}"
echo "    result  : $RESULT"

# ------------------------------------------------------------------ CI 输出
if [[ -n "${GITHUB_OUTPUT:-}" ]]; then
  {
    echo "apk=$APK"
    echo "build_key=$BUILD_KEY"
    echo "install_url=$INSTALL_URL"
    echo "qr_code_url=$QR_URL"
    echo "version=${VERSION}"
    echo "build_number=${BUILD_NO}"
  } >> "$GITHUB_OUTPUT"
fi

if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
  {
    echo "## 蒲公英分发"
    echo
    echo "| 项目 | 值 |"
    echo "| --- | --- |"
    echo "| 版本 | ${VERSION:-unknown} (build ${BUILD_NO:-?}) |"
    echo "| 安装地址 | ${INSTALL_URL:-n/a} |"
    echo "| 二维码 | ${QR_URL:-n/a} |"
    echo "| APK | $(basename "$APK") |"
    echo
    if [[ -n "$QR_URL" ]]; then
      echo "[打开二维码](${QR_URL})"
    fi
  } >> "$GITHUB_STEP_SUMMARY"
fi
