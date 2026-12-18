package service;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.Friendship;
import domain.User;
import repository.Repository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Computes the reports shown in the Reports window. It only reads data and never changes it.
 */
public class ReportService {
    private final Repository<Integer, User> userRepository;
    private final Repository<Integer, Friendship> friendshipRepository;
    private final Repository<Long, FriendRequest> requestRepository;



    /**
     * Creates the service.
     *
     * @param userRepository       the users
     * @param friendshipRepository the friendships
     * @param requestRepository    the friend requests
     */
    public ReportService(Repository<Integer, User> userRepository,
                         Repository<Integer, Friendship> friendshipRepository,
                         Repository<Long, FriendRequest> requestRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        this.requestRepository = requestRepository;
    }



    /**
     * R1: friendships created and requests sent or received by a user between two dates, oldest first.
     *
     * @param userId the current user
     * @param from   the first day, included
     * @param to     the last day, included
     * @return the history entries
     */
    public List<HistoryEntry> getHistory(Integer userId, LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Please choose both dates.");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("The start date cannot be after the end date.");
        }

        Stream<HistoryEntry> friendships = friendshipRepository.findAll().stream()
                .filter(f -> f.involves(userId))
                .map(f -> new HistoryEntry(
                        f.getFriendsFrom(),
                        HistoryType.FRIENDSHIP,
                        userRepository.findOne(f.otherUser(userId)),
                        null));

        Stream<HistoryEntry> sent = requestRepository.findAll().stream()
                .filter(r -> r.getFrom().equals(userId))
                .map(r -> new HistoryEntry(
                        r.getDate(),
                        HistoryType.REQUEST_SENT,
                        userRepository.findOne(r.getTo()),
                        r.getStatus()));

        Stream<HistoryEntry> received = requestRepository.findAll().stream()
                .filter(r -> r.getTo().equals(userId))
                .map(r -> new HistoryEntry(
                        r.getDate(),
                        HistoryType.REQUEST_RECEIVED,
                        userRepository.findOne(r.getFrom()),
                        r.getStatus()));


        return Stream.concat(Stream.concat(friendships, sent), received)
                .filter(e -> !e.date().toLocalDate().isBefore(from)
                        && !e.date().toLocalDate().isAfter(to))
                .sorted(Comparator.comparing(HistoryEntry::date))
                .collect(Collectors.toList());
    }


    /**
     * R2: the users with the most friends; users with the same number are ordered by name.
     *
     * @param n how many users to return
     * @return at most n users, with their number of friends
     * @throws IllegalArgumentException if n is not positive
     */
    public List<UserStat> getTopUsers(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("N must be greater than 0.");
        }

        Map<Integer, Long> friendCounts = friendshipRepository.findAll().stream()
                .flatMap(f -> Stream.of(f.getUser1Id(), f.getUser2Id()))
                .collect(Collectors.groupingBy(id -> id, Collectors.counting())); // grupez dupa id: de cate ori apare = cati prieteni are

        return userRepository.findAll().stream()
                .map(u -> new UserStat(u, friendCounts.getOrDefault(u.getID(), 0L))) // transform fiecare utilizator intr-un UserStat,
                .sorted(Comparator.comparingLong(UserStat::friendCount).reversed()
                        .thenComparing(s -> s.user().getFirstName())
                        .thenComparing(s -> s.user().getLastName()))
                .limit(n)
                .collect(Collectors.toList());
    }


    /**
     * R3: friends of friends who are not yet friends with the user, most common friends first.
     * Users with the same number of common friends are ordered by name.
     *
     * @param userId the current user
     * @return the suggestions, with the number of common friends (empty if there are none)
     */
    public List<FriendSuggestion> getSuggestions(Integer userId) {
        // construiesc un Map: id utilizator -> mutimea prietenilor lui, citind prieteniile o singura data
        Map<Integer, Set<Integer>> friendsOf = friendshipRepository.findAll().stream()
                .flatMap(f -> Stream.of(                                          // o prietenie merge in ambele sensuri, deci fac doua perechi
                        Map.entry(f.getUser1Id(), f.getUser2Id()),
                        Map.entry(f.getUser2Id(), f.getUser1Id())))
                .collect(Collectors.groupingBy(Map.Entry::getKey,                 // grupez perechile dupa utilizator
                        Collectors.mapping(Map.Entry::getValue, Collectors.toSet())));  // din fiecare pereche pastrez prietenul, intr o mutime 1={2,3} 2={1,4,5} 3={1,4,6} 4={2,3} 5={2} 6={3}

        // prietenii utilizatorului curent, sau o mutime goala daca nu are niciunul
        Set<Integer> myFriends = friendsOf.getOrDefault(userId, Set.of());

        // pentru fiecare candidat la sugestie, cati prieteni comuni are cu utilizatorul curent
        Map<Integer, Long> commonFriends = myFriends.stream()
                .flatMap(friendId -> friendsOf.getOrDefault(friendId, Set.of()).stream())   // prietenii prietenilor mei, toti la un loc
                .filter(id -> !id.equals(userId) && !myFriends.contains(id))
                .collect(Collectors.groupingBy(id -> id, Collectors.counting()));           // numarul de aparitii = numarul de prieteni comuni 4=2, 5=1, 6=1

        // transform candidatii in sugestii si ordonez dupa numarul de prieteni comuni
        return commonFriends.entrySet().stream()
                .map(e -> new FriendSuggestion(userRepository.findOne(e.getKey()), e.getValue()))
                .sorted(Comparator.comparingLong(FriendSuggestion::commonFriends).reversed()
                        .thenComparing(s -> s.user().getFirstName())
                        .thenComparing(s -> s.user().getLastName()))
                .collect(Collectors.toList());
    }




    /**
     * R4: the number of requests for each status and the number of new friendships for each month.
     * Only the requests and friendships of the given user are counted.
     *
     * @param userId the current user
     * @return the statistics; every status appears, even with 0 requests
     */
    public Statistics getStatistics(Integer userId) {
        // numar cererile utilizatorului pe status, trimise sau primite
        Map<FriendRequestStatus, Long> requestCounts = requestRepository.findAll().stream()
                .filter(r -> r.getFrom().equals(userId) || r.getTo().equals(userId))    // filtrez dupa id utilizator: cererile trimise sau primite de el
                .collect(Collectors.groupingBy(FriendRequest::getStatus, Collectors.counting()));   // grupez dupa status si numar

        // fac o lista cu toate cele 3 statusuri, cu 0 acolo unde nu exista cereri
        List<RequestStatusStat> requestsByStatus = Arrays.stream(FriendRequestStatus.values())   // PENDING, APPROVED, REJECTED
                .map(status -> new RequestStatusStat(status, requestCounts.getOrDefault(status, 0L)))
                .collect(Collectors.toList());

        // numar prieteniile noi ale utilizatorului pe luni si le ordonez cronologic
        List<MonthStat> newFriendshipsByMonth = friendshipRepository.findAll().stream()
                .filter(f -> f.involves(userId))                                                  // doar prieteniile lui
                .collect(Collectors.groupingBy(f -> YearMonth.from(f.getFriendsFrom()), Collectors.counting()))   // grupez dupa luna
                .entrySet().stream()                                                              // perechile luna -> numar
                .map(e -> new MonthStat(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(MonthStat::month))                                   // lunile cele mai vechi primele
                .collect(Collectors.toList());

        return new Statistics(requestsByStatus, newFriendshipsByMonth);
    }
}