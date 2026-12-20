
package ru.university.martynov.repository;

import org.springframework.stereotype.Repository;
import ru.university.martynov.model.Archive;
import ru.university.martynov.model.File;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ArchiveRepositoryDatabaseImpl implements ArchiveRepository {

    private final DataSource dataSource;

    public ArchiveRepositoryDatabaseImpl(DataSource dataSource) {
        this.dataSource = dataSource;
        initTable();
    }

    private void initTable() {
        String sql = "CREATE TABLE IF NOT EXISTS archive (" +
                "id UUID PRIMARY KEY, " +
                "title VARCHAR(255) NOT NULL, " +
                "created_at TIMESTAMP NOT NULL" +
                ")";

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при инициализации таблицы archive", e);
        }
    }

    @Override
    public List<Archive> getAll() {
        String query = "SELECT * FROM archive";

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(query)) {

            List<Archive> archives = new ArrayList<>();
            while (resultSet.next()) {
                UUID id = (UUID) resultSet.getObject("id");
                String title = resultSet.getString("title");
                LocalDateTime createdAt = resultSet.getTimestamp("created_at").toLocalDateTime();
                List<File> files = getFilesByArchiveId(connection, id);

                Archive archive = new Archive(id, title, createdAt, files);
                archives.add(archive);
            }

            return archives;
        } catch (Exception e) {
            System.out.println("Ошибка при получении списка архивов из базы данных: " + e.getMessage());
            return List.of();
        }
    }

    @Override
    public Archive create(Archive archive) {
        String query = "INSERT INTO archive (id, title, created_at) VALUES (?, ?, ?)";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setObject(1, archive.getId());
            statement.setString(2, archive.getTitle());
            statement.setTimestamp(3, Timestamp.valueOf(archive.getCreatedAt()));
            statement.executeUpdate();

            return archive;
        } catch (Exception e) {
            throw new RuntimeException("Ошибка при сохранении архива в базу данных", e);
        }
    }

    @Override
    public Archive update(Archive updatedArchive) {
        String updateArchiveQuery = "UPDATE archive SET title = ? WHERE id = ?";
        String detachFilesQuery = "UPDATE file SET archive_id = NULL WHERE archive_id = ?";
        String attachFileQuery = "UPDATE file SET archive_id = ? WHERE id = ?";

        try (Connection connection = dataSource.getConnection()) {
            try (PreparedStatement stmt = connection.prepareStatement(updateArchiveQuery)) {
                stmt.setString(1, updatedArchive.getTitle());
                stmt.setObject(2, updatedArchive.getId());
                stmt.executeUpdate();
            }

            try (PreparedStatement detachStmt = connection.prepareStatement(detachFilesQuery)) {
                detachStmt.setObject(1, updatedArchive.getId());
                detachStmt.executeUpdate();
            }

            for (File file : updatedArchive.getFiles()) {
                try (PreparedStatement attachStmt = connection.prepareStatement(attachFileQuery)) {
                    attachStmt.setObject(1, updatedArchive.getId());
                    attachStmt.setObject(2, file.getId());
                    attachStmt.executeUpdate();
                }
            }

            return updatedArchive;
        } catch (Exception e) {
            throw new RuntimeException("Ошибка при обновлении архива в базе данных", e);
        }
    }

    @Override
    public boolean delete(UUID id) {
        String query = "DELETE FROM archive WHERE id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setObject(1, id);
            int affectedRows = statement.executeUpdate();
            return affectedRows > 0;
        } catch (Exception e) {
            System.out.println("Ошибка при удалении архива из базы данных: " + e.getMessage());
            return false;
        }
    }

    @Override
    public Optional<Archive> getById(UUID id) {
        String query = "SELECT * FROM archive WHERE id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setObject(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    String title = resultSet.getString("title");
                    LocalDateTime createdAt = resultSet.getTimestamp("created_at").toLocalDateTime();
                    List<File> files = getFilesByArchiveId(connection, id);

                    Archive archive = new Archive(id, title, createdAt, files);
                    return Optional.of(archive);
                }
            }
            return Optional.empty();
        } catch (Exception e) {
            System.out.println("Ошибка при поиске архива по идентификатору в базе данных: " + e.getMessage());
            return Optional.empty();
        }
    }

    private List<File> getFilesByArchiveId(Connection connection, UUID archiveId) {
        String query = "SELECT * FROM file WHERE archive_id = ?";
        List<File> files = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setObject(1, archiveId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    File file = new File(
                            (UUID) rs.getObject("id"),
                            rs.getString("name"),
                            rs.getLong("size_bytes")
                    );
                    files.add(file);
                }
            }
        } catch (Exception e) {
            System.out.println("Ошибка при загрузке файлов архива из базы данных: " + e.getMessage());
            return List.of();
        }
        return files;
    }
}