"""Compute release tags from a complete Git tag list. Python 3.9+, standard library."""
import argparse
from datetime import date, datetime
from pathlib import Path
import re
import subprocess
from zoneinfo import ZoneInfo

ROOT = Path(__file__).resolve().parents[1]
CHANNELS = ("stable", "alpha", "beta", "rc")
PATTERN = re.compile(
    r"v([0-9]{4})\.([0-9]{2})\.([0-9]{2})"
    r"(?:\.([2-9]|[1-9][0-9]+)|-(alpha|beta|rc)\.([1-9][0-9]*))?"
)


def today():
    return datetime.now(ZoneInfo("Asia/Shanghai")).date()


def parse(tag):
    match = PATTERN.fullmatch(tag)
    if not match or len(tag) > 100:
        raise ValueError(f"Invalid CalVer tag: {tag!r}")
    year, month, day, stable, channel, preview = match.groups()
    return date(int(year), int(month), int(day)), channel or "stable", int(stable or preview or 1)


def next_tag(tags, channel, day):
    if channel not in CHANNELS:
        raise ValueError("Unknown release channel")
    number = 1
    for tag in tags:
        try:
            stamp, kind, ordinal = parse(tag)
        except ValueError:
            continue  # Retain historical tags without counting them.
        if (stamp, kind) == (day, channel):
            number = max(number, ordinal + 1)
    base = "v" + day.isoformat().replace("-", ".")
    if channel == "stable":
        return base if number == 1 else f"{base}.{number}"
    return f"{base}-{channel}.{number}"


def verify(tag, tags, day):
    expected = next_tag(tags, parse(tag)[1], day)
    if tag != expected:
        raise ValueError(f"Expected {expected}, got {tag}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    command = parser.add_mutually_exclusive_group(required=True)
    command.add_argument("--next", choices=CHANNELS)
    command.add_argument("--prepare", choices=CHANNELS)
    command.add_argument("--check", metavar="TAG")
    args = parser.parse_args()
    tags = subprocess.check_output(["git", "tag", "--list", "v*"], text=True, cwd=ROOT).splitlines()
    day = today()
    tag = args.check or next_tag(tags, args.next or args.prepare, day)
    verify(tag, tags, day)
    if args.prepare:
        pending = ROOT / "changelog/pending.md"
        if not pending.is_file() or not pending.read_text(encoding="utf-8").strip():
            parser.error("Write user-facing release notes in changelog/pending.md first")
        notes = ROOT / f"changelog/{tag[1:]}.md"
        if notes.exists():
            parser.error(f"{notes.name} already exists")
        set_version(tag[1:])
        pending.rename(notes)
    if not args.next:
        notes = ROOT / f"changelog/{tag[1:]}.md"
        if not notes.is_file() or not notes.read_text(encoding="utf-8").strip():
            parser.error(f"Missing notes for {tag}")
        check_version(tag[1:])
    print(tag)


def set_version(version):
    path = ROOT / "gradle.properties"
    text, count = re.subn(r"^version=.*$", "version=" + version, path.read_text(), flags=re.MULTILINE)
    if count != 1:
        raise ValueError("Expected exactly one version in gradle.properties")
    path.write_text(text)


def check_version(version):
    text = (ROOT / "gradle.properties").read_text()
    if re.findall(r"^version=(.*)$", text, re.MULTILINE) != [version]:
        raise ValueError("Inconsistent project version")


if __name__ == "__main__":
    main()
