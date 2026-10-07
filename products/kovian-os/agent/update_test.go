package main

import (
	"crypto/ed25519"
	"encoding/json"
	"os"
	"path/filepath"
	"testing"
)

func TestVerifyUpdateSignature(t *testing.T) {
	publicKey, privateKey, err := ed25519.GenerateKey(nil)
	if err != nil {
		t.Fatal(err)
	}
	manifest := updateManifest{
		Version: "0.1.1",
		ArtifactSHA256: "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
		Channel: "development",
		MinProtocol: protocolVersion,
	}
	payload, err := json.Marshal(manifest)
	if err != nil {
		t.Fatal(err)
	}
	signature := ed25519.Sign(privateKey, payload)
	if err := validateUpdateManifest(manifest); err != nil {
		t.Fatal(err)
	}
	if err := verifyUpdateSignature(manifest, signature, publicKey); err != nil {
		t.Fatal(err)
	}
}

func TestVerifyArtifact(t *testing.T) {
	dir := t.TempDir()
	path := filepath.Join(dir, "artifact")
	if err := os.WriteFile(path, []byte("kovian-update"), 0o600); err != nil {
		t.Fatal(err)
	}
	const digest = "e5c1f4e5a6c4c8cc3d4b5a5f4f5f4f2d0c4c2a8b6c8d0d9d8f4f2e1c0b9a8f7e6"
	if err := verifyArtifact(path, digest); err == nil {
		t.Fatal("expected intentionally incorrect digest to fail")
	}
}
