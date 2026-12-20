
package ru.university.martynov.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.university.martynov.api.CreateFileRequest;
import ru.university.martynov.api.UpdateFileRequest;
import ru.university.martynov.exception.FileNotFoundException;
import ru.university.martynov.model.File;
import ru.university.martynov.service.FileService;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @GetMapping
    public List<File> getAllFiles() {
        return fileService.getAll();
    }

    @GetMapping("/{id}")
    public File getFileById(@PathVariable("id") UUID id) {
        Optional<File> optionalFile = fileService.getById(id);

        if (optionalFile.isEmpty()) {
            throw new FileNotFoundException(id);
        }

        return optionalFile.get();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public File createFile(@RequestBody CreateFileRequest request) {

        validateFile(request.name(), request.sizeBytes());

        File file = new File(
                UUID.randomUUID(),
                request.name(),
                request.sizeBytes()
        );

        return fileService.create(file);
    }

    @PutMapping("/{id}")
    public File updateFile(
            @PathVariable("id") UUID id,
            @RequestBody UpdateFileRequest request) {

        validateFile(request.name(), request.sizeBytes());

        File file = new File(
                id,
                request.name(),
                request.sizeBytes()
        );

        return fileService.update(file);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFile(@PathVariable("id") UUID id) {
        fileService.deleteById(id);
    }

    private void validateFile(String name, long sizeBytes) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Имя файла не может быть пустым");
        }

        if (name.length() > 255) {
            throw new IllegalArgumentException("Имя файла слишком длинное");
        }

        if (sizeBytes < 0) {
            throw new IllegalArgumentException("Размер файла не может быть отрицательным");
        }
    }
}
