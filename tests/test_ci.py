import io
from pathlib import Path
import subprocess
import sys
import unittest
from unittest.mock import patch, call

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import ci


class CiTest(unittest.TestCase):
    def test_only_network_failures_are_retried(self):
        error = "Could not GET a dependency. Received status code 429 from server"
        for reason in ("Received status code 503 from server", "Read timed out", "Connection reset"):
            self.assertTrue(ci.transient_failure("Could not GET a dependency. " + reason))
        for reason in ("Compilation failed", "There were failing tests", "Foo.java:3: error:"):
            self.assertFalse(ci.transient_failure(error + "\n" + reason))
        self.assertFalse(ci.transient_failure("Could not GET a dependency. Received status code 404 from server"))
        with patch.object(subprocess, "Popen") as popen, patch("time.sleep") as sleep, patch("sys.stdout"):
            process = popen.return_value.__enter__.return_value
            process.returncode = 1
            process.stdout = [error]
            self.assertEqual(1, ci.run("bukkitBuild")[0])
            self.assertEqual([call(30), call(90)], sleep.call_args_list)
            self.assertEqual(3, popen.call_count)
            process.stdout = io.StringIO("Compilation failed")
            self.assertEqual(1, ci.run("bukkitBuild")[0])
            self.assertEqual(4, popen.call_count)
