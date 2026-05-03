#!/usr/bin/env bash

set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
CLIENTS="${CLIENTS:-12}"
REQUESTS_PER_CLIENT="${REQUESTS_PER_CLIENT:-20}"
PARALLELISM="${PARALLELISM:-100}"
SLEEP_SECONDS="${SLEEP_SECONDS:-1}"
GET_EVERY_N_ROUNDS="${GET_EVERY_N_ROUNDS:-1}"
GET_RANGE_MINUTES="${GET_RANGE_MINUTES:-10}"
ERROR_LOG="${ERROR_LOG:-./requests/errors-multiclient.log}"

TOTAL_2XX=0
TOTAL_429=0
TOTAL_OTHER=0
ROUND=0

echo "Base URL: ${BASE_URL}"
echo "Clients: ${CLIENTS}"
echo "Requests per client per round: ${REQUESTS_PER_CLIENT}"
echo "Parallelism: ${PARALLELISM}"
echo "Sleep seconds: ${SLEEP_SECONDS}"
echo "GET every N rounds: ${GET_EVERY_N_ROUNDS}"
echo "GET range minutes: ${GET_RANGE_MINUTES}"
echo "Error log: ${ERROR_LOG}"
echo

mkdir -p "$(dirname "${ERROR_LOG}")"
: > "${ERROR_LOG}"

declare -a TOKENS
declare -a CLIENT_IDS

print_summary() {
  echo
  echo "========== SUMMARY =========="
  echo "2xx:   ${TOTAL_2XX}"
  echo "429:   ${TOTAL_429}"
  echo "other: ${TOTAL_OTHER}"
  echo "============================="
}

trap 'print_summary; exit 0' INT TERM

echo "Requesting JWTs for ${CLIENTS} clients..."
for ((c = 1; c <= CLIENTS; c++)); do
  client_id="demo-client-${c}"
  auth_response="$(curl -sS -X POST "${BASE_URL}/auth" \
    -H "Content-Type: application/json" \
    -d "{\"clientID\":\"${client_id}\"}")"
  token="$(printf '%s' "${auth_response}" | sed -n 's/.*"jwt":"\([^"]*\)".*/\1/p')"
  if [[ -z "${token}" ]]; then
    echo "Failed to get token for ${client_id}: ${auth_response}"
    exit 1
  fi
  CLIENT_IDS+=("${client_id}")
  TOKENS+=("${token}")
done

echo "JWTs acquired."
echo "Start multi-client load loop. Press Ctrl+C to stop."
echo

do_one_post() {
  local base_url="$1"
  local client_id="$2"
  local token="$3"
  local round="$4"
  local idx="$5"
  local ts value response code body

  ts="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
  value=$(( (RANDOM % 2000) + 1 ))

  response="$(curl -sS -w $'\n%{http_code}' -X POST "${base_url}/metrics" \
    -H "Authorization: Bearer ${token}" \
    -H "Content-Type: application/json" \
    -d "{\"timestamp\":\"${ts}\",\"value\":${value},\"payload\":{\"source\":\"bash-multiclient-load\",\"client\":\"${client_id}\",\"round\":${round},\"idx\":${idx}}}")"

  code="$(printf '%s' "${response}" | tail -n 1)"
  body="$(printf '%s' "${response}" | sed '$d')"
  printf '%s\t%s\t%s\t%s\t%s\n' "${code}" "${client_id}" "${round}" "${idx}" "${body}"
}

export -f do_one_post

while true; do
  ROUND=$((ROUND + 1))
  round_started_at="$(date +%s)"

  tmp_file="$(mktemp)"
  for ((c = 0; c < CLIENTS; c++)); do
    for ((i = 1; i <= REQUESTS_PER_CLIENT; i++)); do
      printf '%s\t%s\t%s\t%s\t%s\n' "${BASE_URL}" "${CLIENT_IDS[$c]}" "${TOKENS[$c]}" "${ROUND}" "${i}" >> "${tmp_file}"
    done
  done

  CODES="$(
    cat "${tmp_file}" | xargs -P "${PARALLELISM}" -L 1 bash -c 'do_one_post "$@"' _
  )"
  rm -f "${tmp_file}"

  round_2xx=0
  round_429=0
  round_other=0

  while IFS=$'\t' read -r code client_id round idx body; do
    case "${code}" in
      2*)
        TOTAL_2XX=$((TOTAL_2XX + 1))
        round_2xx=$((round_2xx + 1))
        ;;
      429)
        TOTAL_429=$((TOTAL_429 + 1))
        round_429=$((round_429 + 1))
        ;;
      *)
        TOTAL_OTHER=$((TOTAL_OTHER + 1))
        round_other=$((round_other + 1))
        printf '%s POST /metrics client=%s round=%s idx=%s code=%s body=%s\n' \
          "$(date -u +"%Y-%m-%dT%H:%M:%SZ")" "${client_id}" "${round}" "${idx}" "${code}" "${body}" >> "${ERROR_LOG}"
        ;;
    esac
  done <<< "${CODES}"

  total_round=$((CLIENTS * REQUESTS_PER_CLIENT))
  round_finished_at="$(date +%s)"
  elapsed_sec=$((round_finished_at - round_started_at))
  if ((elapsed_sec <= 0)); then
    elapsed_sec=1
  fi
  approx_rps_success=$((round_2xx / elapsed_sec))
  approx_rps_total=$((total_round / elapsed_sec))

  printf "[round=%d total=%d elapsed=%ss] round: 2xx=%d 429=%d other=%d | approx_rps: success=%d total=%d | cumulative: 2xx=%d 429=%d other=%d\n" \
    "${ROUND}" "${total_round}" "${elapsed_sec}" \
    "${round_2xx}" "${round_429}" "${round_other}" \
    "${approx_rps_success}" "${approx_rps_total}" \
    "${TOTAL_2XX}" "${TOTAL_429}" "${TOTAL_OTHER}"

  if ((ROUND % GET_EVERY_N_ROUNDS == 0)); then
    from="$(date -u -v-"${GET_RANGE_MINUTES}"M +"%Y-%m-%dT%H:%M:%SZ" 2>/dev/null || date -u -d "${GET_RANGE_MINUTES} minutes ago" +"%Y-%m-%dT%H:%M:%SZ")"
    to="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
    get_response="$(curl -sS -w $'\n%{http_code}' -X GET "${BASE_URL}/metrics?from=${from}&to=${to}" \
      -H "Authorization: Bearer ${TOKENS[0]}")"
    get_code="$(printf '%s' "${get_response}" | tail -n 1)"
    get_body="$(printf '%s' "${get_response}" | sed '$d')"

    printf "[round=%d] GET /metrics code=%s body=%s\n" "${ROUND}" "${get_code}" "${get_body}"

    case "${get_code}" in
      2*|429) ;;
      *)
        printf '%s GET /metrics round=%s code=%s body=%s\n' \
          "$(date -u +"%Y-%m-%dT%H:%M:%SZ")" "${ROUND}" "${get_code}" "${get_body}" >> "${ERROR_LOG}"
        ;;
    esac
  fi

  sleep "${SLEEP_SECONDS}"
done
