package ru.university.martynov;

import org.h2.jdbcx.JdbcDataSource;
import ru.university.martynov.controller.CmdController;
import ru.university.martynov.repository.ArchiveRepository;
import ru.university.martynov.repository.ArchiveRepositoryDatabaseImpl;
import ru.university.martynov.repository.FileRepository;
import ru.university.martynov.repository.FileRepositoryDatabaseImpl;
import ru.university.martynov.service.ArchiveService;
import ru.university.martynov.service.FileService;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        DataSource ds = createDataSource();
        initializeDatabase(ds);

        ArchiveRepository archiveRepository = new ArchiveRepositoryDatabaseImpl(ds);
        FileRepository fileRepository = new FileRepositoryDatabaseImpl(ds);

        ArchiveService archiveService = new ArchiveService(archiveRepository);
        FileService fileService = new FileService(fileRepository);
        Scanner scanner = new Scanner(System.in);

        CmdController cmdController = new CmdController(archiveService, fileService, scanner);
        cmdController.run();
    }

    public static DataSource createDataSource() {
        JdbcDataSource dataSource = new JdbcDataSource();

        dataSource.setURL("jdbc:h2:./data/archive_db");
        dataSource.setUser("sa");
        dataSource.setPassword("");

        return dataSource;
    }

    public static void initializeDatabase(DataSource dataSource) {
        String createArchiveTable = "CREATE TABLE IF NOT EXISTS archive (" +
                "id UUID PRIMARY KEY, " +
                "title VARCHAR(255) NOT NULL, " +
                "created_at TIMESTAMP NOT NULL" +
                ")";

        String createFileTable = "CREATE TABLE IF NOT EXISTS file (" +
                "id UUID PRIMARY KEY, " +
                "name VARCHAR(255) NOT NULL, " +
                "size_bytes BIGINT NOT NULL, " +
                "archive_id UUID REFERENCES archive(id) ON DELETE CASCADE" +
                ")";

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {

            statement.executeUpdate(createArchiveTable);
            statement.executeUpdate(createFileTable);

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при инициализации базы данных", e);
        }
    }
}