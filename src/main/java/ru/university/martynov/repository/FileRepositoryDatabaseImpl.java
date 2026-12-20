
package ru.university.martynov.repository;

import org.springframework.stereotype.Repository;
import org.springframework.context.annotation.DependsOn;
import ru.university.martynov.model.File;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@DependsOn("archiveRepositoryDatabaseImpl")
public class FileRepositoryDatabaseImpl implements FileRepository {

    private final DataSource dataSource;

    public FileRepositoryDatabaseImpl(DataSource dataSource) {
        this.dataSource = dataSource;
        initTable();
    }

    private void initTable() {
        String sql = "CREATE TABLE IF NOT EXISTS file (" +
                "id UUID PRIMARY KEY, " +
                "name VARCHAR(255) NOT NULL, " +
                "size_bytes BIGINT NOT NULL, " +
                "archive_id UUID REFERENCES archive(id) ON DELETE CASCADE" +
                ")";

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при инициализации таблицы file", e);
        }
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
        String query = "INSERT INTO file (id, name, size_bytes) VALUES (?, ?, ?)";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setObject(1, file.getId());
            statement.setString(2, file.getName());
            statement.setLong(3, file.getSizeBytes());
            statement.executeUpdate();

            return file;
        } catch (Exception e) {
            throw new RuntimeException("Ошибка при сохранении файла в базу данных", e);
        }
    }

    @Override
    public File update(File updatedFile) {
        String query = "UPDATE file SET name = ?, size_bytes = ? WHERE id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setString(1, updatedFile.getName());
            statement.setLong(2, updatedFile.getSizeBytes());
            statement.setObject(3, updatedFile.getId());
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