# shedlock-lab

스케줄러가 같은 시각에 두 번 실행되는 상황을 만들고, 보호 방식에 따라 결과가 어떻게 달라지는지 비교하는 실험입니다.
같은 JAR를 인스턴스 A, B 두 개로 띄워 같은 DB(H2 파일)를 공유하게 합니다.

| 모드 | 설명 |
|---|---|
| `none` | 보호 없음. 앱이 두 개 뜨면 그대로 두 번 실행 |
| `naive` | 실행 전 `RUNNING` 이력을 조회하고, 없으면 실행 (조회 후 INSERT) |
| `shedlock` | ShedLock. 락을 잡은 쪽만 실행 |

## 실행 (Java 21 필요, Maven 설치는 필요 없음)

```bash
./run-lab.sh none 35
./run-lab.sh naive 35
./run-lab.sh shedlock 35
```

Windows에서는 Git Bash로 실행합니다. 각 실행은 약 35초가 걸리고, 같은 초에 `SYNC START`가 몇 번 찍혔는지 요약해서 보여 줍니다.
로그는 `logs/` 폴더에 남습니다.

## 설정 (`src/main/resources/application.properties`)

- `lab.cron`: 기본 10초마다 (두 인스턴스가 같은 시각에 시작)
- `lab.gap-ms`: 체크와 RUNNING INSERT 사이에 걸리는 시간을 흉내 낸 값 (기본 300ms)
- `lab.work-ms`: 동기화 본 작업 시간 (기본 3000ms)

## 실험 결과 (한 번 실행한 결과)

| 모드 | 같은 초에 시작한 횟수 |
|---|---|
| none | 매번 2회 (A, B 모두 실행) |
| naive | 매번 2회 (체크가 있어도 둘 다 통과) |
| shedlock | 매번 1회 (A만 실행, B는 `Not executing 'syncChanged'. It's locked.`) |

## 한계

- `lab.gap-ms`는 실제 코드에서 체크와 INSERT 사이에 일어나는 일(마스터 조회 등)을 흉내 낸 값입니다. 값을 0에 가깝게 줄이면 `naive`도 가끔 한쪽을 막을 수 있습니다. 즉, 틈이 좁을수록 우연히 막히는 경우가 늘어날 뿐 동시 시작을 보장해서 막는 것은 아닙니다.
- H2 파일 DB를 두 프로세스가 공유하는 단순한 환경입니다. 운영 DB에서의 락 동작은 DB마다 다를 수 있습니다.
