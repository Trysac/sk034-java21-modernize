package fixtures.negative;

import java.util.concurrent.locks.ReentrantLock;

public final class R06_ReentrantLockIo {
  private final ReentrantLock lock = new ReentrantLock();

  public int increment(int value) {
    lock.lock();
    try {
      return value + 1;
    } finally {
      lock.unlock();
    }
  }
}
