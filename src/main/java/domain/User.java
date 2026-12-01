package domain;

/** A user of the social network. equals and hashCode are inherited from {@link Entity} (by ID). */
public class User extends Entity<Integer> {
    private String firstName;
    private String lastName;

    /**
     * Creates a new user (the ID is set separately).
     * @param firstName the first name
     * @param lastName the last name
     */
    public User(String firstName, String lastName) {
        this.firstName = firstName;
        this.lastName = lastName;
    }

    /** @return the first name */
    public String getFirstName() { return firstName; }

    /** @param firstName the new first name */
    public void setFirstName(String firstName) { this.firstName = firstName; }

    /** @return the last name */
    public String getLastName() { return lastName; }

    /** @param lastName the new last name */
    public void setLastName(String lastName) { this.lastName = lastName; }

    /** @return text of the form "id firstName lastName" */
    @Override
    public String toString() { return getID() + " " + firstName + " " + lastName; }
}