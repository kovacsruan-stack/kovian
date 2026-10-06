package main

import (
	"bufio"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"log"
	"net"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"
)

type response struct {
	Status string `json:"status"`
	Time   string `json:"time"`
}

func main() {
	addr := getenv("KOVIAN_OS_AGENT_ADDR", "127.0.0.1:8787")
	version := getenv("KOVIAN_OS_VERSION", "development")
	socketPath := controlSocketPath()

	controlListener, err := listenControlSocket(socketPath)
	if err != nil {
		log.Fatalf("control plane startup failed: %v", err)
	}
	defer func() {
		_ = controlListener.Close()
		_ = os.Remove(socketPath)
	}()

	stop := make(chan os.Signal, 1)
	signal.Notify(stop, syscall.SIGINT, syscall.SIGTERM)
	defer signal.Stop(stop)

	go serveControlPlane(controlListener, version)

	mux := http.NewServeMux()
	mux.HandleFunc("/healthz", func(w http.ResponseWriter, _ *http.Request) {
		writeJSON(w, http.StatusOK, response{Status: "ok", Time: time.Now().UTC().Format(time.RFC3339)})
	})
	mux.HandleFunc("/readyz", func(w http.ResponseWriter, _ *http.Request) {
		writeJSON(w, http.StatusOK, response{Status: "ready", Time: time.Now().UTC().Format(time.RFC3339)})
	})
	mux.HandleFunc("/version", func(w http.ResponseWriter, _ *http.Request) {
		writeJSON(w, http.StatusOK, map[string]string{"version": version})
	})

	server := &http.Server{
		Addr:              addr,
		Handler:           mux,
		ReadHeaderTimeout: 5 * time.Second,
		ReadTimeout:       10 * time.Second,
		WriteTimeout:      10 * time.Second,
		IdleTimeout:       30 * time.Second,
	}

	go func() {
		<-stop
		ctx, cancel := contextWithTimeout(5 * time.Second)
		defer cancel()
		_ = server.Shutdown(ctx)
		_ = controlListener.Close()
	}()

	log.Printf("kovian-os-agent listening on %s; control socket %s", addr, socketPath)
	if err := server.ListenAndServe(); err != nil && !errors.Is(err, http.ErrServerClosed) {
		log.Fatal(err)
	}
}

func serveControlPlane(listener net.Listener, version string) {
	for {
		conn, err := listener.Accept()
		if err != nil {
			if errors.Is(err, net.ErrClosed) {
				return
			}
			log.Printf("control plane accept failed: %v", err)
			continue
		}
		go handleControlConnection(conn, version)
	}
}

func handleControlConnection(conn net.Conn, version string) {
	defer conn.Close()
	_ = conn.SetDeadline(time.Now().Add(10 * time.Second))

	decoder := json.NewDecoder(bufio.NewReader(io.LimitReader(conn, 64*1024)))
	encoder := json.NewEncoder(conn)

	var req controlRequest
	if err := decoder.Decode(&req); err != nil {
		_ = encoder.Encode(controlResponse{
			Version: protocolVersion,
			OK:      false,
			Error:   &apiError{Code: "invalid_json", Message: "request must be valid JSON"},
		})
		return
	}
	if err := validateRequest(req); err != nil {
		_ = encoder.Encode(controlResponse{
			Version: protocolVersion,
			ID:      req.ID,
			OK:      false,
			Error:   &apiError{Code: "invalid_request", Message: err.Error()},
		})
		return
	}

	var data any
	switch req.Action {
	case "health.read":
		data = response{Status: "ok", Time: time.Now().UTC().Format(time.RFC3339)}
	case "version.read":
		data = map[string]string{"version": version}
	case "checkpoint.read":
		data = map[string]string{"status": "not_initialized"}
	default:
		panic("validated action missing implementation")
	}

	_ = encoder.Encode(controlResponse{
		Version: protocolVersion,
		ID:      req.ID,
		OK:      true,
		Data:    data,
	})
}

func contextWithTimeout(timeout time.Duration) (context.Context, context.CancelFunc) {
	return context.WithTimeout(context.Background(), timeout)
}

func getenv(key, fallback string) string {
	if value := os.Getenv(key); value != "" {
		return value
	}
	return fallback
}

func writeJSON(w http.ResponseWriter, status int, value any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(value)
}
