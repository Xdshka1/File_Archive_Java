
package ru.university.martynov.api;

public record UpdateFileRequest(
        String name,
        long sizeBytes
) {
}
