package main

import (
	"encoding/json"
	"errors"
	"fmt"
	"os"
	"path/filepath"
	"strings"
	"time"
)

const defaultStateDir = "/var/lib/kovian"

type checkpoint struct {
	ID        string          `json:"id"`
	CreatedAt string          `json:"created_at"`
	Name      string          `json:"name"`
	Payload   json.RawMessage `json:"payload,omitempty"`
}

func stateDir() string {
	if value := os.Getenv("KOVIAN_OS_STATE_DIR"); value != "" {
		return value
	}
	return defaultStateDir
}

func checkpointPath() string {
	return filepath.Join(stateDir(), "checkpoints", "current.json")
}

func createCheckpoint(name string, payload json.RawMessage) (checkpoint, error) {
	name = strings.TrimSpace(name)
	if name == "" || len(name) > 128 {
		return checkpoint{}, errors.New("checkpoint name must contain 1-128 characters")
	}
	if !json.Valid(payload) {
		return checkpoint{}, errors.New("checkpoint payload must be valid JSON")
	}

	cp := checkpoint{
		ID:        fmt.Sprintf("cp-%d", time.Now().UTC().UnixNano()),
		CreatedAt: time.Now().UTC().Format(time.RFC3339Nano),
		Name:      name,
		Payload:   append(json.RawMessage(nil), payload...),
	}
	encoded, err := json.MarshalIndent(cp, "", "  ")
	if err != nil {
		return checkpoint{}, fmt.Errorf("encode checkpoint: %w", err)
	}

	dir := filepath.Dir(checkpointPath())
	if err := os.MkdirAll(dir, 0o750); err != nil {
		return checkpoint{}, fmt.Errorf("create checkpoint directory: %w", err)
	}
	tmp, err := os.CreateTemp(dir, ".checkpoint-*.tmp")
	if err != nil {
		return checkpoint{}, fmt.Errorf("create checkpoint temp file: %w", err)
	}
	tmpName := tmp.Name()
	defer os.Remove(tmpName)

	if err := tmp.Chmod(0o600); err != nil {
		_ = tmp.Close()
		return checkpoint{}, fmt.Errorf("secure checkpoint temp file: %w", err)
	}
	if _, err := tmp.Write(encoded); err != nil {
		_ = tmp.Close()
		return checkpoint{}, fmt.Errorf("write checkpoint: %w", err)
	}
	if err := tmp.Sync(); err != nil {
		_ = tmp.Close()
		return checkpoint{}, fmt.Errorf("sync checkpoint: %w", err)
	}
	if err := tmp.Close(); err != nil {
		return checkpoint{}, fmt.Errorf("close checkpoint: %w", err)
	}
	if err := os.Rename(tmpName, checkpointPath()); err != nil {
		return checkpoint{}, fmt.Errorf("commit checkpoint: %w", err)
	}
	return cp, nil
}

func readCheckpoint() (checkpoint, error) {
	content, err := os.ReadFile(checkpointPath())
	if err != nil {
		if errors.Is(err, os.ErrNotExist) {
			return checkpoint{}, os.ErrNotExist
		}
		return checkpoint{}, fmt.Errorf("read checkpoint: %w", err)
	}
	var cp checkpoint
	if err := json.Unmarshal(content, &cp); err != nil {
		return checkpoint{}, fmt.Errorf("decode checkpoint: %w", err)
	}
	return cp, nil
}
