package com.kovian.api.updater;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Local artifact storage with path confinement and content integrity checks. */
@Service
public class ArtifactStorageService {
    private static final Pattern SAFE_SEGMENT = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._+-]{0,127}");
    private final Path storageRoot;
    private final String publicBaseUrl;

    public ArtifactStorageService(
        @Value("${kovian.updater.storage.root:artifacts/releases}") String rootPath,
        @Value("${kovian.updater.public-url:}") String publicBaseUrl
    ) {
        this.storageRoot = Paths.get(rootPath).toAbsolutePath().normalize();
        this.publicBaseUrl = publicBaseUrl != null && !publicBaseUrl.isBlank() ? publicBaseUrl.trim() : "";
        try {
            Files.createDirectories(this.storageRoot);
            validatePublicBaseUrl(this.publicBaseUrl);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to initialize update artifact storage.", e);
        }
    }

    public Path getStorageRoot() { return storageRoot; }

    public String getPublicBaseUrl() { return publicBaseUrl; }

    public String resolveDownloadUri(String version, String componentName, String rawUri) {
        validateSegment(version, "version");
        validateSegment(componentName, "componentName");
        if (rawUri != null && !rawUri.isBlank()) {
            URI parsed = parseUri(rawUri);
            if (parsed.isAbsolute()) {
                if (!"https".equalsIgnoreCase(parsed.getScheme()) || parsed.getHost() == null
                        || parsed.getRawUserInfo() != null || parsed.getRawFragment() != null) {
                    throw new SecurityException("Only credential-free HTTPS artifact URLs are permitted.");
                }
                return parsed.toASCIIString();
            }
        }
        if (!publicBaseUrl.isEmpty()) {
            return publicBaseUrl.replaceAll("/+$", "")
                + "/api/updates/releases/" + version + "/download/" + componentName;
        }
        return "/api/updates/releases/" + version + "/download/" + componentName;
    }

    /** Resolves a local file while preventing traversal and symlink escapes. */
    public Path resolveArtifactFile(String version, String componentName, String rawUri) {
        validateSegment(version, "version");
        validateSegment(componentName, "componentName");
        Path target;
        if (rawUri != null && !rawUri.isBlank()) {
            URI parsed = parseUri(rawUri);
            if (parsed.isAbsolute()) throw new SecurityException("Remote artifact URI cannot be resolved as a local file.");
            Path relative = Paths.get(rawUri);
            if (relative.isAbsolute()) throw new SecurityException("Absolute artifact paths are not permitted.");
            target = storageRoot.resolve(relative).normalize();
        } else {
            target = storageRoot.resolve(version).resolve(componentName).normalize();
        }

        Path rootReal = realPath(storageRoot);
        if (!target.startsWith(storageRoot)) throw new SecurityException("Artifact path escapes storage root.");
        try {
            if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                if (Files.isSymbolicLink(target) || !Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
                    throw new SecurityException("Artifact must be a regular non-symbolic-link file.");
                }
                Path realTarget = target.toRealPath();
                if (!realTarget.startsWith(rootReal)) throw new SecurityException("Artifact symlink escapes storage root.");
                return realTarget;
            }
            Path parent = target.getParent();
            while (parent != null && !Files.exists(parent, LinkOption.NOFOLLOW_LINKS)) parent = parent.getParent();
            if (parent == null || !parent.toRealPath().startsWith(rootReal)) {
                throw new SecurityException("Artifact parent escapes storage root.");
            }
            return target;
        } catch (IOException e) {
            throw new IllegalStateException("Unable to validate artifact path.", e);
        }
    }

    public void verifyLocalArtifact(
        String version, String componentName, String rawUri, String expectedSha256, long expectedSize
    ) {
        if (rawUri != null && !rawUri.isBlank() && parseUri(rawUri).isAbsolute()) {
            throw new IllegalStateException(
                "External artifact storage is disabled until a verified remote storage adapter is configured."
            );
        }
        if (expectedSha256 == null || !expectedSha256.matches("(?i)[a-f0-9]{64}")) {
            throw new IllegalArgumentException("Artifact SHA-256 must contain exactly 64 hexadecimal characters.");
        }
        if (expectedSize <= 0) throw new IllegalArgumentException("Artifact size must be greater than zero.");

        Path file = resolveArtifactFile(version, componentName, rawUri);
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Artifact file does not exist in configured local storage.");
        }
        try {
            long actualSize = Files.size(file);
            if (actualSize != expectedSize) {
                throw new IllegalStateException("Artifact size mismatch: expected " + expectedSize + ", found " + actualSize + ".");
            }
            String actualSha = computeSha256(file);
            byte[] expected = expectedSha256.toLowerCase(java.util.Locale.ROOT).getBytes(StandardCharsets.US_ASCII);
            byte[] actual = actualSha.getBytes(StandardCharsets.US_ASCII);
            if (!MessageDigest.isEqual(expected, actual)) {
                throw new SecurityException("Artifact SHA-256 does not match supplied digest.");
            }
        } catch (IOException e) {
            throw new IllegalStateException("Unable to verify artifact content.", e);
        }
    }

    private static URI parseUri(String value) {
        try { return URI.create(value.trim()); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("Invalid artifact URI.", e); }
    }

    private static void validateSegment(String value, String label) {
        if (value == null || !SAFE_SEGMENT.matcher(value).matches() || value.equals(".") || value.equals("..")) {
            throw new IllegalArgumentException("Invalid artifact " + label + ".");
        }
    }

    private static void validatePublicBaseUrl(String value) {
        if (value == null || value.isBlank()) return;
        URI uri = parseUri(value);
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(java.util.Locale.ROOT);
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(java.util.Locale.ROOT);
        boolean localHttp = scheme.equals("http")
            && (host.equals("localhost") || host.equals("127.0.0.1") || host.endsWith(".localhost"));
        if ((!scheme.equals("https") && !localHttp) || host.isBlank()
                || uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null
                || (uri.getRawPath() != null && !uri.getRawPath().isEmpty())) {
            throw new IllegalArgumentException("Update public URL must be an HTTPS origin (HTTP only on loopback).");
        }
    }

    private static Path realPath(Path path) {
        try { return path.toRealPath(); }
        catch (IOException e) { throw new IllegalStateException("Artifact storage root is unavailable.", e); }
    }

    public static String computeSha256(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = Files.newInputStream(file)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) != -1) digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable.", e);
        }
    }
}