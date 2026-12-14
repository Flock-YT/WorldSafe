"""Run a Gradle verification job and record the exact outputs for GitHub Actions."""

import hashlib
import json
import os
import re
import subprocess
import sys
import time

from project_version import ROOT, read_version


def append(variable, text):
    if os.environ.get(variable):
        with open(os.environ[variable], "a", encoding="utf-8") as file:
            print(text, file=file)


def transient_failure(log):
    if re.search(r"Compilation failed|: error:|There were failing tests|\btests? failed\b", log, re.I):
        return False
    return bool(re.search(r"Received status code (?:429|5\d\d) from server|"
                          r"HTTP (?:429|5\d\d)\b|(?:Read|Connect(?:ion)?) timed out|"
                          r"SocketTimeoutException|Connection reset", log, re.I)
                and re.search(r"Could not (?:GET|HEAD|resolve|get resource|download)|"
                              r"Failed to download|Downloading https://", log, re.I))


def run(task):
    command = ["./gradlew", "--console=plain", task]
    if task.startswith(":bukkit:spigotJdk"):
        command.append("--continue")
    for delay in (30, 90, None):
        lines = []
        with subprocess.Popen(command, cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                              text=True, errors="replace") as process:
            for line in process.stdout:
                print(line, end="", flush=True)
                lines.append(line)
        log = "".join(lines)
        if not process.returncode or delay is None or not transient_failure(log):
            return process.returncode, log
        print(f"Dependency download failed. Retrying in {delay}s.", flush=True)
        time.sleep(delay)


def main(task):
    started = time.monotonic()
    status, log = run(task)
    result = "failed" if status else "passed"
    summary = [f"### `{task}` {result} in {time.monotonic() - started:.1f}s"]
    for api, state in re.findall(r"^> Task :bukkit:compileSpigot([\d_]+)([^\n]*)", log, re.M):
        summary.append(f"- Spigot {api.replace('_', '.')} — {state.strip() or 'compiled'}")
    if status:
        reason = "Dependency download failed" if transient_failure(log) else "See the failing Gradle task in the log"
        summary.append(reason)
    elif task in ("bukkitBuild", "fabricBuild"):
        platform = task[:-5]
        jar = ROOT / "build/libs" / f"WorldSafe-{platform}-{read_version()}.jar"
        digest = hashlib.sha256(jar.read_bytes()).hexdigest()
        if platform == "fabric":
            report = json.loads((ROOT / "fabric/build/code-report.json").read_text())
            if report["jarSha256"] != digest or report["passed"] is not True:
                raise ValueError("Verification report does not match the staged Fabric JAR")
            summary.append("Verified Fabric releases: " + ", ".join(report["targets"]))
        append("GITHUB_OUTPUT", f"artifact={jar.name}\nsha256={digest}")
        summary.append(f"\n`{jar.name}` SHA-256 `{digest}`")
    append("GITHUB_STEP_SUMMARY", "\n".join(summary))
    return status


if __name__ == "__main__":
    sys.exit(main(sys.argv[1]))
