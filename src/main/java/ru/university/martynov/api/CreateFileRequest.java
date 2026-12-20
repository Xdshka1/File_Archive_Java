
package ru.university.martynov.api;

public record CreateFileRequest(
        String name,
        long sizeBytes
) {
}
