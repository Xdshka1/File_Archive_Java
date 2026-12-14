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
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        DataSource ds = createDataSource();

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
}