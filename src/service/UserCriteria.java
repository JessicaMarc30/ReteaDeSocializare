package service;

import domain.User;

import java.util.function.Predicate;

/**
 * Search criteria for users: static methods that return a {@link Predicate}.
 * The criteria can be combined with and / or / negate, so the repository
 * needs no findBy... methods.
 */
public class UserCriteria {

    private UserCriteria(){};

    /**
     * @param prefix the searched prefix
     * @return the condition "the last name starts with the given prefix"
     */
    public static Predicate<User> lastNameStartsWith(String prefix){
        return user -> user.getLastName().startsWith(prefix);
    }


    /**
     * @param prefix the searched prefix
     * @return the condition "the first name starts with the given prefix"
     */
    public static Predicate<User> firstNameStartsWith(String prefix){
        return user -> user.getFirstName().startsWith(prefix);
    }
}
