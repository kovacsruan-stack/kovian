import json
import re
import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
REGISTRY_PATH = ROOT / "registry" / "products.json"


class ProductRegistryTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.registry = json.loads(REGISTRY_PATH.read_text(encoding="utf-8"))
        cls.products = cls.registry["products"]

    def test_registry_is_versioned_and_has_sixteen_unique_products(self):
        self.assertEqual(self.registry["schemaVersion"], 1)
        self.assertEqual(len(self.products), 16)
        ids = [product["id"] for product in self.products]
        self.assertEqual(len(ids), len(set(ids)))

    def test_product_records_have_valid_status_and_repository_shape(self):
        allowed_statuses = {"active", "planned", "beta", "deprecated"}
        for product in self.products:
            with self.subTest(product=product.get("id")):
                self.assertRegex(product["id"], r"^[a-z0-9]+(?:-[a-z0-9]+)*$")
                self.assertIn(product["status"], allowed_statuses)
                repository = product["repository"]
                if repository is not None:
                    self.assertRegex(repository, r"^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
                if product["status"] == "active":
                    self.assertIsNotNone(repository)

    def test_canonical_domain_repositories_are_preserved(self):
        by_id = {product["id"]: product for product in self.products}
        expected = {
            "kovi-ai": "kovacsruan-stack/kovi-ai",
            "kovian-fitness": "kovacsruan-stack/kovian-fitness",
            "kovian-finance": "kovacsruan-stack/kovian-finance",
        }
        for product_id, repository in expected.items():
            with self.subTest(product=product_id):
                self.assertEqual(by_id[product_id]["repository"], repository)


if __name__ == "__main__":
    unittest.main()
