package repository;

import exceptions.RepositoryException;

import java.sql.SQLException;

/**
 * Converts a {@link SQLException} into a {@link RepositoryException} whose message
 * tells the user what went wrong (database stopped, wrong password, constraint violated...),
 * without exposing a stack trace.
 */
final class SqlErrors {

    private SqlErrors() {
    }

    /**
     * Wraps a SQL error into a repository error with a readable message.
     *
     * @param action what the repository was doing, e.g. "saving the user"
     * @param e      the SQL error thrown by JDBC
     * @return the exception to throw (the original SQLException is kept as its cause)
     */
    static RepositoryException wrap(String action, SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        String message;
        if (state.startsWith("08")) {            // connection exceptions: server stopped, wrong URL or port
            message = "Cannot connect to the database. Check that PostgreSQL is running and that db.url is correct.";
        } else if (state.equals("28P01") || state.equals("28000")) { // wrong user or password
            message = "Database login failed. Check db.user and db.password in config.properties.";
        } else if (state.equals("3D000")) {      // database does not exist
            message = "The database does not exist. Create the database 'socialnetwork' first.";
        } else if (state.equals("42P01")) {      // table does not exist
            message = "A table is missing. Run sql/socialnetwork.sql in pgAdmin first.";
        } else if (state.equals("23503")) {      // foreign key violated
            message = "Error while " + action + ": a referenced user does not exist.";
        } else if (state.equals("23505")) {      // unique or primary key violated
            message = "Error while " + action + ": this record already exists.";
        } else if (state.equals("23514")) {      // CHECK violated (id1 < id2)
            message = "Error while " + action + ": the data breaks a database rule (the smaller user ID must come first).";
        } else if (state.equals("23502")) {      // NOT NULL violated
            message = "Error while " + action + ": a required value is missing.";
        } else {
            message = "Database error while " + action + ".";
        }
        return new RepositoryException(message, e);
    }
}