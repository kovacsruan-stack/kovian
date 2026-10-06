package main

import (
	"os"
	"path/filepath"
	"testing"
)

func TestValidateRequest(t *testing.T) {
	tests := []struct {
		name string
		req  controlRequest
		want bool
	}{
		{"valid", controlRequest{Version: protocolVersion, ID: "1", Action: "health.read"}, true},
		{"wrong version", controlRequest{Version: "99", ID: "1", Action: "health.read"}, false},
		{"missing id", controlRequest{Version: protocolVersion, Action: "health.read"}, false},
		{"unknown action", controlRequest{Version: protocolVersion, ID: "1", Action: "system.shell"}, false},
	}
	for _, tt := range tests {
		t.Run(tt.name, func(t *testing.T) {
			if got := validateRequest(tt.req) == nil; got != tt.want {
				t.Fatalf("validateRequest() = %v, want %v", got, tt.want)
			}
		})
	}
}

func TestListenControlSocketSecuresPath(t *testing.T) {
	dir := t.TempDir()
	path := filepath.Join(dir, "agent.sock")
	listener, err := listenControlSocket(path)
	if err != nil {
		t.Fatalf("listenControlSocket() error = %v", err)
	}
	defer listener.Close()
	defer os.Remove(path)

	info, err := os.Stat(path)
	if err != nil {
		t.Fatalf("stat socket: %v", err)
	}
	if got, want := info.Mode().Perm(), os.FileMode(0o660); got != want {
		t.Fatalf("socket permissions = %o, want %o", got, want)
	}
}
