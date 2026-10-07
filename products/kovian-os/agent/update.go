package main

import (
	"crypto/ed25519"
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"errors"
	"fmt"
	"os"
	"path/filepath"
	"strings"
)

type updateManifest struct {
	Version       string `json:"version"`
	ArtifactSHA256 string `json:"artifact_sha256"`
	Channel       string `json:"channel"`
	MinProtocol   string `json:"min_protocol"`
}

func validateUpdateManifest(manifest updateManifest) error {
	if strings.TrimSpace(manifest.Version) == "" {
		return errors.New("version is required")
	}
	if len(manifest.ArtifactSHA256) != sha256.Size*2 {
		return errors.New("artifact_sha256 must be a 64-character hex digest")
	}
	if _, err := hex.DecodeString(manifest.ArtifactSHA256); err != nil {
		return errors.New("artifact_sha256 must be hexadecimal")
	}
	if strings.TrimSpace(manifest.Channel) == "" {
		return errors.New("channel is required")
	}
	if manifest.MinProtocol != protocolVersion {
		return fmt.Errorf("manifest requires unsupported protocol %q", manifest.MinProtocol)
	}
	return nil
}

func verifyUpdateSignature(manifest updateManifest, signature []byte, publicKey ed25519.PublicKey) error {
	if len(publicKey) != ed25519.PublicKeySize {
		return errors.New("invalid update public key")
	}
	canonical, err := json.Marshal(manifest)
	if err != nil {
		return fmt.Errorf("encode manifest: %w", err)
	}
	if !ed25519.Verify(publicKey, canonical, signature) {
		return errors.New("update signature verification failed")
	}
	return nil
}

func verifyArtifact(path, expectedSHA256 string) error {
	file, err := os.Open(path)
	if err != nil {
		return fmt.Errorf("open update artifact: %w", err)
	}
	defer file.Close()

	hash := sha256.New()
	buffer := make([]byte, 1024*1024)
	for {
		n, readErr := file.Read(buffer)
		if n > 0 {
			_, _ = hash.Write(buffer[:n])
		}
		if errors.Is(readErr, os.ErrClosed) {
			return readErr
		}
		if readErr != nil {
			if errors.Is(readErr, os.ErrNotExist) {
				return readErr
			}
			break
		}
	}
	actual := hex.EncodeToString(hash.Sum(nil))
	if !strings.EqualFold(actual, expectedSHA256) {
		return fmt.Errorf("artifact digest mismatch: got %s want %s", actual, expectedSHA256)
	}
	return nil
}

func stageUpdate(path, version string) (string, error) {
	if strings.TrimSpace(version) == "" || filepath.Base(version) != version {
		return "", errors.New("invalid update version")
	}
	if _, err := os.Stat(path); err != nil {
		return "", fmt.Errorf("stage source unavailable: %w", err)
	}
	dir := filepath.Join(stateDir(), "updates", version)
	if err := os.MkdirAll(dir, 0o750); err != nil {
		return "", fmt.Errorf("create update staging directory: %w", err)
	}
	target := filepath.Join(dir, "artifact")
	input, err := os.Open(path)
	if err != nil {
		return "", fmt.Errorf("open staged source: %w", err)
	}
	defer input.Close()
	output, err := os.OpenFile(target, os.O_CREATE|os.O_WRONLY|os.O_TRUNC, 0o600)
	if err != nil {
		return "", fmt.Errorf("create staged artifact: %w", err)
	}
	_, copyErr := io.Copy(output, input)
	syncErr := output.Sync()
	closeErr := output.Close()
	if copyErr != nil {
		return "", fmt.Errorf("stage artifact: %w", copyErr)
	}
	if syncErr != nil {
		return "", fmt.Errorf("sync staged artifact: %w", syncErr)
	}
	if closeErr != nil {
		return "", fmt.Errorf("close staged artifact: %w", closeErr)
	}
	return target, nil
}
