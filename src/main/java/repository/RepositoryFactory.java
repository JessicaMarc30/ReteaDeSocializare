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
import java.util.*;
import java.util.function.Supplier;

import domain.CererePrietenie;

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
     *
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
     * Instead of a switch, each type is mapped to a Supplier (the recipe that creates
     * the repository); only the recipe of the chosen type is executed, by get().
     * Must be called before {@link #createFriendshipRepository}.
     *
     * @param validator the user validator
     * @return the user repository
     * @throws RepositoryException if a needed config value is missing or the data file cannot be read
     */
    public Repository<Integer, User> createUserRepository(Validation<User> validator) {
        Map<RepositoryType, Supplier<Repository<Integer, User>>> creators = new EnumMap<>(RepositoryType.class);

        creators.put(RepositoryType.MEMORY, () -> new InMemoryRepository<>(validator));

        creators.put(RepositoryType.FILE, () -> {
            String fileName = getRequired("file.users");
            UserFileRepository repository = new UserFileRepository(validator, fileName);
            addWarnings(fileName, repository.getLoadWarnings());
            return repository;
        });

        creators.put(RepositoryType.DATABASE, () -> new UserDbRepository(validator,
                getRequired("db.url"), getRequired("db.user"), getRequired("db.password")));

        Supplier<Repository<Integer, User>> creator = creators.get(type); // reteta tipului din config
        if (creator == null) {
            throw new RepositoryException("Unsupported repository type: " + type); // fostul "default"
        }
        userRepository = creator.get(); // abia aici se creeaza repository-ul
        return userRepository;
    }


    /**
     * Creates the friendship repository for the same persistence type, with the same
     * Map of Suppliers instead of a switch.
     *
     * @param validator the friendship validator
     * @return the friendship repository
     * @throws RepositoryException   if a needed config value is missing or the data file cannot be read
     * @throws IllegalStateException if the user repository was not created first
     */
    public Repository<Integer, Friendship> createFriendshipRepository(Validation<Friendship> validator) {
        if (userRepository == null) {
            throw new IllegalStateException("createUserRepository must be called before createFriendshipRepository");
        }
        Map<RepositoryType, Supplier<Repository<Integer, Friendship>>> creators = new EnumMap<>(RepositoryType.class);

        creators.put(RepositoryType.MEMORY, () -> new InMemoryRepository<>(validator));

        creators.put(RepositoryType.FILE, () -> {
            String fileName = getRequired("file.friendships");
            FriendshipFileRepository repository = new FriendshipFileRepository(validator, fileName, userRepository);
            addWarnings(fileName, repository.getLoadWarnings());
            return repository;
        });

        creators.put(RepositoryType.DATABASE, () -> new FriendshipDbRepository(validator,
                getRequired("db.url"), getRequired("db.user"), getRequired("db.password")));

        Supplier<Repository<Integer, Friendship>> creator = creators.get(type);
        if (creator == null) {
            throw new RepositoryException("Unsupported repository type: " + type);
        }
        return creator.get();
    }


    /**
     * Creates the friend request repository. Requests exist only in the database.
     *
     * @param validator the friend request validator
     * @return the friend request repository
     * @throws RepositoryException if repository.type is not DATABASE or a config value is missing
     */
    public Repository<Long, CererePrietenie> createCererePrietenieRepository(Validation<CererePrietenie> validator) {
        if (type != RepositoryType.DATABASE) {
            throw new RepositoryException("The graphical interface needs repository.type=DATABASE in " + configFile);
        }
        return new CererePrietenieDbRepository(validator,
                getRequired("db.url"), getRequired("db.user"), getRequired("db.password"));
    }


    /**
     * @return the lines skipped when the data files were loaded (empty for MEMORY and DATABASE)
     */
    public List<String> getLoadWarnings() {
        return new ArrayList<>(loadWarnings);
    }


    /**
     * Loads config.properties into {@link #properties}.
     */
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

    /**
     * Reads repository.type and converts it to the enum.
     */
    private RepositoryType readType() {
        String value = getRequired("repository.type");
        try {
            return RepositoryType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RepositoryException("Unknown repository.type '" + value + "' in " + configFile
                    + " (expected MEMORY, FILE or DATABASE)", e);
        }
    }

    /**
     * Returns a config value, or throws an error if it is missing or empty.
     */
    private String getRequired(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new RepositoryException("Missing value for '" + key + "' in " + configFile);
        }
        return value.trim();
    }

    /**
     * Copies the warnings of a file repository, prefixed with the file name.
     */
    private void addWarnings(String fileName, List<String> warnings) {
        warnings.stream()
                .map(warning -> fileName + ": " + warning)
                .forEach(loadWarnings::add);
    }


    /**
     * Reads the page size used when lists are shown on pages.
     *
     * @return the value of page.size, a positive number
     * @throws RepositoryException if page.size is missing, is not a number or is not positive
     */
    public int getPageSize() {
        String value = getRequired("page.size");                     // lipseste din config -> eroare clara
        try {
            int pageSize = Integer.parseInt(value);                  // text -> numar
            if (pageSize <= 0) {
                throw new RepositoryException("page.size must be greater than 0 in " + configFile);
            }
            return pageSize;
        } catch (NumberFormatException e) {                          // nu e numar: page.size=abc
            throw new RepositoryException("page.size must be a number in " + configFile
                    + " (found '" + value + "')", e);
        }
    }
}


