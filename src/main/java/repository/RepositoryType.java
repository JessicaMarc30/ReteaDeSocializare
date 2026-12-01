package repository;

/** The kind of persistence used by the application, chosen in config.properties. */
public enum RepositoryType {
    /** Data is kept only in memory and lost when the application closes. */
    MEMORY,
    /** Data is kept in text files (data/...). */
    FILE,
    /** Data is kept in a database ( lab 4). */
    DATABASE
}