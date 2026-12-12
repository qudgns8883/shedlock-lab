package lab.shedlock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;

/** lab.mode 값에 따라 셋 중 하나만 등록된다. */
public class Schedulers {

	/** 1) 보호 없음: 1편의 상황. 앱이 두 개 뜨면 그대로 두 번 실행된다. */
	@Component
	@ConditionalOnProperty(name = "lab.mode", havingValue = "none")
	static class NoGuard {
		private final SyncJob job;

		NoGuard(SyncJob job) {
			this.job = job;
		}

		@Scheduled(cron = "${lab.cron}")
		void sync() {
			job.run();
		}
	}

	/** 2) 기존 방식: RUNNING 이력이 있는지 조회하고, 없으면 실행한다. */
	@Component
	@ConditionalOnProperty(name = "lab.mode", havingValue = "naive")
	static class IsRunningCheck {
		private static final Logger log = LoggerFactory.getLogger(IsRunningCheck.class);
		private final SyncJob job;
		private final String instance;

		IsRunningCheck(SyncJob job, @Value("${lab.instance}") String instance) {
			this.job = job;
			this.instance = instance;
		}

		@Scheduled(cron = "${lab.cron}")
		void sync() {
			if (job.isRunning()) {
				log.info("[{}] SKIP (이미 실행 중)", instance);
				return;
			}
			job.run();
		}
	}

	/** 3) ShedLock: 락을 잡은 쪽만 실행한다. */
	@Component
	@ConditionalOnProperty(name = "lab.mode", havingValue = "shedlock")
	static class WithShedLock {
		private final SyncJob job;

		WithShedLock(SyncJob job) {
			this.job = job;
		}

		@Scheduled(cron = "${lab.cron}")
		@SchedulerLock(name = "syncChanged", lockAtMostFor = "PT30S", lockAtLeastFor = "PT5S")
		void sync() {
			job.run();
		}
	}
}
