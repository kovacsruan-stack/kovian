package com.kovian.api.desktop;

import jakarta.annotation.PostConstruct;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Governed KOVIAN Auto Update service for Windows Desktop (Tauri 2) and Hybrid V2 compatibility.
 *
 * <p>Enforces:
 * <ul>
 *   <li>HTTPS-only release manifests and installer artifacts</li>
 *   <li>Cryptographic signature verification (Ed25519 X.509 public key) and SHA-256 integrity check</li>
 *   <li>Anti-downgrade protection (rejects targetVersion &lt; installedVersion)</li>
 *   <li>Cross-layer version compatibility (Desktop, Frontend, Backend, API Contract, Flyway DB Schema)</li>
 *   <li>Independent update cycles (Desktop Updater never mutates remote database schemas directly)</li>
 *   <li>Active-session protection (refuses immediate restart during critical operations)</li>
 *   <li>Atomic state &amp; history persistence with failure recovery</li>
 * </ul>
 */
@Service
public class KovianAutoUpdateService {
    private static final Logger log = LoggerFactory.getLogger(KovianAutoUpdateService.class);
    private static final Pattern SEMVER_PATTERN = Pattern.compile(
        "^v?(\\d+)\\.(\\d+)\\.(\\d+)(?:-([0-9A-Za-z.-]+))?$"
    );
    private static final Pattern SHA256_HEX_PATTERN = Pattern.compile("^[0-9a-fA-F]{64}$");

    public static final String CURRENT_DESKTOP_VERSION = "1.0.1";
    public static final String CURRENT_FRONTEND_VERSION = "1.0.1";
    public static final String CURRENT_BACKEND_VERSION = "1.0.1";
    public static final String CURRENT_API_CONTRACT_VERSION = "2026-11-v2";
    public static final int CURRENT_DATABASE_SCHEMA_VERSION = 38;
    public static final String DEFAULT_MINISIGN_PUBLIC_KEY =
        "dW50cnVzdGVkIGNvbW1lbnQ6IG1pbmlzaWduIHB1YmxpYyBrZXk6IDc2NUY1QUM5RDg3RDlGQjEKUldTeG4zM1l5VnBmZGhzYlBERG42bjZOTjdNdUxxS1lCc1hSb1JWemlmQTB3UWtIMzVaOElMbWgK";
    public static final String DEFAULT_MANIFEST_ENDPOINT =
        "http://127.0.0.1:18741/api/updates/tauri";

    private final WindowsDpapiCredentialVault credentialVault;
    private final ObjectMapper objectMapper;
    private final DataSource dataSource;
    private final Path updateDirectory;
    private final Path stateFile;
    private final Path historyFile;
    private final Path stagingDirectory;
    private final String configuredPublicKeyBase64;
    private final String configuredManifestEndpoint;
    private Integer mockDatabaseSchemaVersion = null;

    @Autowired
    public KovianAutoUpdateService(
        WindowsDpapiCredentialVault credentialVault,
        ObjectMapper objectMapper,
        @Autowired(required = false) DataSource dataSource,
        @Value("${kovian.desktop.updater.directory:}") String configuredDirectory,
        @Value("${kovian.desktop.updater.public-key:}") String configuredPublicKeyBase64,
        @Value("${kovian.desktop.updater.endpoint:}") String configuredManifestEndpoint
    ) {
        this.credentialVault = credentialVault;
        this.objectMapper = objectMapper;
        this.dataSource = dataSource;
        this.updateDirectory = resolveUpdateDirectory(configuredDirectory);
        this.stateFile = this.updateDirectory.resolve("update-state.v1.json");
        this.historyFile = this.updateDirectory.resolve("update-history.v1.json");
        this.stagingDirectory = this.updateDirectory.resolve("staging");
        this.configuredPublicKeyBase64 = configuredPublicKeyBase64 == null ? "" : configuredPublicKeyBase64.trim();
        this.configuredManifestEndpoint = configuredManifestEndpoint == null ? "" : configuredManifestEndpoint.trim();
    }

    public KovianAutoUpdateService(
        WindowsDpapiCredentialVault credentialVault,
        ObjectMapper objectMapper,
        String configuredDirectory,
        String configuredPublicKeyBase64,
        String configuredManifestEndpoint
    ) {
        this(credentialVault, objectMapper, null, configuredDirectory, configuredPublicKeyBase64, configuredManifestEndpoint);
    }

    @PostConstruct
    public void init() {
        if (credentialVault != null && resolveSigningPublicKey().isEmpty()) {
            try {
                credentialVault.storeSecret("UPDATER_PUBLIC_KEY", DEFAULT_MINISIGN_PUBLIC_KEY);
                log.info("Initialized default updater public key in DPAPI credential vault.");
            } catch (Exception ex) {
                log.debug("Could not store default updater public key in vault: {}", ex.getMessage());
            }
        }
    }

    void setMockDatabaseSchemaVersion(Integer version) {
        this.mockDatabaseSchemaVersion = version;
    }

    public OptionalInt resolveCurrentDatabaseSchemaVersion() {
        if (mockDatabaseSchemaVersion != null) {
            return OptionalInt.of(mockDatabaseSchemaVersion);
        }
        if (dataSource == null) {
            // Without a live database connection, schema compatibility is unknown.
            // Never assume the newest schema: updates must fail closed.
            return OptionalInt.empty();
        }
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                 "SELECT version FROM flyway_schema_history WHERE success = true AND version IS NOT NULL ORDER BY installed_rank DESC LIMIT 1"
             )) {
            if (rs.next()) {
                String ver = rs.getString(1);
                if (StringUtils.hasText(ver)) {
                    int parsed = Integer.parseInt(ver.replaceAll("[^0-9]", ""));
                    return OptionalInt.of(parsed);
                }
            }
        } catch (Exception ex) {
            log.warn("Could not query flyway_schema_history: {}", ex.getMessage());
        }
        return OptionalInt.empty();
    }

    private static Path resolveUpdateDirectory(String configuredDirectory) {
        if (StringUtils.hasText(configuredDirectory)) {
            return Path.of(configuredDirectory.trim()).toAbsolutePath().normalize();
        }
        String localAppData = System.getenv("LOCALAPPDATA");
        if (StringUtils.hasText(localAppData)) {
            return Path.of(localAppData, "KOVIAN", "updates").toAbsolutePath().normalize();
        }
        return Path.of(System.getProperty("user.home", "."), ".kovian-desktop", "updates").toAbsolutePath().normalize();
    }

    public synchronized AutoUpdateStatusView getStatus() {
        PersistedUpdateState state = readState();
        Optional<String> publicKey = resolveSigningPublicKey();
        OptionalInt currentDbSchema = resolveCurrentDatabaseSchemaVersion();
        String schemaDisplay = currentDbSchema.isPresent()
            ? "V" + currentDbSchema.getAsInt()
            : "DESCONHECIDO (Banco Indisponível)";

        return new AutoUpdateStatusView(
            state.installedVersion(),
            CURRENT_FRONTEND_VERSION,
            CURRENT_BACKEND_VERSION,
            CURRENT_API_CONTRACT_VERSION,
            schemaDisplay,
            state.channel(),
            true,
            21600,
            publicKey.isPresent(),
            resolveManifestEndpoint(),
            state.lifecycleState(),
            state.availableVersion(),
            state.postponedUntil(),
            state.lastCheckedAt(),
            state.lastError(),
            new PlatformUpdateCyclesPolicy(
                "TAURI_V2_SIGNED_UPDATER",
                "CONTROLLED_WEB_SPA_DEPLOY",
                "INDEPENDENT_CLOUD_OR_LOCAL_API_PIPELINE",
                "FLYWAY_VERSIONED_EXPAND_AND_CONTRACT",
                false
            ),
            readHistory()
        );
    }

    public synchronized AutoUpdateStatusView switchChannel(String requestedChannel) {
        String normalized = normalizeChannel(requestedChannel);
        PersistedUpdateState current = readState();
        PersistedUpdateState updated = new PersistedUpdateState(
            current.installedVersion(),
            normalized,
            current.lifecycleState(),
            current.availableVersion(),
            current.stagedArtifactSha256(),
            current.postponedUntil(),
            current.lastCheckedAt(),
            current.lastError()
        );
        writeState(updated);
        appendHistory(new UpdateHistoryEntry(
            UUID.randomUUID().toString(),
            Instant.now().toString(),
            normalized,
            current.installedVersion(),
            current.availableVersion(),
            "CHANNEL_CHANGED",
            "Canal de atualização alterado para " + normalized + "."
        ));
        return getStatus();
    }

    public synchronized UpdateEvaluationResult evaluateAndStageRelease(ReleaseManifestEvaluationRequest request) {
        PersistedUpdateState current = readState();
        String now = Instant.now().toString();
        String channel = StringUtils.hasText(request.channel())
            ? normalizeChannel(request.channel())
            : current.channel();

        // 1. Validate HTTPS requirement for artifact URL
        if (!StringUtils.hasText(request.artifactUrl())
                || !request.artifactUrl().trim().toLowerCase(Locale.ROOT).startsWith("https://")) {
            return recordFailedEvaluation(
                current,
                channel,
                request.targetVersion(),
                "HTTPS_REQUIRED",
                "Artefatos de atualização exigem transporte estrito via HTTPS."
            );
        }

        // 2. Validate semantic versions
        int[] installedSemver = parseSemver(current.installedVersion());
        int[] targetSemver = parseSemver(request.targetVersion());
        if (installedSemver == null || targetSemver == null) {
            return recordFailedEvaluation(
                current,
                channel,
                request.targetVersion(),
                "INVALID_SEMVER",
                "Formato de versão semântica inválido no manifesto de atualização."
            );
        }

        // 3. Anti-downgrade protection
        int comparison = compareSemver(targetSemver, installedSemver);
        if (comparison < 0) {
            return recordFailedEvaluation(
                current,
                channel,
                request.targetVersion(),
                "DOWNGRADE_BLOCKED",
                "Proteção anti-downgrade bloqueou tentativa de regredir da versão "
                    + current.installedVersion() + " para " + request.targetVersion() + "."
            );
        }

        // 4. Up-to-date check
        if (comparison == 0 && !isBetaUpgradeOverPrerelease(current.installedVersion(), request.targetVersion())) {
            PersistedUpdateState upToDateState = new PersistedUpdateState(
                current.installedVersion(),
                channel,
                "UP_TO_DATE",
                null,
                null,
                null,
                now,
                null
            );
            writeState(upToDateState);
            return new UpdateEvaluationResult(
                false,
                "UP_TO_DATE",
                current.installedVersion(),
                request.targetVersion(),
                channel,
                true,
                true,
                "Nenhuma atualização necessária. O KOVIAN já está na versão mais recente (" + current.installedVersion() + ").",
                request.changelog() == null ? List.of() : request.changelog(),
                request.fixesAndImprovements() == null ? List.of() : request.fixesAndImprovements()
            );
        }

        // 6. SHA-256 integrity validation
        if (!StringUtils.hasText(request.expectedSha256())
                || !SHA256_HEX_PATTERN.matcher(request.expectedSha256().trim()).matches()) {
            return recordFailedEvaluation(
                current,
                channel,
                request.targetVersion(),
                "INVALID_MANIFEST_CHECKSUM",
                "O manifesto de release não contém um hash SHA-256 hex de 64 caracteres válido."
            );
        }
        String expectedSha = request.expectedSha256().trim().toLowerCase(Locale.ROOT);
        if (StringUtils.hasText(request.downloadedArtifactSha256())) {
            String actualSha = request.downloadedArtifactSha256().trim().toLowerCase(Locale.ROOT);
            if (!MessageDigest.isEqual(expectedSha.getBytes(StandardCharsets.US_ASCII), actualSha.getBytes(StandardCharsets.US_ASCII))) {
                return recordFailedEvaluation(
                    current,
                    channel,
                    request.targetVersion(),
                    "ARTIFACT_TAMPERED",
                    "Falha de integridade: o hash SHA-256 do instalador baixado diverge do manifesto assinado."
                );
            }
        }

        // 7. Cryptographic signature verification
        Optional<String> pubKeyOpt = resolveSigningPublicKey();
        if (pubKeyOpt.isEmpty()) {
            return recordFailedEvaluation(
                current,
                channel,
                request.targetVersion(),
                "SIGNING_KEY_UNCONFIGURED",
                "Chave pública de assinatura (UPDATER_PUBLIC_KEY) ainda não provisionada neste ambiente; instalação automática bloqueada (fail-closed)."
            );
        }

        if (!StringUtils.hasText(request.signatureBase64())) {
            return recordFailedEvaluation(
                current,
                channel,
                request.targetVersion(),
                "SIGNATURE_MISSING",
                "Artefato de atualização rejeitado: assinatura criptográfica ausente."
            );
        }

        String canonicalPayload = buildCanonicalSignedPayload(
            request.targetVersion().trim(),
            channel,
            expectedSha,
            request.artifactUrl().trim()
        );
        if (!verifyArtifactSignature(pubKeyOpt.get(), canonicalPayload, request.signatureBase64().trim())) {
            return recordFailedEvaluation(
                current,
                channel,
                request.targetVersion(),
                "SIGNATURE_INVALID",
                "Assinatura criptográfica inválida para o artefato de atualização; possível adulteração detectada."
            );
        }

        // 8. Cross-layer compatibility is evaluated only after cryptographic authenticity is established.
        CompatibilityCheckResult compatibility = checkCompatibility(request);
        if (!compatibility.compatible()) {
            return recordFailedEvaluation(
                current,
                channel,
                request.targetVersion(),
                "INCOMPATIBLE_VERSION",
                compatibility.reason()
            );
        }

        // 8. Atomic staging marker
        try {
            Files.createDirectories(stagingDirectory);
            Path partialStage = stagingDirectory.resolve("kovian-" + request.targetVersion().trim() + ".stage.partial");
            Path finalStage = stagingDirectory.resolve("kovian-" + request.targetVersion().trim() + ".stage.json");
            String stageJson = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(Map.of(
                "targetVersion", request.targetVersion().trim(),
                "channel", channel,
                "artifactUrl", request.artifactUrl().trim(),
                "sha256", expectedSha,
                "stagedAt", now
            ));
            Files.writeString(partialStage, stageJson, StandardCharsets.UTF_8);
            Files.move(partialStage, finalStage, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            return recordFailedEvaluation(
                current,
                channel,
                request.targetVersion(),
                "STAGING_IO_ERROR",
                "Falha ao gravar artefato de staging de forma atômica."
            );
        }

        PersistedUpdateState stagedState = new PersistedUpdateState(
            current.installedVersion(),
            channel,
            "STAGED_READY_TO_INSTALL",
            request.targetVersion().trim(),
            expectedSha,
            null,
            now,
            null
        );
        writeState(stagedState);
        appendHistory(new UpdateHistoryEntry(
            UUID.randomUUID().toString(),
            now,
            channel,
            current.installedVersion(),
            request.targetVersion().trim(),
            "STAGED_VERIFIED",
            "Versão " + request.targetVersion().trim() + " verificada (assinatura Ed25519 + SHA-256) e pronta para instalação."
        ));

        return new UpdateEvaluationResult(
            true,
            "STAGED_READY_TO_INSTALL",
            current.installedVersion(),
            request.targetVersion().trim(),
            channel,
            true,
            true,
            "Nova versão " + request.targetVersion().trim() + " validada criptograficamente e pronta para instalação.",
            request.changelog() == null ? List.of() : request.changelog(),
            request.fixesAndImprovements() == null ? List.of() : request.fixesAndImprovements()
        );
    }

    public synchronized AutoUpdateDecisionResult applyUserDecision(UpdateUserDecisionRequest request) {
        PersistedUpdateState current = readState();
        String action = request.action() == null ? "" : request.action().trim().toUpperCase(Locale.ROOT);
        String now = Instant.now().toString();

        switch (action) {
            case "INSTALL_LATER" -> {
                String postponedUntil = Instant.now().plusSeconds(14400).toString();
                PersistedUpdateState deferred = new PersistedUpdateState(
                    current.installedVersion(),
                    current.channel(),
                    "DEFERRED_BY_USER",
                    current.availableVersion(),
                    current.stagedArtifactSha256(),
                    postponedUntil,
                    current.lastCheckedAt(),
                    null
                );
                writeState(deferred);
                appendHistory(new UpdateHistoryEntry(
                    UUID.randomUUID().toString(),
                    now,
                    current.channel(),
                    current.installedVersion(),
                    current.availableVersion(),
                    "INSTALL_DEFERRED",
                    "Instalação adiada pelo usuário para o próximo encerramento seguro."
                ));
                return new AutoUpdateDecisionResult(
                    true,
                    "DEFERRED_BY_USER",
                    false,
                    "Atualização adiada. O aplicativo permanecerá na versão " + current.installedVersion() + " até o próximo reinício autorizado."
                );
            }
            case "INSTALL_NOW", "INSTALL_REQUESTED" -> {
                if (Boolean.TRUE.equals(request.criticalOperationInProgress())) {
                    String key = StringUtils.hasText(request.idempotencyKey()) ? request.idempotencyKey().trim() : UUID.randomUUID().toString();
                    appendHistory(new UpdateHistoryEntry(
                        key,
                        now,
                        current.channel(),
                        current.installedVersion(),
                        current.availableVersion(),
                        "RESTART_BLOCKED_ACTIVE_SESSION",
                        "Reinicialização bloqueada para proteger operação crítica em andamento."
                    ));
                    return new AutoUpdateDecisionResult(
                        false,
                        current.lifecycleState(),
                        false,
                        "Há uma operação crítica ou sincronização em andamento. Conclua a operação antes de reiniciar para atualizar."
                    );
                }
                if (!"STAGED_READY_TO_INSTALL".equals(current.lifecycleState())
                        && !"DEFERRED_BY_USER".equals(current.lifecycleState())
                        && !"INSTALL_REQUESTED".equals(current.lifecycleState())
                        || !StringUtils.hasText(current.availableVersion())) {
                    return new AutoUpdateDecisionResult(
                        false,
                        current.lifecycleState(),
                        false,
                        "Nenhuma atualização verificada está pronta em staging para instalação imediata."
                    );
                }
                if (Boolean.TRUE.equals(request.simulateInstallerFailure())) {
                    if (!isTestSimulationAllowed()) {
                        throw new IllegalArgumentException("Simulação de falha de instalador não é permitida em ambiente de produção.");
                    }
                    PersistedUpdateState failedInstall = new PersistedUpdateState(
                        current.installedVersion(),
                        current.channel(),
                        "INSTALL_FAILED",
                        current.availableVersion(),
                        current.stagedArtifactSha256(),
                        null,
                        now,
                        "Falha simulada durante aplicação do instalador; versão " + current.installedVersion() + " preservada (INSTALL_FAILED_ROLLED_BACK)."
                    );
                    writeState(failedInstall);
                    String key = StringUtils.hasText(request.idempotencyKey()) ? request.idempotencyKey().trim() : UUID.randomUUID().toString();
                    appendHistory(new UpdateHistoryEntry(
                        key,
                        now,
                        current.channel(),
                        current.installedVersion(),
                        current.availableVersion(),
                        "INSTALL_FAILED_ROLLED_BACK",
                        "Falha na instalação detectada; versão anterior (" + current.installedVersion() + ") e configurações preservadas (INSTALL_FAILED_ROLLED_BACK)."
                    ));
                    return new AutoUpdateDecisionResult(
                        false,
                        "INSTALL_FAILED",
                        false,
                        "A instalação não pôde ser concluída. A versão " + current.installedVersion() + " e todos os dados locais foram preservados."
                    );
                }

                // P0 FIX: INSTALL_NOW / INSTALL_REQUESTED records attempt intent ONLY!
                // NEVER advance installedVersion or declare UP_TO_DATE / INSTALLED_SUCCESSFULLY prematurely!
                String targetVersion = StringUtils.hasText(request.targetVersion()) ? request.targetVersion().trim() : current.availableVersion();
                String attemptKey = StringUtils.hasText(request.attemptId())
                    ? request.attemptId().trim()
                    : (StringUtils.hasText(request.idempotencyKey()) ? request.idempotencyKey().trim() : "upd-req-" + UUID.randomUUID());

                PersistedUpdateState requested = new PersistedUpdateState(
                    current.installedVersion(), // Installed version is strictly preserved!
                    current.channel(),
                    "INSTALL_REQUESTED",
                    targetVersion,
                    current.stagedArtifactSha256(),
                    null,
                    now,
                    null,
                    attemptKey
                );
                writeState(requested);

                if (!hasHistoryEntryWithKeyAndEvent(attemptKey, "INSTALL_REQUESTED")) {
                    appendHistory(new UpdateHistoryEntry(
                        attemptKey,
                        now,
                        current.channel(),
                        current.installedVersion(),
                        targetVersion,
                        "INSTALL_REQUESTED",
                        "Solicitação de instalação registrada para a versão " + targetVersion + " (tentativa: " + attemptKey + ")."
                    ));
                }

                return new AutoUpdateDecisionResult(
                    true,
                    "INSTALL_REQUESTED",
                    false, // Backend does not force restart; Tauri updater process handles installer
                    "Solicitação de instalação para a versão " + targetVersion + " registrada. O mecanismo nativo do Tauri conduzirá o download e o instalador."
                );
            }
            case "CONFIRM_INSTALLATION", "INSTALLATION_CONFIRMED" -> {
                return confirmInstallation(request);
            }
            case "INTERRUPT_DOWNLOAD" -> {
                cleanStagingPartialFiles();
                PersistedUpdateState interrupted = new PersistedUpdateState(
                    current.installedVersion(),
                    current.channel(),
                    "DOWNLOAD_INTERRUPTED",
                    current.availableVersion(),
                    null,
                    null,
                    now,
                    "Download em segundo plano interrompido; arquivos .partial descartados com segurança."
                );
                writeState(interrupted);
                appendHistory(new UpdateHistoryEntry(
                    UUID.randomUUID().toString(),
                    now,
                    current.channel(),
                    current.installedVersion(),
                    current.availableVersion(),
                    "DOWNLOAD_INTERRUPTED",
                    "Download interrompido; staging parcial removido sem afetar a instalação atual."
                ));
                return new AutoUpdateDecisionResult(
                    true,
                    "DOWNLOAD_INTERRUPTED",
                    false,
                    "Download interrompido com limpeza de arquivos parciais."
                );
            }
            case "RECOVER_FAILED_UPDATE" -> {
                cleanStagingPartialFiles();
                PersistedUpdateState recovered = new PersistedUpdateState(
                    current.installedVersion(),
                    current.channel(),
                    "IDLE_READY",
                    null,
                    null,
                    null,
                    now,
                    null
                );
                writeState(recovered);
                appendHistory(new UpdateHistoryEntry(
                    UUID.randomUUID().toString(),
                    now,
                    current.channel(),
                    current.installedVersion(),
                    null,
                    "RECOVERED_TO_SAFE_STATE",
                    "Estado do atualizador recuperado com sucesso mantendo a versão " + current.installedVersion() + "."
                ));
                return new AutoUpdateDecisionResult(
                    true,
                    "IDLE_READY",
                    false,
                    "Mecanismo de atualização recuperado com segurança na versão " + current.installedVersion() + "."
                );
            }
            default -> throw new IllegalArgumentException("Unsupported update decision action: " + action);
        }
    }

    public synchronized AutoUpdateDecisionResult confirmInstallation(UpdateUserDecisionRequest request) {
        PersistedUpdateState current = readState();
        String now = Instant.now().toString();
        String incomingAttemptId = request != null && StringUtils.hasText(request.attemptId())
            ? request.attemptId().trim()
            : null;

        String idempotencyKey = request != null && StringUtils.hasText(request.idempotencyKey())
            ? request.idempotencyKey().trim()
            : incomingAttemptId;

        // 1. Idempotency check: if this attemptKey was already processed, return existing result without duplicate writes
        if ((idempotencyKey != null && hasHistoryEntryWithKeyAndEvent(idempotencyKey, "UPDATE_APPLIED"))
                || (incomingAttemptId != null && hasHistoryEntryWithKeyAndEvent(incomingAttemptId, "UPDATE_APPLIED"))
                || (idempotencyKey != null && hasHistoryEntryWithKeyAndEvent(idempotencyKey, "INSTALLED_SUCCESSFULLY"))) {
            return new AutoUpdateDecisionResult(
                true,
                "UP_TO_DATE",
                false,
                "Instalação já confirmada anteriormente para esta tentativa (idempotente)."
            );
        }
        if ((idempotencyKey != null && hasHistoryEntryWithKeyAndEvent(idempotencyKey, "INSTALLATION_NOT_CONFIRMED"))
                || (incomingAttemptId != null && hasHistoryEntryWithKeyAndEvent(incomingAttemptId, "INSTALLATION_NOT_CONFIRMED"))) {
            return new AutoUpdateDecisionResult(
                false,
                "INSTALLATION_NOT_CONFIRMED",
                false,
                "Tentativa anterior já registrada como não confirmada (idempotente)."
            );
        }

        // 2. Validate active attempt requirement (Section 7.1)
        String activeAttempt = current.activeAttemptId();
        if (!StringUtils.hasText(activeAttempt)) {
            return new AutoUpdateDecisionResult(
                false,
                "NO_ACTIVE_ATTEMPT",
                false,
                "Rejeição de confirmação: nenhuma tentativa de instalação está ativa no momento."
            );
        }

        // 3. Validate lifecycle state requirement (must be INSTALL_REQUESTED)
        if (!"INSTALL_REQUESTED".equals(current.lifecycleState())) {
            return new AutoUpdateDecisionResult(
                false,
                current.lifecycleState(),
                false,
                "Rejeição de confirmação: ciclo de vida atual (" + current.lifecycleState() + ") não autoriza confirmação (deve ser INSTALL_REQUESTED)."
            );
        }

        // 4. Validate incoming attemptId requirement
        if (!StringUtils.hasText(incomingAttemptId)) {
            if (idempotencyKey != null && activeAttempt.equals(idempotencyKey)) {
                incomingAttemptId = idempotencyKey;
            } else {
                return new AutoUpdateDecisionResult(
                    false,
                    "REJECTED_NO_ATTEMPT_ID",
                    false,
                    "Rejeição de confirmação: attemptId obrigatório não foi fornecido na requisição."
                );
            }
        }

        // 5. Validate attemptId correspondence (Section 7.1)
        if (!activeAttempt.equals(incomingAttemptId)) {
            return new AutoUpdateDecisionResult(
                false,
                "ATTEMPT_MISMATCH",
                false,
                "Rejeição de confirmação: attemptId informado (" + incomingAttemptId + ") diverge da tentativa ativa registrada (" + activeAttempt + ")."
            );
        }

        String targetVersion = StringUtils.hasText(request.targetVersion())
            ? request.targetVersion().trim()
            : current.availableVersion();

        if (!StringUtils.hasText(targetVersion)) {
            return new AutoUpdateDecisionResult(
                false,
                "INVALID_TARGET_VERSION",
                false,
                "Rejeição de confirmação: versão-alvo não especificada ou desconhecida."
            );
        }

        String runningVersion = StringUtils.hasText(request.runningVersion())
            ? request.runningVersion().trim()
            : (StringUtils.hasText(request.installedVersion()) ? request.installedVersion().trim() : null);

        // 4. Validate real running version against target
        boolean isSuccess = Boolean.TRUE.equals(request.success());
        boolean versionMatches = StringUtils.hasText(runningVersion)
            && StringUtils.hasText(targetVersion)
            && runningVersion.equals(targetVersion);

        String recordKey = incomingAttemptId != null ? incomingAttemptId : idempotencyKey;

        if (isSuccess && versionMatches) {
            // Only here is installedVersion officially updated to the target version!
            PersistedUpdateState confirmed = new PersistedUpdateState(
                runningVersion,
                current.channel(),
                "UP_TO_DATE",
                null,
                null,
                null,
                now,
                null,
                null // Active attempt successfully resolved and cleared
            );
            writeState(confirmed);
            appendHistory(new UpdateHistoryEntry(
                recordKey,
                now,
                current.channel(),
                current.installedVersion(),
                runningVersion,
                "UPDATE_APPLIED",
                "Atualização confirmada com sucesso após reinicialização: executável em execução na versão v" + runningVersion + "."
            ));
            return new AutoUpdateDecisionResult(
                true,
                "UP_TO_DATE",
                false,
                "Atualização para a versão " + runningVersion + " confirmada com sucesso."
            );
        } else {
            // Version divergence or unconfirmed installation
            String reason = StringUtils.hasText(request.error())
                ? request.error().trim()
                : (runningVersion == null
                    ? "Versão em execução desconhecida; confirmação suspensa."
                    : "Versão em execução (v" + runningVersion + ") diverge da versão solicitada (v" + targetVersion + ").");

            PersistedUpdateState unconfirmed = new PersistedUpdateState(
                current.installedVersion(), // Installed version is strictly preserved!
                current.channel(),
                "INSTALLATION_NOT_CONFIRMED",
                targetVersion,
                current.stagedArtifactSha256(),
                null,
                now,
                reason,
                null // Active attempt cleared upon terminal non-confirmation
            );
            writeState(unconfirmed);
            appendHistory(new UpdateHistoryEntry(
                recordKey,
                now,
                current.channel(),
                current.installedVersion(),
                targetVersion,
                "INSTALLATION_NOT_CONFIRMED",
                "Tentativa de atualização não confirmada após reinicialização: " + reason
            ));
            return new AutoUpdateDecisionResult(
                false,
                "INSTALLATION_NOT_CONFIRMED",
                false,
                "A atualização para a versão " + targetVersion + " não pôde ser confirmada: " + reason
            );
        }
    }

    private boolean hasHistoryEntryWithKeyAndEvent(String key, String eventType) {
        if (!StringUtils.hasText(key)) {
            return false;
        }
        return readHistory().stream().anyMatch(e ->
            key.equals(e.id()) && (eventType == null || eventType.equals(e.eventType()))
        );
    }

    public synchronized List<UpdateHistoryEntry> readHistory() {
        if (!Files.exists(historyFile)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(historyFile.toFile(), new TypeReference<List<UpdateHistoryEntry>>() {});
        } catch (IOException ex) {
            log.warn("Could not read auto-update history file; returning empty list.");
            return List.of();
        }
    }

    public static String buildCanonicalSignedPayload(
        String targetVersion,
        String channel,
        String sha256Hex,
        String artifactUrl
    ) {
        return "KOVIAN-UPDATE-V1|"
            + targetVersion.trim() + "|"
            + channel.trim().toUpperCase(Locale.ROOT) + "|"
            + sha256Hex.trim().toLowerCase(Locale.ROOT) + "|"
            + artifactUrl.trim();
    }

    private boolean verifyArtifactSignature(String publicKeySpec, String canonicalPayload, String signatureBase64) {
        try {
            byte[] sigBytes = Base64.getDecoder().decode(signatureBase64);
            byte[] keyBytes = decodeEd25519PublicKey(publicKeySpec);
            PublicKey publicKey = KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(keyBytes));
            Signature verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(publicKey);
            verifier.update(canonicalPayload.getBytes(StandardCharsets.UTF_8));
            return verifier.verify(sigBytes);
        } catch (IllegalArgumentException | GeneralSecurityException ex) {
            return false;
        }
    }

    private byte[] decodeEd25519PublicKey(String keySpec) {
        if (!StringUtils.hasText(keySpec)) {
            throw new IllegalArgumentException("Ed25519 public key is empty.");
        }
        String candidate = keySpec.trim().replace("\\\\n", "\n").replace("\\\\r", "");
        try {
            byte[] decoded = Base64.getDecoder().decode(candidate);
            String decodedText = new String(decoded, StandardCharsets.UTF_8);
            if (decodedText.startsWith("untrusted comment: minisign public key:")) {
                candidate = decodedText;
            } else if (decoded.length > 0 && decoded[0] == 0x30) {
                return decoded;
            } else if (decoded.length == 32) {
                return toX509Ed25519Key(decoded);
            } else if (decoded.length == 42 && decoded[0] == 0x45 && decoded[1] == 0x64) {
                return toX509Ed25519Key(java.util.Arrays.copyOfRange(decoded, 10, 42));
            }
        } catch (IllegalArgumentException ignored) {
            // A plain-text Minisign envelope is also supported.
        }

        if (candidate.contains("-----BEGIN PUBLIC KEY-----")) {
            String pem = candidate.replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "").replaceAll("\\s+", "");
            return Base64.getDecoder().decode(pem);
        }

        String keyLine = java.util.Arrays.stream(candidate.split("\\r?\\n"))
            .map(String::trim)
            .filter(line -> !line.isEmpty() && !line.startsWith("untrusted comment:"))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Minisign public key payload is missing."));
        byte[] payload = Base64.getDecoder().decode(keyLine);
        if (payload.length == 42 && payload[0] == 0x45 && payload[1] == 0x64) {
            return toX509Ed25519Key(java.util.Arrays.copyOfRange(payload, 10, 42));
        }
        if (payload.length == 32) return toX509Ed25519Key(payload);
        if (payload.length > 0 && payload[0] == 0x30) return payload;
        throw new IllegalArgumentException("Unsupported Ed25519 public key format.");
    }

    private byte[] toX509Ed25519Key(byte[] rawPublicKey) {
        if (rawPublicKey.length != 32) {
            throw new IllegalArgumentException("Raw Ed25519 public key must be exactly 32 bytes.");
        }
        byte[] prefix = new byte[] {
            0x30, 0x2a, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x70, 0x03, 0x21, 0x00
        };
        byte[] encoded = java.util.Arrays.copyOf(prefix, prefix.length + rawPublicKey.length);
        System.arraycopy(rawPublicKey, 0, encoded, prefix.length, rawPublicKey.length);
        return encoded;
    }
    private Optional<String> resolveSigningPublicKey() {
        Optional<String> manifestKey = credentialVault.resolveSecret("UPDATER_MANIFEST_PUBLIC_KEY");
        if (manifestKey.isPresent() && StringUtils.hasText(manifestKey.get())) {
            return Optional.of(manifestKey.get().trim());
        }
        Optional<String> fromVault = credentialVault.resolveSecret("UPDATER_PUBLIC_KEY");
        if (fromVault.isPresent() && StringUtils.hasText(fromVault.get())) {
            return Optional.of(fromVault.get().trim());
        }
        if (StringUtils.hasText(configuredPublicKeyBase64)) {
            return Optional.of(configuredPublicKeyBase64);
        }
        String envKey = System.getenv("KOVIAN_UPDATER_PUBLIC_KEY");
        if (StringUtils.hasText(envKey)) {
            return Optional.of(envKey.trim());
        }
        return Optional.empty();
    }

    private String resolveManifestEndpoint() {
        if (StringUtils.hasText(configuredManifestEndpoint)) {
            return configuredManifestEndpoint.trim();
        }
        String envEndpoint = System.getenv("KOVIAN_UPDATER_ENDPOINT");
        if (StringUtils.hasText(envEndpoint)) {
            return envEndpoint.trim();
        }
        return DEFAULT_MANIFEST_ENDPOINT;
    }

    private CompatibilityCheckResult checkCompatibility(ReleaseManifestEvaluationRequest request) {
        if (StringUtils.hasText(request.minBackendVersion())) {
            int[] minBackend = parseSemver(request.minBackendVersion());
            int[] currentBackend = parseSemver(CURRENT_BACKEND_VERSION);
            if (minBackend == null || currentBackend == null || compareSemver(currentBackend, minBackend) < 0) {
                return new CompatibilityCheckResult(
                    false,
                    "A versão Desktop " + request.targetVersion() + " exige Backend >= " + request.minBackendVersion()
                        + " (atual: " + CURRENT_BACKEND_VERSION + "). Atualize o Backend primeiro."
                );
            }
        }
        if (StringUtils.hasText(request.requiredApiContractVersion())
                && !CURRENT_API_CONTRACT_VERSION.equalsIgnoreCase(request.requiredApiContractVersion().trim())) {
            return new CompatibilityCheckResult(
                false,
                "Incompatibilidade de contrato de API: requerido " + request.requiredApiContractVersion()
                    + ", ativo " + CURRENT_API_CONTRACT_VERSION + "."
            );
        }
        if (request.minDatabaseSchemaVersion() != null) {
            OptionalInt currentDbSchema = resolveCurrentDatabaseSchemaVersion();
            if (currentDbSchema.isEmpty()) {
                return new CompatibilityCheckResult(
                    false,
                    "Não foi possível verificar a versão do esquema do banco de dados (banco indisponível). Atualização bloqueada preventivamente (fail-closed)."
                );
            }
            if (request.minDatabaseSchemaVersion() > currentDbSchema.getAsInt()) {
                return new CompatibilityCheckResult(
                    false,
                    "A versão Desktop " + request.targetVersion() + " exige banco migrado até V"
                        + request.minDatabaseSchemaVersion() + " (atual: V" + currentDbSchema.getAsInt() + ")."
                );
            }
            return new CompatibilityCheckResult(true, "Compatível com Backend, Contrato da API e Schema Flyway V" + currentDbSchema.getAsInt() + ".");
        }
        return new CompatibilityCheckResult(true, "Compatível com Backend e Contrato da API.");
    }

    private boolean isTestSimulationAllowed() {
        return "true".equalsIgnoreCase(System.getProperty("kovian.updater.enable-test-simulations"))
            || "true".equalsIgnoreCase(System.getenv("KOVIAN_UPDATER_ALLOW_TEST_SIMULATIONS"));
    }

    private UpdateEvaluationResult recordFailedEvaluation(
        PersistedUpdateState current,
        String channel,
        String targetVersion,
        String failureCode,
        String message
    ) {
        String now = Instant.now().toString();
        PersistedUpdateState updated = new PersistedUpdateState(
            current.installedVersion(),
            channel,
            failureCode,
            targetVersion,
            null,
            current.postponedUntil(),
            now,
            message
        );
        writeState(updated);
        appendHistory(new UpdateHistoryEntry(
            UUID.randomUUID().toString(),
            now,
            channel,
            current.installedVersion(),
            targetVersion,
            failureCode,
            message
        ));
        return new UpdateEvaluationResult(
            false,
            failureCode,
            current.installedVersion(),
            targetVersion,
            channel,
            !"INCOMPATIBLE_VERSION".equals(failureCode),
            false,
            message,
            List.of(),
            List.of()
        );
    }

    private void cleanStagingPartialFiles() {
        if (!Files.exists(stagingDirectory)) {
            return;
        }
        try (var stream = Files.list(stagingDirectory)) {
            stream.filter(p -> p.getFileName().toString().endsWith(".partial"))
                .forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                    }
                });
        } catch (IOException ignored) {
        }
    }

    private PersistedUpdateState readState() {
        if (!Files.exists(stateFile)) {
            return new PersistedUpdateState(
                CURRENT_DESKTOP_VERSION,
                "STABLE",
                "IDLE_READY",
                null,
                null,
                null,
                null,
                null
            );
        }
        try {
            return objectMapper.readValue(stateFile.toFile(), PersistedUpdateState.class);
        } catch (IOException ex) {
            log.warn("Corrupted update-state.v1.json detected; recovering safe state on version {}.", CURRENT_DESKTOP_VERSION);
            return new PersistedUpdateState(
                CURRENT_DESKTOP_VERSION,
                "STABLE",
                "RECOVERED_FROM_CORRUPT_STATE",
                null,
                null,
                null,
                Instant.now().toString(),
                "Estado local de atualização recuperado automaticamente."
            );
        }
    }

    private void writeState(PersistedUpdateState state) {
        try {
            Files.createDirectories(updateDirectory);
            Path temp = updateDirectory.resolve("update-state.v1.json.tmp");
            String payload = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(state);
            Files.writeString(temp, payload, StandardCharsets.UTF_8);
            Files.move(temp, stateFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist KOVIAN Auto Update state atomically.", ex);
        }
    }

    private void appendHistory(UpdateHistoryEntry entry) {
        try {
            Files.createDirectories(updateDirectory);
            List<UpdateHistoryEntry> current = new ArrayList<>(readHistory());
            current.add(0, entry);
            if (current.size() > 50) {
                current = new ArrayList<>(current.subList(0, 50));
            }
            Path temp = updateDirectory.resolve("update-history.v1.json.tmp");
            String payload = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(current);
            Files.writeString(temp, payload, StandardCharsets.UTF_8);
            Files.move(temp, historyFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            log.warn("Failed to append auto-update history entry.");
        }
    }

    private static String normalizeChannel(String channel) {
        if (!StringUtils.hasText(channel)) {
            return "STABLE";
        }
        String upper = channel.trim().toUpperCase(Locale.ROOT);
        if (!"STABLE".equals(upper) && !"BETA".equals(upper)) {
            throw new IllegalArgumentException("Unsupported update channel: " + channel + ". Allowed: STABLE, BETA.");
        }
        return upper;
    }

    static int[] parseSemver(String version) {
        if (!StringUtils.hasText(version)) {
            return null;
        }
        Matcher m = SEMVER_PATTERN.matcher(version.trim());
        if (!m.matches()) {
            return null;
        }
        return new int[] {
            Integer.parseInt(m.group(1)),
            Integer.parseInt(m.group(2)),
            Integer.parseInt(m.group(3))
        };
    }

    static int compareSemver(int[] a, int[] b) {
        for (int i = 0; i < 3; i++) {
            int cmp = Integer.compare(a[i], b[i]);
            if (cmp != 0) {
                return cmp;
            }
        }
        return 0;
    }

    private static boolean isBetaUpgradeOverPrerelease(String installed, String target) {
        return installed.contains("-") && !target.contains("-");
    }

    private record CompatibilityCheckResult(boolean compatible, String reason) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PersistedUpdateState(
        String installedVersion,
        String channel,
        String lifecycleState,
        String availableVersion,
        String stagedArtifactSha256,
        String postponedUntil,
        String lastCheckedAt,
        String lastError,
        String activeAttemptId
    ) {
        public PersistedUpdateState(
            String installedVersion,
            String channel,
            String lifecycleState,
            String availableVersion,
            String stagedArtifactSha256,
            String postponedUntil,
            String lastCheckedAt,
            String lastError
        ) {
            this(installedVersion, channel, lifecycleState, availableVersion, stagedArtifactSha256, postponedUntil, lastCheckedAt, lastError, null);
        }
    }

    public record PlatformUpdateCyclesPolicy(
        String desktopCycle,
        String frontendWebCycle,
        String backendApiCycle,
        String databaseMigrationCycle,
        boolean desktopUpdaterCanMutateDatabaseDirectly
    ) {}

    public record UpdateHistoryEntry(
        String id,
        String occurredAt,
        String channel,
        String fromVersion,
        String toVersion,
        String eventType,
        String summary
    ) {}

    public record AutoUpdateStatusView(
        String installedDesktopVersion,
        String frontendVersion,
        String backendVersion,
        String apiContractVersion,
        String databaseSchemaVersion,
        String channel,
        boolean checkOnStartup,
        int periodicCheckIntervalSeconds,
        boolean signingPublicKeyConfigured,
        String manifestEndpoint,
        String lifecycleState,
        String availableVersion,
        String postponedUntil,
        String lastCheckedAt,
        String lastError,
        PlatformUpdateCyclesPolicy independentCyclesPolicy,
        List<UpdateHistoryEntry> history
    ) {}

    public record ReleaseManifestEvaluationRequest(
        String targetVersion,
        String channel,
        String artifactUrl,
        String expectedSha256,
        String downloadedArtifactSha256,
        String signatureBase64,
        String minBackendVersion,
        String requiredApiContractVersion,
        Integer minDatabaseSchemaVersion,
        List<String> changelog,
        List<String> fixesAndImprovements,
        String manifestPayloadBase64,
        String manifestSignatureBase64
    ) {
        public ReleaseManifestEvaluationRequest(
            String targetVersion,
            String channel,
            String artifactUrl,
            String expectedSha256,
            String downloadedArtifactSha256,
            String signatureBase64,
            String minBackendVersion,
            String requiredApiContractVersion,
            Integer minDatabaseSchemaVersion,
            List<String> changelog,
            List<String> fixesAndImprovements
        ) {
            this(
                targetVersion, channel, artifactUrl, expectedSha256, downloadedArtifactSha256,
                signatureBase64, minBackendVersion, requiredApiContractVersion, minDatabaseSchemaVersion,
                changelog, fixesAndImprovements, null, null
            );
        }
    }

    public record UpdateEvaluationResult(
        boolean updateReadyToInstall,
        String status,
        String installedVersion,
        String targetVersion,
        String channel,
        boolean compatible,
        boolean signatureVerified,
        String message,
        List<String> changelog,
        List<String> fixesAndImprovements
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UpdateUserDecisionRequest(
        String action,
        Boolean criticalOperationInProgress,
        Boolean simulateInstallerFailure,
        String targetVersion,
        String runningVersion,
        String installedVersion,
        String idempotencyKey,
        String attemptId,
        Boolean success,
        String error
    ) {
        public UpdateUserDecisionRequest(String action, Boolean criticalOperationInProgress, Boolean simulateInstallerFailure) {
            this(action, criticalOperationInProgress, simulateInstallerFailure, null, null, null, null, null, null, null);
        }

        public UpdateUserDecisionRequest(
            String action,
            Boolean criticalOperationInProgress,
            Boolean simulateInstallerFailure,
            String targetVersion,
            String runningVersion,
            String installedVersion,
            String idempotencyKey,
            Boolean success,
            String error
        ) {
            this(action, criticalOperationInProgress, simulateInstallerFailure, targetVersion, runningVersion, installedVersion, idempotencyKey, idempotencyKey, success, error);
        }

        public UpdateUserDecisionRequest(
            String action,
            Boolean criticalOperationInProgress,
            Boolean simulateInstallerFailure,
            String targetVersion,
            String runningVersion,
            String installedVersion,
            String idempotencyKey,
            String attemptId,
            Boolean success,
            String error
        ) {
            this.action = action;
            this.criticalOperationInProgress = criticalOperationInProgress;
            this.simulateInstallerFailure = simulateInstallerFailure;
            this.targetVersion = targetVersion;
            this.runningVersion = runningVersion;
            this.installedVersion = installedVersion;
            this.idempotencyKey = idempotencyKey;
            this.attemptId = attemptId;
            this.success = success;
            this.error = error;
        }
    }

    public record AutoUpdateDecisionResult(
        boolean accepted,
        String lifecycleState,
        boolean restartTriggered,
        String message
    ) {}
}
