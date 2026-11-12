package repository;

import domain.Entity;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import validation.Validation;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Repository that keeps its entities in memory and saves them in a text file, one per line.
 * <p>
 * Template Method: this class reads and writes the file; subclasses only convert
 * a line to an entity ({@link #extractEntity}) and back ({@link #createEntityAsString}).
 * <p>
 * Subclasses call {@link #load()} at the end of their constructor.
 * The file is rewritten after every successful save, delete or update.
 *
 * @param <ID> the type of the identifier
 * @param <E>  the type of the entity
 */
public abstract class AbstractFileRepository<ID, E extends Entity<ID>> extends InMemoryRepository<ID, E> {
    private final Path filePath;
    private final List<String> loadWarnings = new ArrayList<>();

    /**
     * @param validator the validator, also applied to lines read from the file
     * @param fileName the path of the file
     */
    protected AbstractFileRepository(Validation<E> validator, String fileName) {
        super(validator);
        this.filePath = Paths.get(fileName);
    }

    /**
     * Converts a line from the file into an entity.
     * @param line the line read from the file
     * @return the entity
     * @throws RepositoryException if the line has a wrong format
     * @throws ValidationException if the data on the line is not valid
     */
    protected abstract E extractEntity(String line);

    /**
     * Converts an entity into the line written in the file.
     * @param entity the entity
     * @return the line, with the fields separated by ';'
     */
    protected abstract String createEntityAsString(E entity);

    /**
     * @return a copy of the messages for the lines skipped at load (line number and reason)
     */
    public List<String> getLoadWarnings() {
        return new ArrayList<>(loadWarnings);
    }

    /**
     * Loads the entities from the file. A missing file means an empty repository
     * (the file is created at the first save). Invalid lines are skipped and reported.
     * @throws RepositoryException if the file exists but cannot be read
     */
    protected final void load() {
        if (!Files.exists(filePath)) {
            return; // missing file -> start empty
        }
        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue; // skip empty lines
                }
                loadLine(line, lineNumber);
            }
        } catch (IOException e) {
            throw new RepositoryException("Cannot read file " + filePath + ": " + e.getMessage(), e);
        }
    }

    /** Converts one line and adds it to memory; an invalid line is skipped and reported. */
    private void loadLine(String line, int lineNumber) {
        try {
            E entity = extractEntity(line); // subclass step

            if (super.save(entity) != null) {
                loadWarnings.add("Line " + lineNumber + " ignored: ID already exists (" + line + ")");
            }
        } catch (RepositoryException | ValidationException e) {
            loadWarnings.add("Line " + lineNumber + " ignored: " + e.getMessage() + " (" + line + ")");
        }
    }

    /** Writes all entities to the file, creating the folder if needed. */
    private void writeToFile() {
        try {
            Path parent = filePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent); // create data/ if missing
            }
            try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
                for (E entity : entities.values()) {
                    writer.write(createEntityAsString(entity)); // subclass step
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            throw new RepositoryException("Cannot write file " + filePath + ": " + e.getMessage(), e);
        }
    }

    /**
     * Saves in memory and, if successful, rewrites the file.
     * @throws RepositoryException if the file cannot be written
     */
    @Override
    public E save(E entity) {
        E result = super.save(entity);
        if (result == null) { // null = saved
            writeToFile();
        }
        return result;
    }

    /**
     * Deletes from memory and, if the entity existed, rewrites the file.
     * @throws RepositoryException if the file cannot be written
     */
    @Override
    public E delete(ID id) {
        E result = super.delete(id);
        if (result != null) { // not null = deleted
            writeToFile();
        }
        return result;
    }

    /**
     * Updates in memory and, if successful, rewrites the file.
     * @throws RepositoryException if the file cannot be written
     */
    @Override
    public E update(E entity) {
        E result = super.update(entity);
        if (result == null) { // null = updated
            writeToFile();
        }
        return result;
    }
}