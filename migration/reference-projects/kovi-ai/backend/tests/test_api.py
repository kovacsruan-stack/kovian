from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health_endpoint_reports_service_and_version():
    response = client.get("/health")

    assert response.status_code == 200
    assert response.json() == {
        "status": "ok",
        "service": "kovi-ai-api",
        "version": app.version,
    }


def test_versioned_api_info_is_available():
    response = client.get("/api/v1")

    assert response.status_code == 200
    assert response.json() == {
        "service": "Kovi-AI",
        "api_version": "v1",
        "status": "foundation",
    }
