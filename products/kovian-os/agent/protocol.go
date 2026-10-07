package main

import (
	"encoding/json"
	"errors"
	"fmt"
	"net"
	"os"
	"path/filepath"
	"strings"
)

const (
	defaultSocketPath = "/run/kovian/agent.sock"
	protocolVersion   = "1"
)

var allowedActions = map[string]struct{}{
	"health.read":     {},
	"version.read":    {},
	"checkpoint.read": {},
	"checkpoint.create": {},
}

type controlRequest struct {
	Version string          `json:"version"`
	ID      string          `json:"id"`
	Action  string          `json:"action"`
	Payload json.RawMessage `json:"payload,omitempty"`
}

type controlResponse struct {
	Version string    `json:"version"`
	ID      string    `json:"id"`
	OK      bool      `json:"ok"`
	Error   *apiError `json:"error,omitempty"`
	Data    any       `json:"data,omitempty"`
}

type apiError struct {
	Code    string `json:"code"`
	Message string `json:"message"`
}

func controlSocketPath() string {
	if value := os.Getenv("KOVIAN_OS_SOCKET_PATH"); value != "" {
		return value
	}
	return defaultSocketPath
}

func validateRequest(req controlRequest) error {
	if req.Version != protocolVersion {
		return fmt.Errorf("unsupported protocol version %q", req.Version)
	}
	if strings.TrimSpace(req.ID) == "" || len(req.ID) > 128 {
		return errors.New("request id must contain 1-128 characters")
	}
	if strings.TrimSpace(req.Action) == "" {
		return errors.New("action is required")
	}
	if _, ok := allowedActions[req.Action]; !ok {
		return fmt.Errorf("action %q is not permitted", req.Action)
	}
	return nil
}

func listenControlSocket(path string) (net.Listener, error) {
	if err := os.MkdirAll(filepath.Dir(path), 0o750); err != nil {
		return nil, fmt.Errorf("create socket directory: %w", err)
	}
	if err := os.Remove(path); err != nil && !os.IsNotExist(err) {
		return nil, fmt.Errorf("remove stale socket: %w", err)
	}
	listener, err := net.Listen("unix", path)
	if err != nil {
		return nil, fmt.Errorf("listen on control socket: %w", err)
	}
	if err := os.Chmod(path, 0o660); err != nil {
		_ = listener.Close()
		_ = os.Remove(path)
		return nil, fmt.Errorf("secure control socket: %w", err)
	}
	return listener, nil
}
