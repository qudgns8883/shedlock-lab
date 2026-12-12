package lab.shedlock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 실제 동기화 작업을 흉내 낸다.
 * 순서: (체크는 스케줄러에서) → 준비(마스터 조회 등) → RUNNING 이력 INSERT → 본 작업 → DONE
 * RUNNING 이력이 체크보다 한참 뒤에 들어가는 점이 실제 코드와 같다.
 */
@Service
public class SyncJob {

	private static final Logger log = LoggerFactory.getLogger(SyncJob.class);

	private final JdbcTemplate jdbc;
	private final String instance;
	private final long gapMs;
	private final long workMs;

	SyncJob(JdbcTemplate jdbc,
			@Value("${lab.instance}") String instance,
			@Value("${lab.gap-ms}") long gapMs,
			@Value("${lab.work-ms}") long workMs) {
		this.jdbc = jdbc;
		this.instance = instance;
		this.gapMs = gapMs;
		this.workMs = workMs;
	}

	/** RUNNING 이력이 있는지 확인 (조회만 한다) */
	public boolean isRunning() {
		Integer count = jdbc.queryForObject(
				"SELECT COUNT(*) FROM sync_history WHERE status = 'RUNNING'", Integer.class);
		return count != null && count > 0;
	}

	public void run() {
		sleep(gapMs); // 체크와 INSERT 사이에 하는 일 (마스터 조회 등)

		jdbc.update("INSERT INTO sync_history(instance, status, started_at) VALUES (?, 'RUNNING', CURRENT_TIMESTAMP(3))",
				instance);
		log.info("[{}] SYNC START", instance);

		sleep(workMs); // 본 작업

		jdbc.update("UPDATE sync_history SET status = 'DONE', finished_at = CURRENT_TIMESTAMP(3) "
				+ "WHERE instance = ? AND status = 'RUNNING'", instance);
		log.info("[{}] SYNC END", instance);
	}

	private static void sleep(long ms) {
		try {
			Thread.sleep(ms);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}
