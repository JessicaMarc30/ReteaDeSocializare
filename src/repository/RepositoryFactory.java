package repository;

import domain.Friendship;
import domain.User;
import exceptions.RepositoryException;
import validation.Validation;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Simple Factory: the only place in the application that knows the concrete repository classes.
 * <p>
 * It reads the persistence type and its parameters from a config file and creates
 * both repositories for the same type. The rest of the application only sees {@link Repository}.
 */
public class RepositoryFactory {
    private final String configFile;
    private final Properties properties = new Properties();
    private final RepositoryType type;
    private final List<String> loadWarnings = new ArrayList<>();
    private Repository<Integer, User> userRepository; // the friendship repository needs it

    /**
     * Reads the configuration file.
     * @param configFile the path of the config file, e.g. "src/main/resources/config.properties"
     * @throws RepositoryException if the file cannot be read or repository.type is missing or unknown
     */
    public RepositoryFactory(String configFile) {
        this.configFile = configFile;
        loadProperties();
        this.type = readType();
    }

    /**
     * Creates the user repository for the configured persistence type.
     * Must be called before {@link #createFriendshipRepository}.
     * @param validator the user validator
     * @return the user repository
     * @throws RepositoryException if a needed config value is missing or the data file cannot be read
     */
    public Repository<Integer, User> createUserRepository(Validation<User> validator) {
        switch (type) {
            case MEMORY:
                userRepository = new InMemoryRepository<>(validator);
                return userRepository;
            case FILE:
                String fileName = getRequired("file.users");
                UserFileRepository repository = new UserFileRepository(validator, fileName);
                addWarnings(fileName, repository.getLoadWarnings());
                userRepository = repository;
                return userRepository;
            case DATABASE:
                userRepository = new UserDbRepository(validator,
                        getRequired("db.url"), getRequired("db.user"), getRequired("db.password"));
                return userRepository;
            default:
                throw new RepositoryException("Unsupported repository type: " + type);
        }
    }

    /**
     * Creates the friendship repository for the same persistence type.
     * @param validator the friendship validator
     * @return the friendship repository
     * @throws RepositoryException if a needed config value is missing or the data file cannot be read
     * @throws IllegalStateException if the user repository was not created first
     */
    public Repository<Integer, Friendship> createFriendshipRepository(Validation<Friendship> validator) {
        if (userRepository == null) {
            throw new IllegalStateException("createUserRepository must be called before createFriendshipRepository");
        }
        switch (type) {
            case MEMORY:
                return new InMemoryRepository<>(validator);
            case FILE:
                String fileName = getRequired("file.friendships");
                FriendshipFileRepository repository = new FriendshipFileRepository(validator, fileName, userRepository);
                addWarnings(fileName, repository.getLoadWarnings());
                return repository;
            case DATABASE:
                return new FriendshipDbRepository(validator,
                        getRequired("db.url"), getRequired("db.user"), getRequired("db.password"));
            default:
                throw new RepositoryException("Unsupported repository type: " + type);
        }
    }

    /**
     * @return the lines skipped when the data files were loaded (empty for MEMORY and DATABASE)
     */
    public List<String> getLoadWarnings() {
        return new ArrayList<>(loadWarnings);
    }


    /** Loads config.properties into {@link #properties}. */
    private void loadProperties() {
        if (!Files.exists(Paths.get(configFile))) {
            throw new RepositoryException("Config file not found: " + configFile);
        }
        try (BufferedReader reader = Files.newBufferedReader(Paths.get(configFile), StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new RepositoryException("Cannot read config file " + configFile + ": " + e.getMessage(), e);
        }
    }

    /** Reads repository.type and converts it to the enum. */
    private RepositoryType readType() {
        String value = getRequired("repository.type");
        try {
            return RepositoryType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RepositoryException("Unknown repository.type '" + value + "' in " + configFile
                    + " (expected MEMORY, FILE or DATABASE)", e);
        }
    }

    /** Returns a config value, or throws an error if it is missing or empty. */
    private String getRequired(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new RepositoryException("Missing value for '" + key + "' in " + configFile);
        }
        return value.trim();
    }

    /** Copies the warnings of a file repository, prefixed with the file name. */
    private void addWarnings(String fileName, List<String> warnings) {
        for (String warning : warnings) {
            loadWarnings.add(fileName + ": " + warning);
        }
    }
}