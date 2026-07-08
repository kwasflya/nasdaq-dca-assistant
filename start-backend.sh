#!/usr/bin/env bash
set -euo pipefail

APP_NAME="nasdaq-dca-backend"
APP_HOME="${APP_HOME:-/home/nas-app/server}"
JAR_NAME="${JAR_NAME:-nasdaq-dca-backend-1.0.0-SNAPSHOT.jar}"
JAR_PATH="${APP_HOME}/${JAR_NAME}"
LOG_DIR="${LOG_DIR:-/home/nas-app/logs}"
PID_FILE="${PID_FILE:-${APP_HOME}/${APP_NAME}.pid}"
JAVA_BIN="${JAVA_BIN:-java}"
SPRING_PROFILE="${SPRING_PROFILE:-prod}"
JAVA_OPTS="${JAVA_OPTS:--Xms256m -Xmx512m}"

mkdir -p "${LOG_DIR}"

if [ ! -f "${JAR_PATH}" ]; then
  echo "Jar not found: ${JAR_PATH}"
  exit 1
fi

if [ -f "${PID_FILE}" ]; then
  OLD_PID="$(cat "${PID_FILE}")"
  if [ -n "${OLD_PID}" ] && kill -0 "${OLD_PID}" >/dev/null 2>&1; then
    echo "${APP_NAME} is already running, pid=${OLD_PID}"
    exit 0
  fi
  rm -f "${PID_FILE}"
fi

nohup "${JAVA_BIN}" ${JAVA_OPTS} \
  -jar "${JAR_PATH}" \
  --spring.profiles.active="${SPRING_PROFILE}" \
  > "${LOG_DIR}/${APP_NAME}.out" 2>&1 &

PID="$!"
echo "${PID}" > "${PID_FILE}"
echo "${APP_NAME} started, pid=${PID}"
echo "Log: ${LOG_DIR}/${APP_NAME}.out"
