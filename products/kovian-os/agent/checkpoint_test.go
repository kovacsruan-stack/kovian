package main

import (
	"bytes"
	"encoding/json"
	"os"
	"path/filepath"
	"testing"
)

func TestCheckpointRoundTripIsAtomic(t *testing.T) {
	dir := t.TempDir()
	t.Setenv("KOVIAN_OS_STATE_DIR", dir)

	payload := json.RawMessage(`{"channel":"development","revision":"abc123"}`)
	created, err := createCheckpoint("before-update", payload)
	if err != nil {
		t.Fatalf("createCheckpoint() error = %v", err)
	}

	got, err := readCheckpoint()
	if err != nil {
		t.Fatalf("readCheckpoint() error = %v", err)
	}
	if got.ID != created.ID || got.Name != created.Name {
		t.Fatalf("checkpoint mismatch: got %#v want %#v", got, created)
	}

	var wantCompact, gotCompact bytes.Buffer
	if err := json.Compact(&wantCompact, payload); err != nil {
		t.Fatalf("compact expected payload: %v", err)
	}
	if err := json.Compact(&gotCompact, got.Payload); err != nil {
		t.Fatalf("compact stored payload: %v", err)
	}
	if !bytes.Equal(gotCompact.Bytes(), wantCompact.Bytes()) {
		t.Fatalf("payload = %s, want %s", got.Payload, payload)
	}

	info, err := os.Stat(filepath.Join(dir, "checkpoints", "current.json"))
	if err != nil {
		t.Fatalf("stat checkpoint: %v", err)
	}
	if got, want := info.Mode().Perm(), os.FileMode(0o600); got != want {
		t.Fatalf("checkpoint permissions = %o, want %o", got, want)
	}
}

func TestCreateCheckpointRejectsInvalidPayload(t *testing.T) {
	t.Setenv("KOVIAN_OS_STATE_DIR", t.TempDir())
	if _, err := createCheckpoint("invalid", json.RawMessage(`{broken`)); err == nil {
		t.Fatal("expected invalid payload error")
	}
}
