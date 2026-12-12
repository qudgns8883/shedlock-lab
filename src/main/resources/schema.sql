CREATE TABLE IF NOT EXISTS sync_history (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    instance    VARCHAR(20),
    status      VARCHAR(10),
    started_at  TIMESTAMP(3),
    finished_at TIMESTAMP(3)
);

-- ShedLock 이 사용하는 락 테이블
CREATE TABLE IF NOT EXISTS shedlock (
    name        VARCHAR(64)  NOT NULL,
    lock_until  TIMESTAMP(3) NOT NULL,
    locked_at   TIMESTAMP(3) NOT NULL,
    locked_by   VARCHAR(255) NOT NULL,
    PRIMARY KEY (name)
);
