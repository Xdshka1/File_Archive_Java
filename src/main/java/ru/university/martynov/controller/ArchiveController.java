
package ru.university.martynov.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.university.martynov.api.CreateArchiveRequest;
import ru.university.martynov.api.UpdateArchiveRequest;
import ru.university.martynov.api.CreateFileRequest;
import ru.university.martynov.api.RemoveFileRequest;
import ru.university.martynov.exception.ArchiveNotFoundException;
import ru.university.martynov.model.Archive;
import ru.university.martynov.model.File;
import ru.university.martynov.service.ArchiveService;
import ru.university.martynov.service.FileService;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/archives")
public class ArchiveController {

    private final ArchiveService archiveService;
    private final FileService fileService;

    public ArchiveController(ArchiveService archiveService,
                             FileService fileService) {
        this.archiveService = archiveService;
        this.fileService = fileService;
    }

    @GetMapping
    public List<Archive> getAllArchives() {
        return archiveService.getAll();
    }

    @GetMapping("/{id}")
    public Archive getArchiveById(@PathVariable("id") UUID id) {
        Optional<Archive> optionalArchive = archiveService.getById(id);

        if (optionalArchive.isEmpty()) {
            throw new ArchiveNotFoundException(id);
        }

        return optionalArchive.get();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Archive createArchive(@RequestBody CreateArchiveRequest request) {
        Archive archive = new Archive(request.title());

        return archiveService.create(archive);
    }

    @PutMapping("/{id}")
    public Archive updateArchive(
            @PathVariable("id") UUID id,
            @RequestBody UpdateArchiveRequest request) {

        Archive archive = getArchiveById(id);
        archive.setTitle(request.title());

        return archiveService.update(archive);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteArchive(@PathVariable("id") UUID id) {
        archiveService.deleteById(id);
    }

    @PostMapping("/{id}/files")
    @ResponseStatus(HttpStatus.CREATED)
    public File addFileToArchive(
            @PathVariable("id") UUID id,
            @RequestBody CreateFileRequest request) {

        getArchiveById(id);

        if (request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("Имя файла не может быть пустым");
        }

        if (request.name().length() > 255) {
            throw new IllegalArgumentException("Имя файла слишком длинное");
        }

        if (request.sizeBytes() < 0) {
            throw new IllegalArgumentException("Размер файла не может быть отрицательным");
        }

        File file = new File(
                UUID.randomUUID(),
                request.name(),
                request.sizeBytes()
        );

        fileService.create(file);
        archiveService.addFileToArchive(id, file);

        return file;
    }

    @DeleteMapping("/{id}/files")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFileFromArchive(
            @PathVariable("id") UUID id,
            @RequestBody RemoveFileRequest request) {

        archiveService.removeFileFromArchive(
                id,
                request.fileName()
        );
    }

    @GetMapping("/{id}/files")
    public List<File> getFilesInArchive(@PathVariable("id") UUID id) {
        return archiveService.getFilesInArchive(id);
    }
}
