"""Linux/macOS counterpart of kill-client.ps1 and kill-server.ps1: kills the test java of ONE checkout and leaves every other process alone.

  kill_java.py client <root> <game-dir>   the client whose command line mentions screenshotTestRunProgramArgs or the game directory, and the checkout
  kill_java.py server <root>              the headless server whose command line mentions serverSubTestRunProgramArgs and the checkout, not a worktree
                                          below it (.claude/worktrees/<name>, whose servers mention the main path too)
Reads /proc on Linux; elsewhere falls back to `ps -axww -o pid=,command=`.
"""
import os
import signal
import subprocess
import sys


def processes():
    if os.path.isdir("/proc"):
        for pid in os.listdir("/proc"):
            if not pid.isdigit():
                continue
            try:
                with open("/proc/%s/cmdline" % pid, "rb") as f:
                    cmd = f.read().replace(b"\0", b" ").decode("utf-8", "replace")
            except OSError:
                continue
            yield int(pid), cmd
        return
    out = subprocess.run(["ps", "-axww", "-o", "pid=,command="], capture_output=True, text=True).stdout
    for line in out.splitlines():
        pid, _, cmd = line.strip().partition(" ")
        if pid.isdigit():
            yield int(pid), cmd


def main(argv):
    kind, root = argv[1], os.path.abspath(argv[2]).rstrip("/")
    game_dir = os.path.abspath(argv[3]) if kind == "client" and len(argv) > 3 else None
    nested = root + "/.claude/worktrees/"
    for pid, cmd in processes():
        if pid == os.getpid() or "java" not in cmd or root + "/" not in cmd + "/":
            continue
        if kind == "client":
            hit = "screenshotTestRunProgramArgs" in cmd or (game_dir is not None and game_dir in cmd)
        else:
            hit = "serverSubTestRunProgramArgs" in cmd and nested not in cmd
        if hit:
            print("killing %s pid %d" % (kind, pid))
            try:
                os.kill(pid, signal.SIGKILL)
            except OSError:
                pass


if __name__ == "__main__":
    main(sys.argv)
