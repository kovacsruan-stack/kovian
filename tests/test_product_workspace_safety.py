import pathlib
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]
WORKSPACES = [
    "products/kovi-codex/src/WorkspaceRecords.tsx",
    "products/kovian-academy/src/WorkspaceRecords.tsx",
    "products/kovian-agenda/src/WorkspaceRecords.tsx",
    "products/kovian-analytics/src/WorkspaceRecords.tsx",
    "products/kovian-business/src/WorkspaceRecords.tsx",
    "products/kovian-crm/src/WorkspaceRecords.tsx",
    "products/kovian-marketing/src/WorkspaceRecords.tsx",
    "products/kovian-marketplace/src/WorkspaceRecords.tsx",
    "products/kovian-os/src/WorkspaceRecords.tsx",
    "products/kovian-people/src/WorkspaceRecords.tsx",
    "products/kovian-social-media/src/WorkspaceRecords.tsx",
    "products/kovian-store/src/WorkspaceRecords.tsx",
]


class ProductWorkspaceSafetyTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.sources = [(path, (ROOT / path).read_text(encoding="utf-8")) for path in WORKSPACES]

    def test_all_product_workspaces_share_the_same_safety_implementation(self):
        self.assertEqual(len(self.sources), 12)
        self.assertEqual(len({source for _, source in self.sources}), 1)

    def test_invalid_local_storage_is_not_overwritten_automatically(self):
        for path, source in self.sources:
            with self.subTest(path=path):
                self.assertIn("if (!ready || !storageWritable) return", source)
                self.assertIn("O armazenamento original foi preservado e não será sobrescrito", source)
                self.assertIn("setRecoveryText(savedRaw)", source)
                self.assertIn("Number.isFinite(Date.parse(item.createdAt))", source)
                self.assertIn("if (!storageWritable)", source)
                self.assertIn("window.confirm", source)
                self.assertIn("disabled={!name.trim() || !storageWritable}", source)

    def test_recovery_import_is_all_or_nothing_and_keeps_existing_ids(self):
        for path, source in self.sources:
            with self.subTest(path=path):
                self.assertIn("if (incoming.length !== parsed.records.length)", source)
                self.assertIn("if (!byId.has(record.id)) byId.set(record.id, record)", source)
                self.assertIn("O arquivo excede o limite de 10.000 registros.", source)
                self.assertIn("backup contém IDs duplicados", source)
                self.assertIn("mergedIds.size > 10_000", source)
                self.assertIn("records.length >= 10_000", source)
                self.assertNotIn("return Array.from(byId.values()).sort((a, b) => b.createdAt.localeCompare(a.createdAt)).slice(0, 1_000)", source)

    def test_csv_export_guards_against_spreadsheet_formulas(self):
        for path, source in self.sources:
            with self.subTest(path=path):
                self.assertIn("const formulaLike = /^[=+@\\t\\r]/.test(trimmed)", source)
                self.assertIn("const safe = formulaLike ? \"'\" + raw : raw", source)


if __name__ == "__main__":
    unittest.main()
