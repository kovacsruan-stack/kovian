import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]
FEATURES = {
    "kovian-agenda": ("AgendaBookings", "AgendaBookings.tsx"),
    "kovian-crm": ("CRMWorkspace", "CRMWorkspace.tsx"),
    "kovian-store": ("StoreCatalog", "StoreCatalog.tsx"),
    "kovian-academy": ("AcademyCourses", "AcademyCourses.tsx"),
    "kovian-marketing": ("MarketingCampaigns", "MarketingCampaigns.tsx"),
    "kovian-people": ("PeopleDirectory", "PeopleDirectory.tsx"),
    "kovian-business": ("BusinessGoals", "BusinessGoals.tsx"),
    "kovian-analytics": ("MetricsBoard", "MetricsBoard.tsx"),
    "kovian-social-media": ("SocialCalendar", "SocialCalendar.tsx"),
    "kovian-marketplace": ("PartnerDirectory", "PartnerDirectory.tsx"),
    "kovi-codex": ("EngineeringBoard", "EngineeringBoard.tsx"),
    "kovian-os": ("Organizations", "Organizations.tsx"),
}


class ProductFeatureModuleTests(unittest.TestCase):
    def test_feature_components_are_wired_into_product_apps(self):
        for product, (component, filename) in FEATURES.items():
            with self.subTest(product=product):
                app = (ROOT / "products" / product / "src" / "App.tsx").read_text(encoding="utf-8")
                self.assertIn(f'import {component} from "./{component}"', app)
                self.assertRegex(app, rf"<{component}\s*/>")
                self.assertNotIn("WorkspaceRecords", app)

    def test_feature_modules_have_local_persistence_and_export(self):
        for product, (_, filename) in FEATURES.items():
            with self.subTest(product=product):
                source = (ROOT / "products" / product / "src" / filename).read_text(encoding="utf-8")
                self.assertIn("localStorage.getItem", source)
                self.assertIn("localStorage.setItem", source)
                self.assertIn("URL.createObjectURL", source)
                self.assertIn("JSON.stringify", source)
                self.assertIn("useMemo", source)
                self.assertIn("confirm(", source)


    def test_workspace_records_support_safe_editing_across_products(self):
        for product in FEATURES:
            with self.subTest(product=product):
                source = (ROOT / "products" / product / "src" / "WorkspaceRecords.tsx").read_text(encoding="utf-8")
                self.assertIn("const [editingId, setEditingId]", source)
                self.assertIn("setRecords(current => current.map(record => record.id === editingId", source)
                self.assertIn("Salvar alterações", source)
                self.assertIn("Cancelar edição", source)
                self.assertIn("(!editingId && records.length >= 10_000)", source)


    def test_agenda_supports_editing_without_self_conflict(self):
        source = (ROOT / "products" / "kovian-agenda" / "src" / "AgendaBookings.tsx").read_text(encoding="utf-8")
        self.assertIn("const [editingId, setEditingId]", source)
        self.assertIn("x.id !== editingId && x.startsAt === startsAt", source)
        self.assertIn("Agendamento atualizado.", source)
        self.assertIn("Cancelar edição", source)


    def test_crm_supports_editing_existing_leads(self):
        source = (ROOT / "products" / "kovian-crm" / "src" / "CRMWorkspace.tsx").read_text(encoding="utf-8")
        self.assertIn("const [editingId,setEditingId]", source)
        self.assertIn("Lead atualizado.", source)
        self.assertIn("setEditingId(x.id)", source)
        self.assertIn("Cancelar edição", source)


if __name__ == "__main__":
    unittest.main()
