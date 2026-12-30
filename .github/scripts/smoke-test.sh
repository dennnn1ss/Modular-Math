#!/usr/bin/env bash
set -euo pipefail

api_jar=modmath-api/target/modmath-api-1.0.0-SNAPSHOT.jar
cli_jar=modmath-cli/target/modmath-cli-1.0.0-SNAPSHOT.jar
temp_dir=$(mktemp -d)
api_pid=

cleanup() {
    local status=$?
    if [[ -n "$api_pid" ]]; then
        kill "$api_pid" 2>/dev/null || true
        for (( attempt = 0; attempt < 5; attempt++ )); do
            kill -0 "$api_pid" 2>/dev/null || break
            sleep 1
        done
        if kill -0 "$api_pid" 2>/dev/null; then
            kill -KILL "$api_pid" 2>/dev/null || true
        fi
        wait "$api_pid" 2>/dev/null || true
    fi
    if (( status != 0 )) && [[ -f "$temp_dir/api.log" ]]; then
        echo "API startup log:" >&2
        tail -n 80 "$temp_dir/api.log" >&2
    fi
    rm -rf -- "$temp_dir"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

java -jar "$api_jar" --server.port=0 --spring.output.ansi.enabled=never >"$temp_dir/api.log" 2>&1 &
api_pid=$!

port=
ready=false
for (( attempt = 0; attempt < 60; attempt++ )); do
    if ! kill -0 "$api_pid" 2>/dev/null; then
        echo "API process exited before becoming ready" >&2
        exit 1
    fi
    port=$(sed -nE 's/.*Tomcat started on port ([0-9]+).*/\1/p' "$temp_dir/api.log" | tail -n 1)
    if [[ -n "$port" ]] && curl --fail --silent --max-time 2 -o /dev/null "http://127.0.0.1:$port/openapi.json"; then
        ready=true
        break
    fi
    sleep 1
done
if [[ "$ready" != true ]]; then
    echo "API did not become ready in time" >&2
    exit 1
fi

assert_api_response() {
    local path=$1 request=$2 expected=$3 status response
    status=$(curl --silent --show-error --max-time 5 --output "$temp_dir/response.json" --write-out '%{http_code}' \
        --header 'Content-Type: application/json' --data "$request" "http://127.0.0.1:$port$path")
    response=$(tr -d '[:space:]' <"$temp_dir/response.json")
    if [[ "$status" != 200 || "$response" != "$expected" ]]; then
        echo "Unexpected response from $path: HTTP $status $response" >&2
        exit 1
    fi
}

assert_api_response /op/crt/generalized '{"remainders":[2,5],"moduli":[6,9]}' \
    '{"solution":{"remainder":14,"period":18}}'
assert_api_response /op/linear-system '{"coefficients":[[2,3],[1,1]],"constants":[6,5],"mod":7}' \
    '{"status":"unique","particular":[2,3],"basis":[]}'

result=$(java -jar "$cli_jar" crt-generalized 2,5 6,9)
if [[ "$result" != 'x = 14 (mod 18)' ]]; then
    echo "Unexpected compatible CRT output: $result" >&2
    exit 1
fi
result=$(java -jar "$cli_jar" crt-generalized 2,4 6,9)
if [[ "$result" != 'no solution' ]]; then
    echo "Unexpected incompatible CRT output: $result" >&2
    exit 1
fi
result=$(java -jar "$cli_jar" linear-system '2,3;1,1' '6,5' 7)
if [[ "$result" != 'unique solution: [2, 3]' ]]; then
    echo "Unexpected linear system output: $result" >&2
    exit 1
fi
result=$(java -jar "$cli_jar" --json inverse 3 7)
if [[ "$result" != '{"result":5}' ]]; then
    echo "Unexpected JSON output: $result" >&2
    exit 1
fi
result=$(printf '%s\n' '[{"command":"inverse","args":["3","7"]},{"command":"linear","args":["2","1","4"]}]' \
    | java -jar "$cli_jar" batch -)
if [[ "$result" != '[{"result":5},{"result":null}]' ]]; then
    echo "Unexpected batch output: $result" >&2
    exit 1
fi

echo "Packaged API and CLI smoke tests passed"
