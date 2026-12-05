package ru.university.martynov.repository;

import ru.university.martynov.model.File;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class FileRepositoryDatabaseImpl implements FileRepository {

    private final DataSource dataSource;

    public FileRepositoryDatabaseImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<File> getAll() {
        String query = "SELECT * FROM file";

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(query)) {

            List<File> files = new ArrayList<>();
            while (resultSet.next()) {
                File file = new File(
                        (UUID) resultSet.getObject("id"),
                        resultSet.getString("name"),
                        resultSet.getString("path"),
                        resultSet.getLong("size_bytes")
                );
                files.add(file);
            }

            return files;
        } catch (Exception e) {
            System.out.println("Ошибка при получении списка файлов из базы данных: " + e.getMessage());
            return List.of();
        }
    }

    @Override
    public File create(File file) {
        String query = "INSERT INTO file (id, name, path, size_bytes) VALUES (?, ?, ?, ?)";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setObject(1, file.getId());
            statement.setString(2, file.getName());
            statement.setString(3, file.getPath());
            statement.setLong(4, file.getSizeBytes());
            statement.executeUpdate();

            return file;
        } catch (Exception e) {
            throw new RuntimeException("Ошибка при сохранении файла в базу данных", e);
        }
    }

    @Override
    public File update(File updatedFile) {
        String query = "UPDATE file SET name = ?, path = ?, size_bytes = ? WHERE id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setString(1, updatedFile.getName());
            statement.setString(2, updatedFile.getPath());
            statement.setLong(3, updatedFile.getSizeBytes());
            statement.setObject(4, updatedFile.getId());
            statement.executeUpdate();

            return updatedFile;
        } catch (Exception e) {
            throw new RuntimeException("Ошибка при обновлении файла в базу данных", e);
        }
    }

    @Override
    public boolean delete(UUID id) {
        String query = "DELETE FROM file WHERE id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setObject(1, id);
            int affectedRows = statement.executeUpdate();
            return affectedRows > 0;
        } catch (Exception e) {
            System.out.println("Ошибка при удалении файла из базы данных: " + e.getMessage());
            return false;
        }
    }

    @Override
    public Optional<File> getById(UUID id) {
        String query = "SELECT * FROM file WHERE id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setObject(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    File file = new File(
                            (UUID) resultSet.getObject("id"),
                            resultSet.getString("name"),
                            resultSet.getString("path"),
                            resultSet.getLong("size_bytes")
                    );
                    return Optional.of(file);
                }
            }
            return Optional.empty();
        } catch (Exception e) {
            System.out.println("Ошибка при поиске файла по идентификатору в базе данных: " + e.getMessage());
            return Optional.empty();
        }
    }
}