package legacyconnector.v1_7_10.codechicken.nei;

/** Work on a thread of its own that begins again when it is asked for while it runs. */
public abstract class RestartableTask {
    public final String name;
    private Thread thread;
    private volatile boolean restart;
    private volatile boolean stopped;

    public RestartableTask(String name) {
        this.name = name;
    }

    /** What is done; looks at {@link #interrupted} now and then and returns early when it says so. */
    public abstract void execute();

    public synchronized void restart() {
        if (thread != null) {
            stopped = false;
            restart = true;
            return;
        }
        thread = new Thread(this::run, name);
        thread.setDaemon(true);
        thread.start();
    }

    public synchronized void stop() {
        if (thread == null) return;
        stopped = true;
        restart = true;
    }

    public boolean interrupted() {
        return restart;
    }

    public void clearTasks() {
        thread = null;
    }

    private void run() {
        do {
            restart = false;
            try {
                execute();
            } catch (RuntimeException | LinkageError e) {
                NEIClientConfig.logger.error("NEI task {} failed", name, e);
            }
        } while (!finish());
    }

    private synchronized boolean finish() {
        if (restart && !stopped) return false;
        restart = false;
        stopped = false;
        clearTasks();
        return true;
    }
}
