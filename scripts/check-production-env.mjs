#!/usr/bin/env node
import process from "node:process";

const required = [
  "KOVIAN_DATABASE_URL",
  "KOVIAN_DATABASE_USERNAME",
  "KOVIAN_DATABASE_PASSWORD",
  "KOVIAN_FLYWAY_DATABASE_USERNAME",
  "KOVIAN_FLYWAY_DATABASE_PASSWORD",
  "KOVIAN_OIDC_ISSUER_URI",
  "KOVIAN_API_AUDIENCE",
  "KOVIAN_CORS_ALLOWED_ORIGINS",
];
const errors = [];
const present = (key) => typeof process.env[key] === "string" && process.env[key].trim() !== "";
for (const key of required) if (!present(key)) errors.push(`Missing required variable: ${key}`);

if (present("KOVIAN_DATABASE_URL")) {
  const raw = process.env.KOVIAN_DATABASE_URL.trim();
  if (!raw.startsWith("jdbc:postgresql://")) {
    errors.push("KOVIAN_DATABASE_URL must be a PostgreSQL JDBC URL.");
  } else {
    try {
      const parsed = new URL(raw.slice("jdbc:".length));
      if (!parsed.hostname || !parsed.pathname || parsed.pathname === "/") errors.push("KOVIAN_DATABASE_URL must include a database host and name.");
      if (parsed.username || parsed.password) errors.push("KOVIAN_DATABASE_URL must not embed credentials.");
      const sslmodes = parsed.searchParams.getAll("sslmode");
      const sslmode = sslmodes[0];
      if (sslmodes.length !== 1 || !["require", "verify-ca", "verify-full"].includes(sslmode ?? "")) {
        errors.push("KOVIAN_DATABASE_URL must require TLS (sslmode=require, verify-ca, or verify-full).");
      }
    } catch {
      errors.push("KOVIAN_DATABASE_URL is not a valid JDBC URL.");
    }
  }
}

for (const key of ["KOVIAN_OIDC_ISSUER_URI"]) {
  if (!present(key)) continue;
  try {
    const issuer = new URL(process.env[key]);
    if (issuer.protocol !== "https:" || issuer.username || issuer.password || issuer.search || issuer.hash) {
      errors.push(`${key} must be an HTTPS issuer URL without credentials, query, or fragment.`);
    }
  } catch {
    errors.push(`${key} must be a valid HTTPS URL.`);
  }
}

if (present("KOVIAN_API_AUDIENCE") && /[,\s]/.test(process.env.KOVIAN_API_AUDIENCE.trim())) {
  errors.push("KOVIAN_API_AUDIENCE must be one non-empty audience value.");
}

if (present("KOVIAN_CORS_ALLOWED_ORIGINS")) {
  const origins = process.env.KOVIAN_CORS_ALLOWED_ORIGINS.split(",").map((value) => value.trim());
  if (!origins.length || origins.some((origin) => !origin)) errors.push("CORS origin list contains an empty entry.");
  for (const origin of origins) {
    try {
      const parsed = new URL(origin);
      if (parsed.protocol !== "https:" || parsed.origin !== origin || parsed.username || parsed.password) {
        errors.push("Every production CORS entry must be an exact HTTPS origin without path, credentials, query, or fragment.");
        break;
      }
    } catch {
      errors.push("Every production CORS entry must be a valid HTTPS origin.");
      break;
    }
  }
}

if (present("KOVIAN_FLYWAY_DATABASE_USERNAME")
    && present("KOVIAN_DATABASE_USERNAME")
    && process.env.KOVIAN_FLYWAY_DATABASE_USERNAME.trim().toLowerCase()
      === process.env.KOVIAN_DATABASE_USERNAME.trim().toLowerCase()) {
  errors.push("Runtime database user must differ from the Flyway migration user.");
}

for (const key of [
  "KOVIAN_API_DOCS_ENABLED",
  "KOVIAN_GEMINI_ENABLED",
  "KOVIAN_EMAIL_ENABLED",
  "KOVIAN_STRIPE_LIVE_BILLING_ENABLED",
]) {
  if (Object.hasOwn(process.env, key) && process.env[key].trim().toLowerCase() !== "false") {
    errors.push(`${key} must be false for the initial production release gate.`);
  }
}

if (errors.length) {
  console.error("KOVIAN_PRODUCTION_PREFLIGHT_FAILED");
  for (const error of errors) console.error(`- ${error}`);
  process.exitCode = 1;
} else {
  console.log("KOVIAN_PRODUCTION_PREFLIGHT_PASSED");
  console.log("Required configuration shape is valid; this does not verify provider connectivity, credentials, database grants, or tenant isolation.");
}
