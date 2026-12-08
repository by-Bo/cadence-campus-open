#!/usr/bin/env bash
# Run from any directory. Requires an explicitly authorized development MySQL account.
# No existing database is changed: a fresh database is created, verified, and retained.
set -uo pipefail
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
FAILURES=0
BACKEND_OK=0; MYSQL_OK=0; REDIS_OK=0
status() { printf '\n[%s] %s\n' "$1" "$2"; [ "$1" != FAIL ] || FAILURES=$((FAILURES+1)); }
if [ -z "${JAVA_HOME:-}" ]; then
    if [ -x /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home/bin/java ]; then
        export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
    elif [ -x /usr/libexec/java_home ]; then
        export JAVA_HOME="$(/usr/libexec/java_home -v 17 2>/dev/null || true)"
    fi
fi
if [ -n "${JAVA_HOME:-}" ]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
if java -version 2>&1 | head -1 | grep -Eq 'version "17([.\"]|$)'; then
    status PASS 'JDK 17'; java -version; mvn -version | head -3
    MAVEN_ARGS=(-B -ntp)
    if [ -n "${CAMPUS_MAVEN_LOCAL_REPO:-}" ]; then MAVEN_ARGS+=("-Dmaven.repo.local=$CAMPUS_MAVEN_LOCAL_REPO"); fi
    if (cd "$ROOT/backend" && mvn "${MAVEN_ARGS[@]}" clean verify); then BACKEND_OK=1; status PASS 'Maven clean verify'; else status FAIL 'Maven clean verify'; fi
else status FAIL 'JDK 17 not selected (set JAVA_HOME)'; fi

MYSQL_BIN=${CAMPUS_MYSQL_BIN:-mysql}
HOST=${CAMPUS_MYSQL_HOST:-127.0.0.1}; PORT=${CAMPUS_MYSQL_PORT:-3306}
if ! command -v "$MYSQL_BIN" >/dev/null 2>&1; then status FAIL 'MySQL CLI unavailable (set CAMPUS_MYSQL_BIN)'
elif [ -z "${CAMPUS_DB_USER:-}" ]; then status FAIL 'Set CAMPUS_DB_USER and CAMPUS_DB_PASSWORD for an authorized development account'
else
    # Do not print or pass the password as an argument. Dedicated ephemeral DB name.
    export MYSQL_PWD="${CAMPUS_DB_PASSWORD:-}"
    MYSQL_ARGS=(--no-defaults --protocol=TCP --host="$HOST" --port="$PORT" --user="$CAMPUS_DB_USER" --connect-timeout=5 --batch --skip-column-names)
    DB="campus_preflight_$(date +%Y%m%d%H%M%S)_$$"
    if VERSION=$("$MYSQL_BIN" "${MYSQL_ARGS[@]}" -e 'SELECT VERSION()' 2>/dev/null) && [[ "$VERSION" == 8.* ]] && 
       "$MYSQL_BIN" "${MYSQL_ARGS[@]}" -e "CREATE DATABASE \`$DB\` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci"; then
        printf 'Fresh development database: %s (retained for inspection)\n' "$DB"
        if "$MYSQL_BIN" "${MYSQL_ARGS[@]}" "$DB" < "$ROOT/backend/src/main/resources/sql/schema.sql" &&
           "$MYSQL_BIN" "${MYSQL_ARGS[@]}" "$DB" < "$ROOT/backend/src/main/resources/sql/data.sql" &&
           "$MYSQL_BIN" "${MYSQL_ARGS[@]}" "$DB" < "$ROOT/backend/src/main/resources/sql/schema.sql" &&
           "$MYSQL_BIN" "${MYSQL_ARGS[@]}" "$DB" < "$ROOT/backend/src/main/resources/sql/data.sql"; then
            if COUNTS=$("$MYSQL_BIN" "${MYSQL_ARGS[@]}" "$DB" -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_type='BASE TABLE'; SELECT COUNT(*) FROM space_node WHERE node_type='ROOM'; SELECT COUNT(*) FROM res_resource;"); then
                TABLES=$(printf '%s\n' "$COUNTS" | sed -n '1p'); ROOMS=$(printf '%s\n' "$COUNTS" | sed -n '2p'); RESOURCES=$(printf '%s\n' "$COUNTS" | sed -n '3p')
                printf 'Tables=%s Rooms=%s Resources=%s\n' "$TABLES" "$ROOMS" "$RESOURCES"
                if [ "${TABLES:-0}" -ge 58 ] && [ "$ROOMS" -eq 228 ] && [ "$RESOURCES" -eq 227 ]; then
                    MYSQL_OK=1; status PASS "MySQL ${VERSION}: schema/data ran twice and baseline counts match"
                else status FAIL 'MySQL baseline count check'; fi
            else status FAIL 'MySQL data verification'; fi
        else status FAIL 'MySQL schema/data execution'; fi
    else status FAIL 'MySQL 8 unavailable or development account lacks CREATE DATABASE privilege; no existing database touched'; fi
    unset MYSQL_PWD
fi
REDIS_CLI=${CAMPUS_REDIS_CLI:-redis-cli}
if command -v "$REDIS_CLI" >/dev/null 2>&1 && [ "$("$REDIS_CLI" -h "${CAMPUS_REDIS_HOST:-127.0.0.1}" -p "${CAMPUS_REDIS_PORT:-6379}" ping 2>/dev/null)" = PONG ]; then
    REDIS_OK=1; status PASS 'Redis PING'
else status FAIL 'Redis unreachable or redis-cli not installed'; fi
if [ "$BACKEND_OK" -eq 1 ] && [ "$MYSQL_OK" -eq 1 ] && [ "$REDIS_OK" -eq 1 ]; then
    HTTP_PORT=${CAMPUS_PREFLIGHT_HTTP_PORT:-18081}
    JAR=$(find "$ROOT/backend/target" -maxdepth 1 -type f -name 'campus-backend-*.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' | head -1)
    if [ -n "$JAR" ] && ! curl --noproxy '*' -sS --connect-timeout 1 "http://127.0.0.1:$HTTP_PORT/api/health" >/dev/null 2>&1; then
        LOG=$(mktemp -t campus-preflight-http.XXXXXX)
        export SPRING_DATASOURCE_URL="jdbc:mysql://$HOST:$PORT/$DB?serverTimezone=Asia/Shanghai"
        export SPRING_DATASOURCE_USERNAME="$CAMPUS_DB_USER"
        export SPRING_DATASOURCE_PASSWORD="${CAMPUS_DB_PASSWORD:-}"
        export SPRING_DATA_REDIS_HOST="${CAMPUS_REDIS_HOST:-127.0.0.1}"
        export SPRING_DATA_REDIS_PORT="${CAMPUS_REDIS_PORT:-6379}"
        if [ -n "${REDISCLI_AUTH:-}" ]; then export SPRING_DATA_REDIS_PASSWORD="$REDISCLI_AUTH"; fi
        export SERVER_PORT="$HTTP_PORT"
        java -jar "$JAR" >"$LOG" 2>&1 &
        PID=$!
        trap 'kill "$PID" 2>/dev/null || true' EXIT
        READY=0
        for i in $(seq 1 45); do
            if ! kill -0 "$PID" 2>/dev/null; then break; fi
            if curl --noproxy '*' -sf --max-time 2 "http://127.0.0.1:$HTTP_PORT/api/health" | grep -q '"UP"'; then READY=1; break; fi
            sleep 1
        done
        if [ "$READY" -eq 1 ]; then status PASS 'Spring Boot /api/health'; else status FAIL "Spring Boot startup failed; inspect $LOG locally"; fi
        kill "$PID" 2>/dev/null || true; wait "$PID" 2>/dev/null || true; trap - EXIT
        unset SPRING_DATASOURCE_PASSWORD SPRING_DATA_REDIS_PASSWORD
    else status FAIL 'No executable JAR or preflight HTTP port already in use'; fi
else printf '\n[BLOCKED] Spring Boot /api/health requires successful Maven, MySQL and Redis checks\n'; fi
if (cd "$ROOT/frontend" && [ -x node_modules/.bin/vite ] && npm run build); then status PASS 'Frontend typecheck + production build'; else status FAIL 'Frontend production build (run npm ci first if dependencies absent)'; fi
printf '\nPreflight failures: %d\n' "$FAILURES"
[ "$FAILURES" -eq 0 ]
