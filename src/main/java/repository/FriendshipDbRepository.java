package repository;

import domain.Friendship;
import validation.Validation;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import domain.User;
import util.paging.Page;
import util.paging.Pageable;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Database repository for friendships. Skeleton only: the JDBC code is written in lab 4,
 * so every method throws {@link UnsupportedOperationException} for now.
 */
public class FriendshipDbRepository implements Repository<Integer, Friendship>, FriendsPagingRepository {
    /** Every row with its position (rn) in the list ordered by (id1, id2). */
    private static final String NUMBERED =
            "SELECT rn, id1, id2, friends_from FROM ("
                    + "SELECT ROW_NUMBER() OVER (ORDER BY id1, id2) AS rn, id1, id2, friends_from FROM friendships"
                    + ") numbered";

    private final Validation<Friendship> validator;
    private final String url;
    private final String username;
    private final String password;

    /**
     * @param validator the friendship validator
     * @param url the database URL (db.url)
     * @param username the database user (db.user)
     * @param password the database password (db.password)
     */
    public FriendshipDbRepository(Validation<Friendship> validator, String url, String username, String password) {
        this.validator = validator;
        this.url = url;
        this.username = username;
        this.password = password;
    }


    /**
     * Finds the friendship with the given ID (its position in the list ordered by the two user IDs).
     *
     * @param id the ID of the friendship
     * @return the friendship, or null if there is no friendship with this ID
     * @throws IllegalArgumentException if id is null
     * @throws RepositoryException      if the database cannot be reached or the query fails
     */
    @Override
    public Friendship findOne(Integer id) {
        if (id == null) {                                                     // contractul: null -> eroare
            throw new IllegalArgumentException("ID cannot be null");
        }
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(NUMBERED + " WHERE rn = ?")) { // caut pozitia
            statement.setInt(1, id);                                          // pozitia cautata
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? readFriendship(resultSet) : null;   // exista rand? -> Friendship, altfel null
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("finding the friendship", e);
        }
    }


    /**
     * Returns all friendships, ordered by the two user IDs.
     *
     * @return all the friendships (an empty list if there are none)
     * @throws RepositoryException if the database cannot be reached or the query fails
     */
    @Override
    public List<Friendship> findAll() {
        List<Friendship> friendships = new ArrayList<>();                     // lista in care adun rezultatele
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(NUMBERED + " ORDER BY rn"); // toate, in ordine
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {                                        // cat timp mai exista un rand
                friendships.add(readFriendship(resultSet));                   // il transform in obiect si il adaug
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("reading the friendships", e);
        }
        return friendships;
    }


    /**
     * Saves a new friendship and sets on it the ID it has in the database.
     *
     * @param entity the friendship to save
     * @return null if the friendship was saved, or the entity if these two users are already friends
     * @throws IllegalArgumentException if entity is null
     * @throws ValidationException      if the friendship is not valid
     * @throws RepositoryException      if the database cannot be reached, a user does not exist
     *                                  or the insert fails
     */
    @Override
    public Friendship save(Friendship entity) {
        if (entity == null) {                                                 // contractul: null -> eroare
            throw new IllegalArgumentException("Entity cannot be null");
        }
        validator.validate(entity);                                           // validez inainte sa scriu in baza
        String insert = "INSERT INTO friendships (id1, id2, friends_from) VALUES (?, ?, ?) ON CONFLICT DO NOTHING";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(insert)) {
            statement.setInt(1, entity.getUser1Id());                         // id-ul mai mic
            statement.setInt(2, entity.getUser2Id());                         // id-ul mai mare
            statement.setTimestamp(3, Timestamp.valueOf(entity.getFriendsFrom())); // LocalDateTime -> tip SQL
            if (statement.executeUpdate() == 0) {                             // 0 randuri inserate
                return entity;                                                // perechea exista deja
            }
            entity.setID(positionOf(connection, entity));                     // pun pe entitate pozitia din baza
        } catch (SQLException e) {
            throw SqlErrors.wrap("saving the friendship", e);
        }
        return null;
    }


    /**
     * Deletes the friendship with the given ID.
     * Deleting one friendship can change the IDs of the others.
     *
     * @param id the ID of the friendship
     * @return the deleted friendship, or null if there is no friendship with this ID
     * @throws IllegalArgumentException if id is null
     * @throws RepositoryException      if the database cannot be reached or the delete fails
     */
    @Override
    public Friendship delete(Integer id) {
        Friendship existing = findOne(id);                                    // o citesc inainte sa dispara
        if (existing == null) {                                               // nu exista: nu am ce sterge
            return null;
        }
        String sql = "DELETE FROM friendships WHERE id1 = ? AND id2 = ?";     // sterg dupa perechea de id-uri
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, existing.getUser1Id());
            statement.setInt(2, existing.getUser2Id());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrors.wrap("deleting the friendship", e);
        }
        return existing;
    }


    /**
     * Changes the date of the friendship between the two users of the given entity.
     * The two users cannot be changed: they are the key of the friendship.
     *
     * @param entity the new version of the friendship
     * @return null if the friendship was updated, or the entity if these two users are not friends
     * @throws IllegalArgumentException if entity is null
     * @throws ValidationException      if the friendship is not valid
     * @throws RepositoryException      if the database cannot be reached or the update fails
     */
    @Override
    public Friendship update(Friendship entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity cannot be null");
        }
        validator.validate(entity);                                           // validez inainte sa scriu in baza
        String sql = "UPDATE friendships SET friends_from = ? WHERE id1 = ? AND id2 = ?"; // doar data se poate schimba
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, Timestamp.valueOf(entity.getFriendsFrom())); // data noua
            statement.setInt(2, entity.getUser1Id());                         // perechea care identifica randul
            statement.setInt(3, entity.getUser2Id());
            int rows = statement.executeUpdate();                             // cate randuri s-au schimbat
            return rows == 0 ? entity : null;                                 // 0 = nu sunt prieteni -> intorc entitatea
        } catch (SQLException e) {
            throw SqlErrors.wrap("updating the friendship", e);
        }
    }




    /**
     * Returns one page of the friends of a user, ordered by the friend's ID.
     * The page is a single SELECT that joins friendships with users and is paginated in SQL
     * (LIMIT ? OFFSET ?); the total number of friends is counted on the same connection.
     *
     * @param userId   the ID of the user whose friends are listed
     * @param pageable the specification of the page
     * @return the friends on the page and the total number of friends of the user;
     * a page after the last one, or a user without friends, gives an empty page
     * @throws IllegalArgumentException if userId or pageable is null
     * @throws RepositoryException      if the database cannot be reached or a query fails
     */
    @Override
    public Page<User> findFriendsOnPage(Integer userId, Pageable pageable) {
        if (userId == null || pageable == null) {                             // contractul: null -> eroare
            throw new IllegalArgumentException("userId and pageable cannot be null");
        }

        String sql =
                "SELECT u.id, u.first_name, u.last_name "                   //  id-ul, prenumele si numele prietenului
                        + "FROM friendships f "                                       // tabela de baza: prieteniile
                        + "JOIN users u "                                             // lipesc si tabela users
                        + "ON u.id = CASE WHEN f.id1 = ? THEN f.id2 ELSE f.id1 END "  // potrivesc cu celalalt din pereche
                        + "WHERE f.id1 = ? OR f.id2 = ? "                             // pastrez doar prieteniile in care apare utilizatorul
                        + "ORDER BY u.id "                                            // ordonez dupa id-ul prietenului
                        + "LIMIT ? OFFSET ?";                                         // iau o singura pagina

        String countSql = "SELECT COUNT(*) FROM friendships WHERE id1 = ? OR id2 = ?"; //  cati prieteni are

        List<User> friends = new ArrayList<>();                               // lista in care adun prietenii de pe pagina

        try (Connection connection = DriverManager.getConnection(url, username, password)) { // o singura conexiune pentru ambele interogari

            try (PreparedStatement statement = connection.prepareStatement(sql)) { // pregatesc interogarea paginii
                statement.setInt(1, userId);                                  // ?-ul din CASE
                statement.setInt(2, userId);                                  // ?-ul din WHERE f.id1 = ?
                statement.setInt(3, userId);                                  // ?-ul din OR f.id2 = ?
                statement.setInt(4, pageable.pageSize());                     // ?-ul din LIMIT
                statement.setInt(5, pageable.offset());                       // ?-ul din OFFSET
                try (ResultSet resultSet = statement.executeQuery()) {        // trimit interogarea, primesc randurile
                    while (resultSet.next()) {                                // cat timp mai exista un rand
                        User friend = new User(resultSet.getString("first_name"),
                                resultSet.getString("last_name"));            // construiesc prietenul
                        friend.setID(resultSet.getInt("id"));
                        friends.add(friend);                                  // il adaug in lista paginii
                    }
                }
            }

            try (PreparedStatement statement = connection.prepareStatement(countSql)) { // a doua interogare, aceeasi conexiune
                statement.setInt(1, userId);                                  // ?-ul din WHERE id1 = ?
                statement.setInt(2, userId);                                  // ?-ul din OR id2 = ?
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();                                                    // COUNT(*) da mereu exact un rand
                    return new Page<>(friends, resultSet.getInt(1));          // pagina + totalul prietenilor
                }
            }

        } catch (SQLException e) {                                            // orice problema a bazei de date
            throw SqlErrors.wrap("reading a page of friends", e);             // o traduc in mesaj pentru utilizator
        }
    }



    /**
     * Returns the position (the ID) of the friendship between the two users of the entity.
     *
     * @param connection the open connection, reused from the caller
     * @param entity     the friendship whose position is needed
     * @return the position of the friendship in the list ordered by (id1, id2)
     * @throws SQLException if the query fails
     */
    private int positionOf(Connection connection, Friendship entity) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(NUMBERED + " WHERE id1 = ? AND id2 = ?")) {
            statement.setInt(1, entity.getUser1Id());
            statement.setInt(2, entity.getUser2Id());
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();                                             // randul tocmai inserat exista sigur
                return resultSet.getInt("rn");                                // pozitia lui
            }
        }
    }


    /**
     * Builds a friendship from the current row of the result set.
     *
     * @param resultSet the result set, positioned on a row
     * @return the friendship built from that row
     * @throws SQLException if a column cannot be read
     */
    private Friendship readFriendship(ResultSet resultSet) throws SQLException {
        Friendship friendship = new Friendship(resultSet.getInt("id1"),       // primul utilizator
                resultSet.getInt("id2"),                                      // al doilea utilizator
                resultSet.getTimestamp("friends_from").toLocalDateTime());    // tip SQL -> LocalDateTime
        friendship.setID(resultSet.getInt("rn"));                             // pozitia devine id-ul entitatii
        return friendship;
    }
}
