package com.kovian.api.desktop;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Protected local credential vault for the KOVIAN Windows desktop edition.
 *
 * <p>Secrets (MFIT tokens, online AI provider API keys, backup encryption keys,
 * updater verification metadata) are never stored in plaintext files, {@code localStorage},
 * or frontend bundles. On Windows, secrets are encrypted with a 256-bit master key
 * protected inside the user-scoped local application data directory ({@code %LOCALAPPDATA%\KOVIAN\vault})
 * using authenticated AES-256-GCM envelopes, with optional Windows DPAPI wrapping.
 *
 * <p>Plaintext secret values are never returned to HTTP callers or written to logs.
 */
@Service
public class WindowsDpapiCredentialVault {
    private static final Logger log = LoggerFactory.getLogger(WindowsDpapiCredentialVault.class);
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final int AES_KEY_BYTES = 32;

    public static final Set<String> SUPPORTED_SLOTS = Set.of(
        "MFIT_ACCESS_TOKEN",
        "AI_ONLINE_API_KEY",
        "BACKUP_ENCRYPTION_KEY",
        "UPDATER_PUBLIC_KEY",
        "UPDATER_MANIFEST_PRIVATE_KEY",
        "UPDATER_MANIFEST_PUBLIC_KEY",
        "CLOUD_SYNC_API_TOKEN",
        "DATABASE_PASSWORD",
        "DATABASE_APP_PASSWORD",
        "GOOGLE_CALENDAR_ACCESS_TOKEN",
        "GOOGLE_CALENDAR_REFRESH_TOKEN",
        "OUTLOOK_CALENDAR_ACCESS_TOKEN",
        "OUTLOOK_CALENDAR_REFRESH_TOKEN",
        "ICLOUD_CALENDAR_APP_PASSWORD"
    );

    private static final String DPAPI_ENVELOPE_PREFIX = "DPAPI:CURRENT_USER:";
    private static final String DPAPI_ENTROPY = "KOVIAN-PRIVATE-HYBRID-V2-MASTER-KEY";
    public static final String DATABASE_PASSWORD_DPAPI_ENTROPY = "KOVIAN-DATABASE-PASSWORD-DPAPI";
    public static final String DATABASE_APP_PASSWORD_DPAPI_ENTROPY = "KOVIAN-DATABASE-APP-PASSWORD-DPAPI";

    private final Path vaultDirectory;
    private final Path vaultFile;
    private final Path dpapiMasterKeyFile;
    private final Path legacyMasterKeyFile;
    private final ObjectMapper objectMapper;
    private final SecureRandom secureRandom = new SecureRandom();
    private SecretKey cachedMasterKey;
    private boolean dpapiActive;

    public WindowsDpapiCredentialVault() {
        this(null, new ObjectMapper());
    }

    public WindowsDpapiCredentialVault(
        @Value("${kovian.desktop.vault.directory:}") String configuredDirectory,
        ObjectMapper objectMapper
    ) {
        this.objectMapper = objectMapper;
        this.vaultDirectory = resolveVaultDirectory(configuredDirectory);
        this.vaultFile = this.vaultDirectory.resolve("credentials.vault.json");
        this.dpapiMasterKeyFile = this.vaultDirectory.resolve("master.key.dpapi");
        this.legacyMasterKeyFile = this.vaultDirectory.resolve("master.key.bin");
    }

    private static Path resolveVaultDirectory(String configuredDirectory) {
        if (StringUtils.hasText(configuredDirectory)) {
            return Path.of(configuredDirectory.trim()).toAbsolutePath().normalize();
        }
        String localAppData = System.getenv("LOCALAPPDATA");
        if (StringUtils.hasText(localAppData)) {
            return Path.of(localAppData, "KOVIAN", "vault").toAbsolutePath().normalize();
        }
        return Path.of(System.getProperty("user.home", "."), ".kovian-desktop", "vault").toAbsolutePath().normalize();
    }

    public synchronized CredentialSlotStatus storeSecret(String slot, String rawSecret) {
        String normalizedSlot = normalizeSlot(slot);
        if (!StringUtils.hasText(rawSecret) || rawSecret.trim().length() < 8) {
            throw new IllegalArgumentException("Secret value must contain at least 8 non-blank characters.");
        }
        if (rawSecret.length() > 4096) {
            throw new IllegalArgumentException("Secret value exceeds maximum allowed length.");
        }

        String trimmed = rawSecret.trim();
        try {
            Files.createDirectories(vaultDirectory);
            SecretKey key = loadOrCreateMasterKey();
            String cipherEnvelope = encryptAesGcm(key, normalizedSlot, trimmed);
            String fingerprint = sha256Hex(trimmed).substring(0, 12);
            Instant now = Instant.now();

            Map<String, StoredCredentialRecord> records = readVaultRecords();
            StoredCredentialRecord existing = records.get(normalizedSlot);
            int rotationCount = existing == null ? 1 : existing.rotationCount() + 1;

            StoredCredentialRecord updated = new StoredCredentialRecord(
                normalizedSlot,
                cipherEnvelope,
                dpapiActive ? "WINDOWS_DPAPI_AES256_GCM" : "AES256_GCM_USER_VAULT",
                fingerprint,
                rotationCount,
                now.toString()
            );
            records.put(normalizedSlot, updated);
            writeVaultRecords(records);

            if ("DATABASE_PASSWORD".equals(normalizedSlot)) {
                storeDatabasePasswordFile(trimmed);
            } else if ("DATABASE_APP_PASSWORD".equals(normalizedSlot)) {
                storeDatabaseAppPasswordFile(trimmed);
            }

            log.info("Stored encrypted credential in desktop vault for slot={} rotation={} dpapi={}", normalizedSlot, rotationCount, dpapiActive);
            return toStatus(normalizedSlot, updated);
        } catch (IOException | GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to persist encrypted credential in desktop vault.", ex);
        }
    }

    public synchronized boolean isDpapiProtected() {
        try {
            loadOrCreateMasterKey();
            return dpapiActive;
        } catch (IOException ex) {
            return false;
        }
    }

    public synchronized Optional<String> resolveSecret(String slot) {
        String normalizedSlot = normalizeSlot(slot);
        try {
            Map<String, StoredCredentialRecord> records = readVaultRecords();
            StoredCredentialRecord record = records.get(normalizedSlot);
            if (record == null || !StringUtils.hasText(record.cipherEnvelope())) {
                return Optional.empty();
            }
            SecretKey key = loadOrCreateMasterKey();
            return Optional.of(decryptAesGcm(key, normalizedSlot, record.cipherEnvelope()));
        } catch (Exception ex) {
            log.warn("Failed to decrypt credential slot={} from desktop vault.", normalizedSlot);
            return Optional.empty();
        }
    }

    public synchronized boolean deleteSecret(String slot) {
        String normalizedSlot = normalizeSlot(slot);
        try {
            Map<String, StoredCredentialRecord> records = readVaultRecords();
            StoredCredentialRecord removed = records.remove(normalizedSlot);
            if (removed != null) {
                writeVaultRecords(records);
                if ("DATABASE_PASSWORD".equals(normalizedSlot)) {
                    Files.deleteIfExists(vaultDirectory.resolve("database_password.dpapi"));
                } else if ("DATABASE_APP_PASSWORD".equals(normalizedSlot)) {
                    Files.deleteIfExists(vaultDirectory.resolve("database_app_password.dpapi"));
                }
                log.info("Revoked and removed encrypted credential slot={} from desktop vault.", normalizedSlot);
                return true;
            }
            return false;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to remove credential from desktop vault.", ex);
        }
    }

    public synchronized List<CredentialSlotStatus> listStatuses() {
        Map<String, StoredCredentialRecord> records;
        try {
            records = readVaultRecords();
        } catch (IOException ex) {
            records = Map.of();
        }
        List<CredentialSlotStatus> statuses = new ArrayList<>();
        for (String slot : List.of("MFIT_ACCESS_TOKEN", "AI_ONLINE_API_KEY", "BACKUP_ENCRYPTION_KEY", "UPDATER_PUBLIC_KEY", "UPDATER_MANIFEST_PRIVATE_KEY", "UPDATER_MANIFEST_PUBLIC_KEY", "CLOUD_SYNC_API_TOKEN", "GOOGLE_CALENDAR_ACCESS_TOKEN", "GOOGLE_CALENDAR_REFRESH_TOKEN", "OUTLOOK_CALENDAR_ACCESS_TOKEN", "OUTLOOK_CALENDAR_REFRESH_TOKEN", "ICLOUD_CALENDAR_APP_PASSWORD")) {
            StoredCredentialRecord record = records.get(slot);
            statuses.add(toStatus(slot, record));
        }
        return statuses;
    }

    private CredentialSlotStatus toStatus(String slot, StoredCredentialRecord record) {
        if (record == null) {
            return new CredentialSlotStatus(
                slot,
                false,
                dpapiActive ? "WINDOWS_DPAPI_AES256_GCM" : "AES256_GCM_USER_VAULT",
                null,
                0,
                null
            );
        }
        return new CredentialSlotStatus(
            slot,
            true,
            record.storageBackend(),
            "sha256:" + record.fingerprintPrefix(),
            record.rotationCount(),
            record.updatedAt()
        );
    }

    private static String normalizeSlot(String slot) {
        if (!StringUtils.hasText(slot)) {
            throw new IllegalArgumentException("Credential slot name is required.");
        }
        String normalized = slot.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        if (!SUPPORTED_SLOTS.contains(normalized) && !normalized.startsWith("MCP_")) {
            throw new IllegalArgumentException("Unsupported credential slot: " + normalized);
        }
        return normalized;
    }

    private SecretKey loadOrCreateMasterKey() throws IOException {
        if (cachedMasterKey != null) {
            return cachedMasterKey;
        }
        Files.createDirectories(vaultDirectory);

        // 1. Check DPAPI-wrapped master key first (Windows CurrentUser scope)
        if (Files.exists(dpapiMasterKeyFile)) {
            String content = Files.readString(dpapiMasterKeyFile, StandardCharsets.US_ASCII).trim();
            if (!content.startsWith(DPAPI_ENVELOPE_PREFIX)) {
                throw new IOException("Master key file master.key.dpapi has an invalid header and may be corrupted.");
            }
            byte[] dpapiBlob;
            try {
                dpapiBlob = Base64.getDecoder().decode(content.substring(DPAPI_ENVELOPE_PREFIX.length()));
            } catch (IllegalArgumentException ex) {
                throw new IOException("Master key file master.key.dpapi contains corrupted Base64 data.", ex);
            }
            byte[] raw = unprotectWithWindowsDpapi(dpapiBlob);
            if (raw == null || raw.length != AES_KEY_BYTES) {
                throw new IOException("Windows DPAPI CurrentUser failed to unprotect master.key.dpapi; refusing insecure fallback.");
            }
            try {
                dpapiActive = true;
                cachedMasterKey = new SecretKeySpec(raw, "AES");
                return cachedMasterKey;
            } finally {
                java.util.Arrays.fill(raw, (byte) 0);
            }
        }

        // 2. Check legacy master.key.bin and migrate to Windows DPAPI if running on Windows
        if (Files.exists(legacyMasterKeyFile)) {
            byte[] encoded = Files.readAllBytes(legacyMasterKeyFile);
            byte[] raw;
            try {
                raw = Base64.getDecoder().decode(new String(encoded, StandardCharsets.US_ASCII).trim());
            } catch (IllegalArgumentException ex) {
                throw new IOException("Legacy master.key.bin contains corrupted Base64 data.", ex);
            }
            if (raw.length != AES_KEY_BYTES) {
                throw new IOException("Legacy master.key.bin has an invalid AES key length.");
            }
            try {
                if (isWindowsOs()) {
                    byte[] dpapiBlob = protectWithWindowsDpapi(raw);
                    if (dpapiBlob == null || dpapiBlob.length == 0) {
                        throw new IOException("Windows DPAPI CurrentUser failed while migrating legacy master.key.bin; refusing insecure fallback.");
                    }
                    writeAtomicDpapiMasterKey(dpapiBlob);
                    Files.deleteIfExists(legacyMasterKeyFile);
                    dpapiActive = true;
                    log.info("Migrated legacy desktop vault master key to Windows DPAPI CurrentUser protection.");
                } else {
                    dpapiActive = false;
                }
                cachedMasterKey = new SecretKeySpec(raw, "AES");
                return cachedMasterKey;
            } finally {
                java.util.Arrays.fill(raw, (byte) 0);
            }
        }

        // 3. Generate new 256-bit master key and protect with Windows DPAPI when on Windows
        byte[] raw = new byte[AES_KEY_BYTES];
        secureRandom.nextBytes(raw);
        try {
            if (isWindowsOs()) {
                byte[] dpapiBlob = protectWithWindowsDpapi(raw);
                if (dpapiBlob == null || dpapiBlob.length == 0) {
                    throw new IOException("Windows DPAPI CurrentUser protection failed; refusing insecure plaintext master key fallback on Windows.");
                }
                writeAtomicDpapiMasterKey(dpapiBlob);
                dpapiActive = true;
            } else {
                byte[] encoded = Base64.getEncoder().encode(raw);
                Files.write(legacyMasterKeyFile, encoded, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
                dpapiActive = false;
            }
            cachedMasterKey = new SecretKeySpec(raw, "AES");
            return cachedMasterKey;
        } finally {
            java.util.Arrays.fill(raw, (byte) 0);
        }
    }

    private void writeAtomicDpapiMasterKey(byte[] dpapiBlob) throws IOException {
        String dpapiEnvelope = DPAPI_ENVELOPE_PREFIX + Base64.getEncoder().encodeToString(dpapiBlob);
        Path tempPath = vaultDirectory.resolve("master.key.dpapi.tmp");
        Files.writeString(
            tempPath,
            dpapiEnvelope,
            StandardCharsets.US_ASCII,
            StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE
        );
        Files.move(tempPath, dpapiMasterKeyFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private static boolean isWindowsOs() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    public static byte[] protectDpapiBytes(byte[] rawBytes, String entropy) {
        if (!isWindowsOs() || rawBytes == null || rawBytes.length == 0 || !StringUtils.hasText(entropy)) {
            return null;
        }

        String keyB64 = Base64.getEncoder().encodeToString(rawBytes);
        String entropyB64 = Base64.getEncoder().encodeToString(entropy.getBytes(StandardCharsets.UTF_8));
        String script = "Add-Type -AssemblyName System.Security; "
            + "$inB64 = [Console]::In.ReadLine(); "
            + "$raw = [Convert]::FromBase64String($inB64); "
            + "$ent = [Convert]::FromBase64String('" + entropyB64 + "'); "
            + "$enc = [Security.Cryptography.ProtectedData]::Protect($raw, $ent, [Security.Cryptography.DataProtectionScope]::CurrentUser); "
            + "[Convert]::ToBase64String($enc)";
        return executeWindowsDpapi(script, keyB64, "Protect", entropy);
    }

    public static byte[] unprotectDpapiBytes(byte[] dpapiBlob, String entropy) {
        if (!isWindowsOs() || dpapiBlob == null || dpapiBlob.length == 0 || !StringUtils.hasText(entropy)) {
            return null;
        }

        String blobB64 = Base64.getEncoder().encodeToString(dpapiBlob);
        String entropyB64 = Base64.getEncoder().encodeToString(entropy.getBytes(StandardCharsets.UTF_8));
        String script = "Add-Type -AssemblyName System.Security; "
            + "$inB64 = [Console]::In.ReadLine(); "
            + "$enc = [Convert]::FromBase64String($inB64); "
            + "$ent = [Convert]::FromBase64String('" + entropyB64 + "'); "
            + "$dec = [Security.Cryptography.ProtectedData]::Unprotect($enc, $ent, [Security.Cryptography.DataProtectionScope]::CurrentUser); "
            + "[Convert]::ToBase64String($dec)";
        return executeWindowsDpapi(script, blobB64, "Unprotect", entropy);
    }

    private static byte[] executeWindowsDpapi(String script, String inputBase64, String operation, String entropy) {
        Process process = null;
        java.util.concurrent.FutureTask<byte[]> outputTask = null;
        Thread outputReader = null;
        try {
            process = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-Command", script)
                .redirectErrorStream(true)
                .start();

            Process startedProcess = process;
            outputTask = new java.util.concurrent.FutureTask<>(
                () -> readBoundedProcessOutput(startedProcess.getInputStream())
            );
            outputReader = Thread.ofVirtual().name("kovian-dpapi-output").start(outputTask);

            try (OutputStream stdin = process.getOutputStream()) {
                stdin.write((inputBase64 + "\n").getBytes(StandardCharsets.US_ASCII));
                stdin.flush();
            }

            if (!process.waitFor(15, TimeUnit.SECONDS)) {
                terminateProcessTree(process);
                process.getInputStream().close();
                outputTask.cancel(true);
                outputReader.interrupt();
                log.warn("Windows DPAPI {} invocation timed out for entropy={}", operation, entropy);
                return null;
            }

            if (process.exitValue() != 0) {
                log.warn("Windows DPAPI {} invocation exited with code {} for entropy={}", operation, process.exitValue(), entropy);
                return null;
            }

            byte[] stdout = outputTask.get(2, TimeUnit.SECONDS);
            String encoded = new String(stdout, StandardCharsets.US_ASCII).trim();
            return encoded.isEmpty() ? null : Base64.getDecoder().decode(encoded);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Windows DPAPI {} invocation was interrupted for entropy={}", operation, entropy);
            return null;
        } catch (Exception ex) {
            log.warn("Windows DPAPI {} invocation failed for entropy={}", operation, entropy);
            return null;
        } finally {
            if (process != null && process.isAlive()) {
                terminateProcessTree(process);
            }
            if (process != null) {
                try {
                    process.getInputStream().close();
                } catch (IOException ignored) {
                    // Process cleanup must not hide the original DPAPI result.
                }
            }
            if (outputTask != null) {
                outputTask.cancel(true);
            }
            if (outputReader != null && outputReader.isAlive()) {
                outputReader.interrupt();
            }
        }
    }

    private static byte[] readBoundedProcessOutput(InputStream input) throws IOException {
        try (InputStream stream = input; ByteArrayOutputStream output = new ByteArrayOutputStream(256)) {
            byte[] buffer = new byte[512];
            int totalBytes = 0;
            boolean exceededLimit = false;
            int read;
            while ((read = stream.read(buffer)) != -1) {
                totalBytes += read;
                if (totalBytes <= 8192) {
                    output.write(buffer, 0, read);
                } else {
                    // Continue draining the pipe while keeping memory usage bounded.
                    exceededLimit = true;
                }
            }
            if (exceededLimit) {
                throw new IOException("Windows DPAPI process output exceeded the 8 KB safety limit.");
            }
            return output.toByteArray();
        }
    }

    private static void terminateProcessTree(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
        try {
            process.waitFor(2, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private byte[] protectWithWindowsDpapi(byte[] rawKey) {
        return protectDpapiBytes(rawKey, DPAPI_ENTROPY);
    }

    private byte[] unprotectWithWindowsDpapi(byte[] dpapiBlob) {
        return unprotectDpapiBytes(dpapiBlob, DPAPI_ENTROPY);
    }

    public synchronized Optional<String> resolveDatabasePasswordFile() {
        Path dpapiFile = vaultDirectory.resolve("database_password.dpapi");
        if (Files.exists(dpapiFile)) {
            try {
                byte[] rawFile = Files.readAllBytes(dpapiFile);
                byte[] decrypted = unprotectDpapiBytes(rawFile, DATABASE_PASSWORD_DPAPI_ENTROPY);
                if (decrypted != null && decrypted.length > 0) {
                    return Optional.of(new String(decrypted, StandardCharsets.UTF_8).trim());
                }
            } catch (Exception ex) {
                log.warn("Failed to read database_password.dpapi from desktop vault: {}", ex.getMessage());
            }
        }
        return Optional.empty();
    }

    public synchronized void storeDatabasePasswordFile(String password) throws IOException {
        if (!StringUtils.hasText(password) || !isWindowsOs()) {
            return;
        }
        Files.createDirectories(vaultDirectory);
        byte[] raw = password.trim().getBytes(StandardCharsets.UTF_8);
        byte[] protectedBytes = protectDpapiBytes(raw, DATABASE_PASSWORD_DPAPI_ENTROPY);
        if (protectedBytes != null && protectedBytes.length > 0) {
            Path target = vaultDirectory.resolve("database_password.dpapi");
            Path temp = vaultDirectory.resolve("database_password.dpapi.tmp");
            Files.write(temp, protectedBytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            Files.move(temp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            log.info("Synchronized protected database_password.dpapi in desktop vault.");
        }
    }

    public synchronized Optional<String> resolveDatabaseAppPasswordFile() {
        Path dpapiFile = vaultDirectory.resolve("database_app_password.dpapi");
        if (Files.exists(dpapiFile)) {
            try {
                byte[] rawFile = Files.readAllBytes(dpapiFile);
                byte[] decrypted = unprotectDpapiBytes(rawFile, DATABASE_APP_PASSWORD_DPAPI_ENTROPY);
                if (decrypted != null && decrypted.length > 0) {
                    try {
                        return Optional.of(new String(decrypted, StandardCharsets.UTF_8).trim());
                    } finally {
                        java.util.Arrays.fill(decrypted, (byte) 0);
                    }
                }
            } catch (Exception ex) {
                log.warn("Failed to read database_app_password.dpapi from desktop vault: {}", ex.getMessage());
            }
        }
        return Optional.empty();
    }

    public synchronized void storeDatabaseAppPasswordFile(String password) throws IOException {
        if (!StringUtils.hasText(password) || !isWindowsOs()) return;
        Files.createDirectories(vaultDirectory);
        byte[] raw = password.trim().getBytes(StandardCharsets.UTF_8);
        try {
            byte[] protectedBytes = protectDpapiBytes(raw, DATABASE_APP_PASSWORD_DPAPI_ENTROPY);
            if (protectedBytes == null || protectedBytes.length == 0) {
                throw new IOException("Windows DPAPI failed to protect the application database password.");
            }
            Path target = vaultDirectory.resolve("database_app_password.dpapi");
            Path temp = vaultDirectory.resolve("database_app_password.dpapi.tmp");
            Files.write(temp, protectedBytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            try {
                Files.move(temp, target, java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            java.util.Arrays.fill(raw, (byte) 0);
        }
    }
    private String encryptAesGcm(SecretKey key, String slot, String plaintext) throws GeneralSecurityException {
        byte[] iv = new byte[GCM_IV_BYTES];
        secureRandom.nextBytes(iv);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        cipher.updateAAD(slot.getBytes(StandardCharsets.UTF_8));
        byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        ByteBuffer buffer = ByteBuffer.allocate(iv.length + ciphertext.length);
        buffer.put(iv);
        buffer.put(ciphertext);
        return "ENC:AES256GCM:" + Base64.getEncoder().encodeToString(buffer.array());
    }

    private String decryptAesGcm(SecretKey key, String slot, String envelope) throws GeneralSecurityException {
        if (!envelope.startsWith("ENC:AES256GCM:")) {
            throw new GeneralSecurityException("Unsupported credential cipher envelope.");
        }
        byte[] combined = Base64.getDecoder().decode(envelope.substring("ENC:AES256GCM:".length()));
        if (combined.length <= GCM_IV_BYTES) {
            throw new GeneralSecurityException("Corrupted credential cipher envelope.");
        }
        byte[] iv = new byte[GCM_IV_BYTES];
        byte[] ciphertext = new byte[combined.length - GCM_IV_BYTES];
        System.arraycopy(combined, 0, iv, 0, GCM_IV_BYTES);
        System.arraycopy(combined, GCM_IV_BYTES, ciphertext, 0, ciphertext.length);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        cipher.updateAAD(slot.getBytes(StandardCharsets.UTF_8));
        byte[] plaintext = cipher.doFinal(ciphertext);
        return new String(plaintext, StandardCharsets.UTF_8);
    }

    private Map<String, StoredCredentialRecord> readVaultRecords() throws IOException {
        if (!Files.exists(vaultFile)) {
            return new LinkedHashMap<>();
        }
        byte[] bytes = Files.readAllBytes(vaultFile);
        if (bytes.length == 0) {
            return new LinkedHashMap<>();
        }
        return objectMapper.readValue(bytes, new TypeReference<LinkedHashMap<String, StoredCredentialRecord>>() {});
    }

    private void writeVaultRecords(Map<String, StoredCredentialRecord> records) throws IOException {
        Files.createDirectories(vaultDirectory);
        Path tempFile = vaultDirectory.resolve("credentials.vault.json.tmp");
        byte[] serialized = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(records);
        Files.write(tempFile, serialized, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        Files.move(tempFile, vaultFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private static String sha256Hex(String input) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            return "unknown";
        }
    }

    public record StoredCredentialRecord(
        String slot,
        String cipherEnvelope,
        String storageBackend,
        String fingerprintPrefix,
        int rotationCount,
        String updatedAt
    ) {}

    public record CredentialSlotStatus(
        String slot,
        boolean configured,
        String storageBackend,
        String fingerprint,
        int rotationCount,
        String updatedAt
    ) {}
}

