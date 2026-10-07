package main

import (
	"crypto/ed25519"
	"crypto/sha256"
	"encoding/hex"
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
	data := []byte("kovian-update")
	if err := os.WriteFile(path, data, 0o600); err != nil {
		t.Fatal(err)
	}
	digest := sha256.Sum256(data)
	expected := hex.EncodeToString(digest[:])
	if err := verifyArtifact(path, expected); err != nil {
		t.Fatalf("verifyArtifact() error = %v", err)
	}
	if err := verifyArtifact(path, "0000000000000000000000000000000000000000000000000000000000000000"); err == nil {
		t.Fatal("expected digest mismatch")
	}
}
