import json
import os
import tempfile
import unittest
import urllib.error
from pathlib import Path
from unittest.mock import patch

from scripts import generate_release_matrix as release_matrix


class ReleaseMatrixTests(unittest.TestCase):
    def test_registry_contains_all_required_repositories(self):
        repositories = release_matrix.load_repositories()
        self.assertFalse(release_matrix.REQUIRED - repositories.keys())
        for repo_id in release_matrix.REQUIRED:
            self.assertTrue(repositories[repo_id]["github"])
            self.assertTrue(repositories[repo_id]["validationBranch"])

    def test_inaccessible_repository_writes_blocked_diagnostic(self):
        registry = "\n".join(
            f"  - {{ id: {repo_id}, github: example/{repo_id}, kind: domain, branch: main }}"
            for repo_id in sorted(release_matrix.REQUIRED)
        ) + "\n"

        def fake_get_json(url, token):
            if "/repos/example/kovi-ai/" in url:
                raise urllib.error.HTTPError(url, 404, "Not Found", {}, None)
            if "/actions/runs?" in url:
                return {"workflow_runs": [{
                    "id": 123, "status": "completed", "conclusion": "success",
                    "head_sha": "sha-1", "html_url": "https://example.invalid/run/123",
                }]}
            return {"object": {"sha": "sha-1"}}

        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            registry_path = root / "registry" / "repositories.yaml"
            registry_path.parent.mkdir(parents=True)
            registry_path.write_text(registry, encoding="utf-8")
            with (
                patch.object(release_matrix, "ROOT", root),
                patch.object(release_matrix, "REGISTRY", registry_path),
                patch.object(release_matrix, "get_json", side_effect=fake_get_json),
                patch.dict(os.environ, {"GITHUB_TOKEN": "test-token"}),
            ):
                self.assertEqual(release_matrix.main(), 1)
            report = json.loads((root / "artifacts" / "release-matrix.json").read_text(encoding="utf-8"))

        self.assertEqual(report["status"], "blocked")
        self.assertIn("kovi-ai", report["blockedRepositories"])
        self.assertIn("HTTP 404", report["repositories"]["example/kovi-ai"]["error"])
        self.assertIn("KOVIAN_RELEASE_TOKEN", report["remediation"])


if __name__ == "__main__":
    unittest.main()
