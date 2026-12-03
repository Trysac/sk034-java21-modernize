package fixtures.positive;

import java.io.IOException;
import java.net.Socket;

public final class R06_SynchronizedNetworkIo {
  private final Object lock = new Object();

  public void sendPing(Socket socket) throws IOException {
    synchronized (lock) {
      socket.getOutputStream();
    }
  }
}
