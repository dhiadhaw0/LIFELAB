#!/usr/bin/env bash
# Smoke test of a running LIFELAB deployment, from the outside, through the proxy.
#   deploy/smoke.sh https://lifelab.example.com
#   deploy/smoke.sh https://localhost:8443 --insecure                       (local certificate)
#   deploy/smoke.sh https://localhost:8443 --insecure --verify-with <db-container> <db-user> <db-name>
# With --verify-with it also creates a throw-away account, confirms its e-mail directly in the database (no mail server is
# needed), signs in and reads the profile. It deletes that account at the end.
set -u
BASE="${1:?usage: smoke.sh BASE_URL [--insecure] [--verify-with CONTAINER DBUSER DBNAME]}"
shift
CURL=(curl -sS --max-time 20)
VERIFY=""
while [ $# -gt 0 ]; do
  case "$1" in
    --insecure) CURL+=(-k) ;;
    --verify-with) VERIFY="$2|$3|$4"; shift 3 ;;
  esac
  shift
done

FAIL=0
check() { # name, condition result (0 = ok), detail
  if [ "$2" -eq 0 ]; then echo "ok    $1"; else echo "FAIL  $1  $3"; FAIL=1; fi
}
header() { grep -i "^$2:" <<<"$1" | head -1 | tr -d '\r'; }

H=$("${CURL[@]}" -D - -o /dev/null "$BASE/")
check "home page answers 200" "$([[ "$H" == *" 200"* ]]; echo $?)" "$(head -1 <<<"$H")"
check "Content-Security-Policy is sent" "$([[ -n "$(header "$H" content-security-policy)" ]]; echo $?)"
check "X-Frame-Options is DENY" "$([[ "$(header "$H" x-frame-options)" == *DENY* ]]; echo $?)"
check "X-Powered-By is not sent" "$([[ -z "$(header "$H" x-powered-by)" ]]; echo $?)"
if [[ "$BASE" == https://* ]]; then
  check "Strict-Transport-Security is sent over HTTPS" "$([[ -n "$(header "$H" strict-transport-security)" ]]; echo $?)"
fi

CSRF=$("${CURL[@]}" -o /dev/null -w '%{http_code}' "$BASE/api/v1/auth/csrf")
check "the API answers through the proxy (csrf endpoint 204)" "$([[ "$CSRF" == 204 ]]; echo $?)" "got $CSRF"

R=$("${CURL[@]}" -D - "$BASE/api/v1/ideas")
check "a private endpoint refuses anonymous callers with 401" "$([[ "$R" == *" 401"* ]]; echo $?)"
check "...with a problem+json body" "$([[ "$(header "$R" content-type)" == *problem+json* ]]; echo $?)"
check "...that leaks no stack trace" "$([[ "$R" != *"Exception"* && "$R" != *"at com."* ]]; echo $?)"

for path in /actuator/health /swagger-ui.html /v3/api-docs; do
  code=$("${CURL[@]}" -o /dev/null -w '%{http_code}' "$BASE$path")
  check "$path is not exposed to the outside" "$([[ "$code" != 200 ]]; echo $?)" "got $code"
done

if [ -n "$VERIFY" ]; then
  IFS='|' read -r CONTAINER DBUSER DBNAME <<<"$VERIFY"
  JAR=$(mktemp)
  EMAIL="smoke-$(date +%s)-$RANDOM@example.com"
  PASS="Correct-horse-9-battery"
  "${CURL[@]}" -c "$JAR" -o /dev/null "$BASE/api/v1/auth/csrf"
  TOKEN=$(awk '$6=="XSRF-TOKEN"{print $7}' "$JAR")
  post() { "${CURL[@]}" -b "$JAR" -c "$JAR" -H "X-XSRF-TOKEN: $TOKEN" -H 'Content-Type: application/json' -o /dev/null -w '%{http_code}' -X POST "$BASE$1" -d "$2"; }
  code=$(post /api/v1/auth/register "{\"email\":\"$EMAIL\",\"password\":\"$PASS\",\"displayName\":\"Smoke Test\"}")
  check "registration is accepted" "$([[ "$code" == 201 || "$code" == 202 || "$code" == 200 || "$code" == 204 ]]; echo $?)" "got $code"
  docker exec "$CONTAINER" psql -U "$DBUSER" -d "$DBNAME" -qtc "update users set email_verified = true where email = '$EMAIL'" >/dev/null 2>&1
  code=$(post /api/v1/auth/login "{\"email\":\"$EMAIL\",\"password\":\"$PASS\"}")
  check "sign-in works" "$([[ "$code" == 200 ]]; echo $?)" "got $code"
  COOKIE_LINE=$(grep -E 'lifelab_access' "$JAR" | head -1)
  check "the access cookie is HttpOnly" "$([[ "$COOKIE_LINE" == '#HttpOnly_'* ]]; echo $?)"
  if [[ "$BASE" == https://* ]]; then
    check "the access cookie is Secure" "$([[ "$(awk -F'\t' '{print $4}' <<<"$COOKIE_LINE")" == TRUE ]]; echo $?)"
  fi
  ME=$("${CURL[@]}" -b "$JAR" -w '\n%{http_code}' "$BASE/api/v1/users/me")
  check "the signed-in profile is readable" "$([[ "$(tail -1 <<<"$ME")" == 200 ]]; echo $?)" "$(tail -1 <<<"$ME")"
  code=$("${CURL[@]}" -b "$JAR" -o /dev/null -w '%{http_code}' -X POST -H 'Content-Type: application/json' "$BASE/api/v1/ideas" -d '{"title":"no csrf header"}')
  check "a write without the CSRF header is refused (403)" "$([[ "$code" == 403 ]]; echo $?)" "got $code"
  docker exec "$CONTAINER" psql -U "$DBUSER" -d "$DBNAME" -qtc "delete from users where email = '$EMAIL'" >/dev/null 2>&1
  rm -f "$JAR"
fi

[ "$FAIL" -eq 0 ] && echo "All checks passed." || echo "Some checks FAILED."
exit "$FAIL"
