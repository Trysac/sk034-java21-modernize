package fixtures.negative;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class R05_VirtualThreadExecutor {
  public void runTasks() {
    ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor();
    pool.shutdown();
  }
}
