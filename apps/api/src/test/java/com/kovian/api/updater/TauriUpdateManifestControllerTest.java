package com.kovian.api.updater;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestParam;

class TauriUpdateManifestControllerTest {

    @Test
    void resolvesRequestedChannelFromQueryParameter() throws Exception {
        ReleaseManagerService releaseManager = mock(ReleaseManagerService.class);
        ArtifactStorageService storageService = mock(ArtifactStorageService.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(request.getLocalPort()).thenReturn(18741);
        when(releaseManager.findLatestTauriUpdaterArtifact(
            "STABLE",
            "windows-x64",
            "1.0.0",
            "tauri-updater"
        )).thenReturn(Optional.empty());

        TauriUpdateManifestController controller =
            new TauriUpdateManifestController(releaseManager, storageService);

        var response = controller.latest("windows-x86_64", "1.0.0", "STABLE", request);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(releaseManager).findLatestTauriUpdaterArtifact(
            "STABLE",
            "windows-x64",
            "1.0.0",
            "tauri-updater"
        );

        var method = TauriUpdateManifestController.class.getMethod(
            "latest",
            String.class,
            String.class,
            String.class,
            HttpServletRequest.class
        );
        RequestParam channelParam = method.getParameters()[2].getAnnotation(RequestParam.class);
        assertEquals("channel", channelParam.name());
        assertEquals("BETA", channelParam.defaultValue());
    }
}