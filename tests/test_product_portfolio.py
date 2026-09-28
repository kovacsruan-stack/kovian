import json
import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]
EXPECTED_PRODUCT_IDS = {
    "kovian-gestao",
    "kovian-fitness",
    "kovian-finance",
    "kovi-ai",
    "kovian-crm",
    "kovian-agenda",
    "kovian-marketing",
    "kovian-academy",
    "kovian-store",
    "kovian-people",
    "kovian-business",
    "kovian-analytics",
    "kovian-marketplace",
    "kovi-codex",
    "kovian-social-media",
    "kovian-os",
}


class ProductPortfolioTests(unittest.TestCase):
    def test_portfolio_documentation_names_sixteen_product_tracks(self):
        doc = (ROOT / "docs/PRODUCT_PORTFOLIO_16.md").read_text(encoding="utf-8")
        listed = set(re.findall(r"`([a-z][a-z0-9-]+)`\s*\|", doc))
        self.assertEqual(listed, EXPECTED_PRODUCT_IDS)

    def test_json_registry_contains_sixteen_products_plus_control_plane(self):
        catalog = json.loads((ROOT / "registry/products.json").read_text(encoding="utf-8"))
        products = catalog["products"]
        ids = [item["id"] for item in products]
        self.assertEqual(len(ids), len(set(ids)))
        self.assertEqual(set(ids) - {"kovian"}, EXPECTED_PRODUCT_IDS)
        self.assertIn("kovian", ids)

    def test_yaml_registry_has_same_sixteen_product_tracks(self):
        # Keep this check dependency-free; the Ruby validator parses and cross-checks YAML.
        source = (ROOT / "registry/products.yaml").read_text(encoding="utf-8")
        ids = set(re.findall(r"^  ([a-z][a-z0-9-]+):", source, re.MULTILINE))
        self.assertEqual(ids - {"kovian"}, EXPECTED_PRODUCT_IDS)
        self.assertIn("  kovian:", source)


    def test_integration_contract_references_resolve_and_ids_are_unique(self):
        integrations_source = (ROOT / "registry/integrations.yaml").read_text(encoding="utf-8")
        contracts_source = (ROOT / "registry/contracts.yaml").read_text(encoding="utf-8")
        integration_ids = re.findall(r"^\\s*- \\{ id: ([^,}\\s]+)", integrations_source, re.MULTILINE)
        contract_ids = re.findall(r"^\\s*- \\{ id: ([^,}\\s]+)", contracts_source, re.MULTILINE)
        references = re.findall(r"\\bcontract: ([^,}\\s]+)", integrations_source)
        self.assertEqual(len(integration_ids), len(set(integration_ids)))
        self.assertEqual(len(contract_ids), len(set(contract_ids)))
        self.assertTrue(references)
        self.assertLessEqual(set(references), set(contract_ids))

    def test_product_inventory_document_explains_production_gate(self):
        doc = (ROOT / "docs/PRODUCT_PORTFOLIO_16.md").read_text(encoding="utf-8")
        for required in (
            "does not, by itself, certify production readiness",
            "tenant isolation",
            "backup/restore",
            "A failed, missing or stale CI result is not a passing release gate",
        ):
            self.assertIn(required, doc)


if __name__ == "__main__":
    unittest.main()
