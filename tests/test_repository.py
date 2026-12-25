import ast
import io
import json
from pathlib import Path
import re
import runpy
import tokenize
import unittest


ROOT = Path(__file__).resolve().parents[1]


class RepositoryTest(unittest.TestCase):
    def test_python_discovery_and_indentation(self):
        for directory in ("tests", "fabric/tests", "scripts"):
            for path in (ROOT / directory).rglob("*.py"):
                source = path.read_text(encoding="utf-8")
                with self.subTest(path=path):
                    stack = [""]
                    for token in tokenize.generate_tokens(io.StringIO(source).readline):
                        if token.type == tokenize.INDENT:
                            self.assertEqual(stack[-1] + "    ", token.string, token.start)
                            stack.append(token.string)
                        elif token.type == tokenize.DEDENT:
                            stack.pop()
                    for node in ast.walk(ast.parse(source)):
                        if isinstance(node, ast.ClassDef) and any(
                            getattr(base, "id", None) == "TestCase" or getattr(base, "attr", None) == "TestCase"
                            for base in node.bases
                        ):
                            self.assertIn(path.parent, (ROOT / "tests", ROOT / "fabric/tests"))
                            self.assertTrue(path.match("test_*.py"))

    def test_fabric_lock_matches_explicit_release_list(self):
        releases = runpy.run_path(str(ROOT / "scripts/lock-fabric-versions.py"))["VERSIONS"]
        lock = json.loads((ROOT / "fabric/versions.lock.json").read_text())
        self.assertEqual(list(releases), [target["minecraft"] for target in lock["targets"]])

    def test_installation_tables_match_locked_runtime_requirements(self):
        lock = json.loads((ROOT / "fabric/versions.lock.json").read_text())
        ranges = []
        for target in lock["targets"]:
            game, java = target["minecraft"], target["java"]
            if not ranges or ranges[-1][2] != java:
                ranges.append([game, game, java])
            else:
                ranges[-1][1] = game
        for guide in ("README.md", "README_CN.md"):
            with self.subTest(guide=guide):
                content = (ROOT / guide).read_text(encoding="utf-8")
                rows = re.findall(r"^\| ([\d.]+)(?:[–～]([\d.]+))? \| (\d+) \|$", content, re.M)
                self.assertEqual(ranges, [[lo, hi or lo, int(java)] for lo, hi, java in rows])
                self.assertRegex(content, r"Loader\s+\**" + re.escape(lock["minimumLoader"]) + r"\b")
