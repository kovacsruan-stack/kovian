package com.dev.quikkkk.modules.storage;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.BusinessUnitAccessPolicy;
import com.dev.quikkkk.modules.storage.config.ObjectStorageProperties;
import com.dev.quikkkk.modules.storage.dto.StoragePresignRequest;
import com.dev.quikkkk.modules.storage.repository.StorageObjectRepository;
import com.dev.quikkkk.modules.storage.service.impl.ObjectStorageServiceImpl;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import io.minio.MinioClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ObjectStorageServiceImplTest {

    @Mock private StorageObjectRepository repository;
    @Mock private MinioClient minio;
    @Mock private BusinessUnitAccessPolicy units;
    @Mock private TrainerClientAccessPolicy clientAccessPolicy;
    @Mock private ClientProfileUtils clientProfileUtils;

    private ObjectStorageProperties properties;
    private ObjectStorageServiceImpl service;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        properties = new ObjectStorageProperties();
        properties.setMaxUploadBytes(1024L);
        properties.setPresignedMinutes(15);
        properties.setBucket("team-rk");

        service = new ObjectStorageServiceImpl(
                repository,
                minio,
                properties,
                units,
                clientAccessPolicy,
                clientProfileUtils
        );

        principal = new UserPrincipal("user-1", "user@example.com", Set.of("TRAINER"));
    }

    @Test
    void shouldRejectUnknownObjectTypeBeforeCreatingMetadata() {
        StoragePresignRequest request = request("UNKNOWN", "application/pdf", 100);

        assertThatThrownBy(() -> service.presignUpload(request, principal))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Tipo de arquivo não permitido.");

        verifyNoInteractions(repository, units, minio);
    }

    @Test
    void shouldRejectOversizedUploadBeforeCreatingMetadata() {
        StoragePresignRequest request = request("STUDENT_DOCUMENT", "application/pdf", 1025);

        assertThatThrownBy(() -> service.presignUpload(request, principal))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Arquivo acima do limite permitido.");

        verifyNoInteractions(repository, units, minio);
    }

    @Test
    void shouldRejectDocumentContentTypeBeforeCreatingMetadata() {
        StoragePresignRequest request = request("STUDENT_DOCUMENT", "application/zip", 100);

        assertThatThrownBy(() -> service.presignUpload(request, principal))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Formato de documento não permitido.");

        verifyNoInteractions(repository, units, minio);
    }

    @Test
    void shouldRejectVideoWithNonVideoContentTypeBeforeCreatingMetadata() {
        StoragePresignRequest request = request("EXERCISE_VIDEO", "image/png", 100);

        assertThatThrownBy(() -> service.presignUpload(request, principal))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("vídeo.");

        verifyNoInteractions(repository, units, minio);
    }

    @Test
    void shouldRejectImageWithNonImageContentTypeBeforeCreatingMetadata() {
        StoragePresignRequest request = request("EXERCISE_IMAGE", "video/mp4", 100);

        assertThatThrownBy(() -> service.presignUpload(request, principal))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("imagem.");

        verifyNoInteractions(repository, units, minio);
    }

    @Test
    void shouldAllowConfiguredMaximumUploadSizeToReachAuthorizationLayer() {
        StoragePresignRequest request = request("CONTENT_DOCUMENT", "application/pdf", 1024);
        when(units.resolve(principal)).thenReturn("unit-1");

        var response = service.presignUpload(request, principal);

        assertThat(response.getMaxUploadBytes()).isEqualTo(1024L);
        org.mockito.Mockito.verify(units).resolve(principal);
    }

    private StoragePresignRequest request(String type, String contentType, long size) {
        StoragePresignRequest request = new StoragePresignRequest();
        request.setObjectType(type);
        request.setFilename("arquivo.pdf");
        request.setContentType(contentType);
        request.setSizeBytes(size);
        request.setEntityType("CONTENT");
        request.setEntityId("content-1");
        return request;
    }
}
