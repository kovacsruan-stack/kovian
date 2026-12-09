package com.kovian.api.mcp;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Strict Server-Side Request Forgery (SSRF) and DNS Rebinding protection for MCP connections.
 */
@Component
public class McpSsrfProtectionValidator {

    private static final Set<String> BLOCKED_HOSTNAMES = Set.of(
        "metadata.google.internal",
        "169.254.169.254",
        "instance-data",
        "localhost"
    );

    private final boolean allowLocalLoopback;

    public McpSsrfProtectionValidator(
        @Value("${kovian.mcp.allow-local-loopback:false}") boolean allowLocalLoopback
    ) {
        this.allowLocalLoopback = allowLocalLoopback;
    }

    public void validateMcpUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("A URL do servidor MCP é obrigatória.");
        }
        URI uri;
        try {
            uri = URI.create(rawUrl.trim()).normalize();
        } catch (Exception ex) {
            throw new IllegalArgumentException("Formato de URL do servidor MCP inválido: " + ex.getMessage());
        }

        String scheme = uri.getScheme();
        if (scheme == null) {
            throw new IllegalArgumentException("A URL deve conter um esquema válido (https://).");
        }
        String lowerScheme = scheme.toLowerCase(Locale.ROOT);

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("A URL deve especificar um host válido.");
        }
        String lowerHost = host.toLowerCase(Locale.ROOT);

        boolean isLoopbackName = "localhost".equals(lowerHost) || "127.0.0.1".equals(lowerHost) || "::1".equals(lowerHost);

        int port = uri.getPort();
        if (!allowLocalLoopback) {
            if (!"https".equals(lowerScheme)) {
                throw new IllegalArgumentException("Conexões remotas MCP exigem protocolo seguro HTTPS obrigatoriamente.");
            }
            if (isLoopbackName) {
                throw new IllegalArgumentException("Conexões para endereços de loopback estão desabilitadas em produção.");
            }
            if (port != -1 && port != 443) {
                throw new IllegalArgumentException("Portas customizadas (" + port + ") não são autorizadas para conexões remotas. Apenas HTTPS na porta 443 é permitido.");
            }
        } else {
            if (!"https".equals(lowerScheme) && !"http".equals(lowerScheme)) {
                throw new IllegalArgumentException("Esquema de URL não suportado. Apenas HTTPS e HTTP são permitidos.");
            }
            if (!"https".equals(lowerScheme) && !isLoopbackName) {
                throw new IllegalArgumentException("Protocolo HTTP não seguro é permitido exclusivamente para endereços locais 127.0.0.1/localhost.");
            }
        }

        if (BLOCKED_HOSTNAMES.contains(lowerHost)) {
            if (!allowLocalLoopback || !"localhost".equals(lowerHost)) {
                throw new IllegalArgumentException("Acesso ao host de metadados ou restrito bloqueado por segurança (SSRF Protection).");
            }
        }

        validateIpAddresses(host);
    }

    public void validateIpAddresses(String host) {
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException ex) {
            throw new IllegalArgumentException("Não foi possível resolver o host DNS: " + host);
        }

        for (InetAddress addr : addresses) {
            if (addr.isLoopbackAddress() && !allowLocalLoopback) {
                throw new IllegalArgumentException("Endereço IP resolvido como loopback bloqueado por segurança (SSRF).");
            }
            if (addr.isSiteLocalAddress()) {
                throw new IllegalArgumentException("Endereço IP resolvido em faixa privada RFC 1918 bloqueado por segurança (SSRF): " + addr.getHostAddress());
            }
            if (addr.isLinkLocalAddress()) {
                throw new IllegalArgumentException("Endereço IP resolvido em faixa link-local bloqueado por segurança (SSRF): " + addr.getHostAddress());
            }
            if (addr.isMulticastAddress()) {
                throw new IllegalArgumentException("Endereço IP resolvido em faixa multicast bloqueado por segurança (SSRF): " + addr.getHostAddress());
            }

            byte[] bytes = addr.getAddress();

            // Detect and unpack IPv4-mapped IPv6: ::ffff:a.b.c.d
            if (bytes.length == 16) {
                boolean isIpv4Mapped = true;
                for (int i = 0; i < 10; i++) {
                    if (bytes[i] != 0) { isIpv4Mapped = false; break; }
                }
                if (isIpv4Mapped && (bytes[10] & 0xFF) == 0xFF && (bytes[11] & 0xFF) == 0xFF) {
                    bytes = new byte[] { bytes[12], bytes[13], bytes[14], bytes[15] };
                }
            }

            if (bytes.length == 4) {
                int firstOctet = bytes[0] & 0xFF;
                int secondOctet = bytes[1] & 0xFF;
                // 169.254.x.x Cloud metadata check
                if (firstOctet == 169 && secondOctet == 254) {
                    throw new IllegalArgumentException("Endereço IP de metadados em nuvem (169.254.0.0/16) bloqueado por segurança (SSRF).");
                }
                // 10.x.x.x
                if (firstOctet == 10) {
                    throw new IllegalArgumentException("Endereço IP privado (10.0.0.0/8) bloqueado por segurança (SSRF).");
                }
                // 172.16.x.x - 172.31.x.x
                if (firstOctet == 172 && (secondOctet >= 16 && secondOctet <= 31)) {
                    throw new IllegalArgumentException("Endereço IP privado (172.16.0.0/12) bloqueado por segurança (SSRF).");
                }
                // 192.168.x.x
                if (firstOctet == 192 && secondOctet == 168) {
                    throw new IllegalArgumentException("Endereço IP privado (192.168.0.0/16) bloqueado por segurança (SSRF).");
                }
                // 0.0.0.0
                if (firstOctet == 0) {
                    throw new IllegalArgumentException("Endereço IP coringa (0.0.0.0) bloqueado por segurança.");
                }
                // 127.x.x.x loopback check for IPv4
                if (firstOctet == 127 && !allowLocalLoopback) {
                    throw new IllegalArgumentException("Endereço IP loopback (127.0.0.0/8) bloqueado por segurança (SSRF).");
                }
            }
        }
    }
}
