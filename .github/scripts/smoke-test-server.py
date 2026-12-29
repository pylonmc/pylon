import os
import queue
import re
import signal
import subprocess
import sys
import threading
import time


STARTUP_TIMEOUT_SECONDS = 300
SHUTDOWN_TIMEOUT_SECONDS = 30
STARTUP_ERROR = re.compile(
    r"(?:\b(?:ERROR|SEVERE)\b.*\bPylon\b"
    r"|\b(?:Could not load|Error occurred while enabling|Failed to enable)\b.*\bPylon\b)",
    re.IGNORECASE,
)


def terminate(process):
    if process.poll() is not None:
        return

    if os.name == "nt":
        process.terminate()
        try:
            process.wait(timeout=10)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait()
        return

    os.killpg(process.pid, signal.SIGTERM)
    try:
        process.wait(timeout=10)
    except subprocess.TimeoutExpired:
        os.killpg(process.pid, signal.SIGKILL)
        process.wait()


def main():
    if len(sys.argv) < 3 or sys.argv[1] != "--":
        print("Usage: smoke-test-server.py -- <command> [args...]", file=sys.stderr)
        return 2

    process = subprocess.Popen(
        sys.argv[2:],
        stdin=subprocess.PIPE,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True,
        bufsize=1,
        start_new_session=os.name != "nt",
    )
    output = queue.Queue()

    def read_output():
        for line in process.stdout:
            output.put(line)
        output.put(None)

    reader = threading.Thread(target=read_output, daemon=True)
    reader.start()

    deadline = time.monotonic() + STARTUP_TIMEOUT_SECONDS
    pylon_enable_seen = False
    startup_complete = False
    failure = None

    while time.monotonic() < deadline:
        try:
            line = output.get(timeout=max(0.1, deadline - time.monotonic()))
        except queue.Empty:
            failure = "Timed out waiting for the server to start."
            break

        if line is None:
            failure = f"Server process exited before startup completed (exit code {process.wait()})."
            break

        print(line, end="", flush=True)
        if STARTUP_ERROR.search(line):
            failure = f"Detected a Pylon startup error: {line.rstrip()}"
            break
        if re.search(r"\bEnabling Pylon v", line, re.IGNORECASE):
            pylon_enable_seen = True
        if "Done (" in line:
            startup_complete = True
            if not pylon_enable_seen:
                failure = "Paper started, but Pylon did not begin enabling."
            break

    if failure is not None:
        print(failure, file=sys.stderr)
        terminate(process)
        return 1

    try:
        process.stdin.write("stop\n")
        process.stdin.flush()
        process.stdin.close()
        exit_code = process.wait(timeout=SHUTDOWN_TIMEOUT_SECONDS)
    except (BrokenPipeError, subprocess.TimeoutExpired):
        print("Server did not shut down cleanly after the stop command.", file=sys.stderr)
        terminate(process)
        return 1

    reader.join(timeout=5)
    if not startup_complete or exit_code != 0:
        print(f"Server exited with code {exit_code} after startup.", file=sys.stderr)
        return 1

    return 0


if __name__ == "__main__":
    sys.exit(main())
