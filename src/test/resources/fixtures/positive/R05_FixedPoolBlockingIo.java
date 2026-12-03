package fixtures.positive;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class R05_FixedPoolBlockingIo {
  public void runTasks() throws InterruptedException {
    ExecutorService pool = Executors.newFixedThreadPool(8);
    Thread.sleep(10L);
    pool.shutdown();
  }
}
