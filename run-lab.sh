#!/bin/bash
# 사용법: ./run-lab.sh [none|naive|shedlock] [실행 시간(초)]
#   none     : 보호 없음 (1편 상황)
#   naive    : isRunning() 체크 (기존 방식)
#   shedlock : ShedLock
# 같은 JAR를 인스턴스 A, B 두 개로 띄우고, 같은 시각에 도는 스케줄러가 몇 번 실행되는지 센다.
MODE=${1:-none}
SECS=${2:-35}
JAR=target/shedlock-lab-0.0.1-SNAPSHOT.jar

[ -f "$JAR" ] || ./mvnw -q -DskipTests package || exit 1
mkdir -p logs && rm -rf data logs/$MODE-*.log

java -jar $JAR --lab.mode=$MODE --lab.instance=A > logs/$MODE-A.log 2>&1 &
PID_A=$!
sleep 3
java -jar $JAR --lab.mode=$MODE --lab.instance=B > logs/$MODE-B.log 2>&1 &
PID_B=$!

echo "[$MODE] A, B 두 인스턴스 실행 중... ${SECS}초 대기"
sleep $SECS
kill $PID_A $PID_B 2>/dev/null
sleep 1
kill -9 $PID_A $PID_B 2>/dev/null

echo
echo "===== 실행 로그 (시각순) ====="
cat logs/$MODE-A.log logs/$MODE-B.log | grep -E "SYNC START|SKIP" | sort

echo
echo "===== 같은 초에 시작한 횟수 (2 이상이면 중복 실행) ====="
cat logs/$MODE-A.log logs/$MODE-B.log | grep "SYNC START" | cut -c1-8 | sort | uniq -c
