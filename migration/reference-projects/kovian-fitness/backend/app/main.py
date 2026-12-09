import os

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from .auth_routes import router as auth_router
from .group_session_routes import router as group_session_router
from .student_routes import router as student_router
from .training_routes import router as training_router

app = FastAPI(
    title="KOVIAN Fitness API",
    version="0.1.0",
    description="Studio operations, student management, training, and scheduling.",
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
app.include_router(student_router)
app.include_router(training_router)
app.include_router(group_session_router)


@app.get("/health", tags=["operations"])
def health() -> dict[str, str]:
    return {"status": "ok", "service": "kovian-fitness-api", "version": app.version}


@app.get("/api/v1", tags=["operations"])
def api_info() -> dict[str, str]:
    return {"service": "KOVIAN Fitness", "api_version": "v1", "status": "foundation"}
