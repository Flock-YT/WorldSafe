from datetime import date, datetime, timezone
from pathlib import Path
import sys
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import calver


class CalendarTest(unittest.TestCase):
    day = date(2026, 12, 31)
    base = "v2026.12.31"

    def test_daily_sequence(self):
        tags = ["v1.2.3", "v26.12.31", self.base + "-rc.5"]
        for i in range(1, 12):
            tag = self.base if i == 1 else self.base + "." + str(i)
            self.assertEqual(calver.next_tag(tags, "stable", self.day), tag)
            tags.insert(0, tag)
        self.assertEqual(calver.next_tag(tags, "stable", date(2027, 1, 1)), "v2027.01.01")

    def test_preview_sequences(self):
        tags = [self.base]
        for kind in ("alpha", "beta", "rc"):
            for i in (1, 2):
                tag = calver.next_tag(tags, kind, self.day)
                self.assertEqual(tag, f"{self.base}-{kind}.{i}")
                tags.append(tag)
        self.assertEqual(calver.next_tag(tags, "stable", self.day), self.base + ".2")

    def test_calendar_and_syntax(self):
        self.assertEqual(calver.parse("v2028.02.29"), (date(2028, 2, 29), "stable", 1))
        for tag in ("v2026.02.29", "v2026.13.01", "v2026.1.01", "v1.2.3", "2026.12.31",
                    "v2026-12-31", self.base + ".1", self.base + ".0", self.base + ".02",
                    self.base + "-beta.0", self.base + "-rc.01", self.base + ".2-alpha.1"):
            with self.subTest(tag=tag), self.assertRaises(ValueError):
                calver.parse(tag)

    def test_duplicate_gap_and_stale(self):
        for tag in (self.base, self.base + ".3", "v2026.12.30", "v2027.01.01"):
            with self.subTest(tag=tag), self.assertRaises(ValueError):
                calver.verify(tag, [self.base], self.day)

    def test_beijing_midnight(self):
        for hour, expected in ((15, self.day), (16, date(2027, 1, 1))):
            with patch.object(calver, "datetime") as clock:
                clock.now.side_effect = datetime(2026, 12, 31, hour, tzinfo=timezone.utc).astimezone
                self.assertEqual(calver.today(), expected)


if __name__ == "__main__":
    unittest.main()
