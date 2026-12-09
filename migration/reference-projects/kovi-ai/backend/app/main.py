import os

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from .auth_routes import router as auth_router
from .conversation_routes import router as conversation_router

app = FastAPI(
    title="Kovi-AI API",
    version="0.1.0",
    description="AI conversations, tool authorization, agent execution, and automation orchestration.",
)

cors_origins = [
    origin.strip()
    for origin in os.getenv("CORS_ORIGINS", "").split(",")
    if origin.strip()
]

app.add_middleware(
    CORSMiddleware,
    allow_origins=cors_origins,
    allow_credentials=True,
    allow_methods=["GET", "POST", "PUT", "PATCH", "DELETE"],
    allow_headers=["Authorization", "Content-Type"],
)

app.include_router(auth_router)
app.include_router(conversation_router)


@app.get("/health", tags=["operations"])
def health() -> dict[str, str]:
    return {"status": "ok", "service": "kovi-ai-api", "version": app.version}


@app.get("/api/v1", tags=["operations"])
def api_info() -> dict[str, str]:
    return {"service": "Kovi-AI", "api_version": "v1", "status": "foundation"}
