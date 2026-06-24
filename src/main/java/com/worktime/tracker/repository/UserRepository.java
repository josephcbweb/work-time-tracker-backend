package com.worktime.tracker.repository;

import com.worktime.tracker.model.User;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import jakarta.annotation.PostConstruct;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe CSV database repository managing persistence for User entities.
 */
@Repository
public class UserRepository {

    private final String csvPathStr;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final AtomicLong idGenerator = new AtomicLong(0);

    public UserRepository(@Value("${app.csv.users-path:data/users.csv}") String csvPathStr) {
        this.csvPathStr = csvPathStr;
    }

    /**
     * Initializes the CSV file and header if not present. Logs/sets max ID on startup.
     */
    @PostConstruct
    public void init() {
        lock.writeLock().lock();
        try {
            Path path = Paths.get(csvPathStr);
            if (!Files.exists(path)) {
                if (path.getParent() != null) {
                    Files.createDirectories(path.getParent());
                }
                try (BufferedWriter writer = Files.newBufferedWriter(path);
                     CSVPrinter csvPrinter = new CSVPrinter(writer, CSVFormat.DEFAULT
                             .withHeader("id", "username", "passwordHash", "createdAt"))) {
                    csvPrinter.flush();
                }
            } else {
                long maxId = 0;
                try (Reader reader = Files.newBufferedReader(path);
                     CSVParser csvParser = new CSVParser(reader, CSVFormat.DEFAULT
                             .withHeader("id", "username", "passwordHash", "createdAt")
                             .withSkipHeaderRecord(true))) {
                    for (CSVRecord record : csvParser) {
                        try {
                            long id = Long.parseLong(record.get("id"));
                            if (id > maxId) {
                                maxId = id;
                            }
                        } catch (NumberFormatException e) {
                            // Skip corrupted records
                        }
                    }
                }
                idGenerator.set(maxId);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to initialize CSV database: " + csvPathStr, e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Reads all users from the CSV file.
     */
    public List<User> findAll() {
        lock.readLock().lock();
        try {
            List<User> users = new ArrayList<>();
            Path path = Paths.get(csvPathStr);
            if (!Files.exists(path)) {
                return users;
            }
            try (Reader reader = Files.newBufferedReader(path);
                 CSVParser csvParser = new CSVParser(reader, CSVFormat.DEFAULT
                         .withHeader("id", "username", "passwordHash", "createdAt")
                         .withSkipHeaderRecord(true))) {
                for (CSVRecord record : csvParser) {
                    User user = new User(
                            Long.parseLong(record.get("id")),
                            record.get("username"),
                            record.get("passwordHash"),
                            Instant.parse(record.get("createdAt"))
                    );
                    users.add(user);
                }
            }
            return users;
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read CSV database", e);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Find a user by username (case-insensitive check).
     */
    public Optional<User> findByUsername(String username) {
        if (username == null) return Optional.empty();
        return findAll().stream()
                .filter(u -> username.equalsIgnoreCase(u.getUsername()))
                .findFirst();
    }

    /**
     * Checks if a user already exists with the given username (case-insensitive).
     */
    public boolean existsByUsername(String username) {
        if (username == null) return false;
        return findAll().stream()
                .anyMatch(u -> username.equalsIgnoreCase(u.getUsername()));
    }

    /**
     * Saves a user (appends or overwrites if ID matches). Returns the saved user with an allocated ID.
     */
    public User save(User user) {
        lock.writeLock().lock();
        try {
            if (user.getId() == null) {
                user.setId(idGenerator.incrementAndGet());
            }
            if (user.getCreatedAt() == null) {
                user.setCreatedAt(Instant.now());
            }

            List<User> allUsers = findAll();
            allUsers.removeIf(u -> u.getId().equals(user.getId()));
            allUsers.add(user);

            Path path = Paths.get(csvPathStr);
            try (BufferedWriter writer = Files.newBufferedWriter(path);
                 CSVPrinter csvPrinter = new CSVPrinter(writer, CSVFormat.DEFAULT
                         .withHeader("id", "username", "passwordHash", "createdAt"))) {
                for (User u : allUsers) {
                    csvPrinter.printRecord(
                            u.getId(),
                            u.getUsername(),
                            u.getPasswordHash(),
                            u.getCreatedAt().toString()
                    );
                }
                csvPrinter.flush();
            }
            return user;
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write to CSV database", e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Clears all users from the CSV repository. Primarily used for testing.
     */
    public void clear() {
        lock.writeLock().lock();
        try {
            Path path = Paths.get(csvPathStr);
            Files.deleteIfExists(path);
            idGenerator.set(0);
            init();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            lock.writeLock().unlock();
        }
    }
}
