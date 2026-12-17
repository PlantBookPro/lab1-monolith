package com.plantarena.files.presentation.web;

import com.plantarena.files.application.dto.FileResult;
import com.plantarena.files.application.usecase.DeleteFileUseCase;
import com.plantarena.files.application.usecase.DownloadFileUseCase;
import com.plantarena.files.application.usecase.GetFileMetadataUseCase;
import com.plantarena.files.application.usecase.ListFilesUseCase;
import com.plantarena.files.application.usecase.UploadFileUseCase;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.CurrentActorProvider;
import com.plantarena.shared.web.PaginationParams;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/storage/files")
@RequiredArgsConstructor
@Tag(name = "files")
public class FileController {

    private final UploadFileUseCase uploadFile;
    private final DownloadFileUseCase downloadFile;
    private final GetFileMetadataUseCase getFileMetadata;
    private final ListFilesUseCase listFiles;
    private final DeleteFileUseCase deleteFile;
    private final CurrentActorProvider currentActorProvider;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(operationId = "files-upload",
        summary = "Загрузить файл в файловый сервис (до 20 MiB; USER и выше)")
    public ResponseEntity<FileResponse> upload(@RequestParam("file") MultipartFile file)
            throws IOException {
        CurrentActor actor = currentActorProvider.currentActor();
        FileResult result = uploadFile.upload(
            actor, file.getOriginalFilename(), file.getContentType(), file.getBytes());
        return ResponseEntity
            .created(URI.create("/api/v1/storage/files/" + result.id()))
            .body(FileResponse.from(result));
    }

    @GetMapping
    @Operation(operationId = "files-list",
        summary = "Список загруженных файлов текущего пользователя")
    public ResponseEntity<List<FileResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PaginationParams pagination = PaginationParams.of(page, size);
        CurrentActor actor = currentActorProvider.currentActor();
        ListFilesUseCase.FileListResult result = listFiles.list(actor, pagination.page(), pagination.size());
        List<FileResponse> body = result.items().stream().map(FileResponse::from).toList();
        return ResponseEntity.ok()
            .header("X-Total-Count", Long.toString(result.total()))
            .body(body);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "files-download",
        summary = "Скачать файл по идентификатору (владелец или ADMIN)")
    public ResponseEntity<byte[]> download(@PathVariable UUID id) {
        CurrentActor actor = currentActorProvider.currentActor();
        DownloadFileUseCase.DownloadedFile downloaded = downloadFile.download(actor, id);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(downloaded.contentType()))
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(downloaded.originalFilename()).build().toString())
            .contentLength(downloaded.content().length)
            .body(downloaded.content());
    }

    @GetMapping("/{id}/metadata")
    @Operation(operationId = "files-get-metadata",
        summary = "Получить метаданные файла (владелец или ADMIN)")
    public FileResponse metadata(@PathVariable UUID id) {
        CurrentActor actor = currentActorProvider.currentActor();
        return FileResponse.from(getFileMetadata.get(actor, id));
    }

    @DeleteMapping("/{id}")
    @Operation(operationId = "files-delete",
        summary = "Удалить файл (владелец или ADMIN)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        CurrentActor actor = currentActorProvider.currentActor();
        deleteFile.delete(actor, id);
        return ResponseEntity.noContent().build();
    }
}
