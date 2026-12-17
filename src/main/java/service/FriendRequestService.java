package service;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.User;
import exceptions.DuplicateEntityException;
import exceptions.EntityNotFoundException;
import exceptions.ValidationException;
import repository.Repository;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import utils.events.ChangeEventType;
import utils.events.EntityChangeEvent;
import utils.observer.Observable;

/** Business rules for friend requests. */
public class FriendRequestService extends Observable<EntityChangeEvent> {
    private final Repository<Long, FriendRequest> requestRepository;
    private final Repository<Integer, User> userRepository;
    private final FriendshipService friendshipService;

    /**
     * @param requestRepository the friend request repository
     * @param userRepository    the user repository (to check that users exist)
     * @param friendshipService used to check and to save friendships
     */
    public FriendRequestService(Repository<Long, FriendRequest> requestRepository,
                                Repository<Integer, User> userRepository,
                                FriendshipService friendshipService) {
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.friendshipService = friendshipService;
    }

    /**
     * Sends a friend request. No friendship is created yet: the receiver has to accept it first.
     *
     * @param fromId the ID of the sender
     * @param toId   the ID of the receiver
     * @return the saved request, with status PENDING
     * @throws IllegalArgumentException if one of the IDs is null
     * @throws ValidationException      if the sender is also the receiver
     * @throws EntityNotFoundException  if one of the users does not exist
     * @throws DuplicateEntityException if they are already friends or a request is already pending
     */
    public FriendRequest sendRequest(Integer fromId, Integer toId) {
        if (fromId == null || toId == null) {
            throw new IllegalArgumentException("Choose both the sender and the receiver.");
        }
        if (fromId.equals(toId)) {                                   // regula 1: nu catre sine
            throw new ValidationException("You cannot send a friend request to yourself.");
        }
        checkUserExists(fromId);
        checkUserExists(toId);
        if (friendshipService.areFriends(fromId, toId)) {             // regula 2: nu catre un prieten
            throw new DuplicateEntityException("These users are already friends.");
        }
        boolean alreadyPending = !requestRepository.findAll(         // regula 3: nu daca una asteapta raspuns
                c -> c.getStatus() == FriendRequestStatus.PENDING && c.isBetween(fromId, toId)).isEmpty();
        if (alreadyPending) {
            throw new DuplicateEntityException("There is already a pending request between these users.");
        }
        FriendRequest cerere = new FriendRequest(fromId, toId, FriendRequestStatus.PENDING,
                LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)); // fara secunde, ca la Friendship
        requestRepository.save(cerere);
        notifyObservers(new EntityChangeEvent(ChangeEventType.ADD));
        return cerere;
    }

    /**
     * Accepts a request: the friendship is saved and the status becomes APPROVED.
     *
     * @param requestId the ID of the request
     * @param userId    the ID of the user who answers
     * @throws EntityNotFoundException if the request does not exist
     * @throws ValidationException     if the user is not the receiver, or the request was already answered
     */
    public void approve(Long requestId, Integer userId) {
        FriendRequest cerere = findAnswerable(requestId, userId);
        // intai prietenia: daca salvarea ei esueaza, cererea ramane PENDING si se poate reincerca
        friendshipService.addFriendship(cerere.getFrom(), cerere.getTo());
        changeStatus(cerere, FriendRequestStatus.APPROVED);
    }

    /**
     * Refuses a request: the status becomes REJECTED and no friendship is created.
     *
     * @param requestId the ID of the request
     * @param userId    the ID of the user who answers
     * @throws EntityNotFoundException if the request does not exist
     * @throws ValidationException     if the user is not the receiver, or the request was already answered
     */
    public void reject(Long requestId, Integer userId) {
        changeStatus(findAnswerable(requestId, userId), FriendRequestStatus.REJECTED);
    }

    /**
     * Returns the requests received by a user, newest first, each with the user who sent it.
     *
     * @param userId the ID of the receiver
     * @return the received requests, with any status
     */
    public List<ReceivedRequest> getReceivedRequests(Integer userId) {
        Map<Integer, User> users = userRepository.findAll().stream()  // o singura citire, nu una per cerere
                .collect(Collectors.toMap(User::getID, Function.identity()));
        return requestRepository.findAll(c -> c.getTo().equals(userId)).stream()
                .sorted(Comparator.comparing(FriendRequest::getID).reversed())
                .map(c -> new ReceivedRequest(c, users.get(c.getFrom())))
                .collect(Collectors.toList());
    }

    /**
     * Returns the request only if this user may still answer it.
     *
     * @param requestId the ID of the request
     * @param userId    the ID of the user who answers
     * @return the request, with status PENDING
     */
    private FriendRequest findAnswerable(Long requestId, Integer userId) {
        FriendRequest cerere = requestRepository.findOne(requestId);
        if (cerere == null) {
            throw new EntityNotFoundException("The friend request does not exist anymore.");
        }
        if (!cerere.getTo().equals(userId)) {                         // regula 4: raspunde doar destinatarul
            throw new ValidationException("Only the receiver can answer a friend request.");
        }
        if (cerere.getStatus() != FriendRequestStatus.PENDING) {             // regula 5: o singura data
            throw new ValidationException("This request was already answered (" + cerere.getStatus() + ").");
        }
        return cerere;
    }

    /**
     * Saves the new status of a request.
     *
     * @param cerere the request to change
     * @param status the new status
     */
    private void changeStatus(FriendRequest cerere, FriendRequestStatus status) {
        cerere.setStatus(status);
        if (requestRepository.update(cerere) != null) {               // not null = id-ul nu mai exista
            throw new EntityNotFoundException("The friend request does not exist anymore.");
        }
        notifyObservers(new EntityChangeEvent(ChangeEventType.UPDATE));
    }

    /**
     * Throws an exception if there is no user with the given ID.
     *
     * @param id the ID to check
     */
    private void checkUserExists(Integer id) {
        if (userRepository.findOne(id) == null) {
            throw new EntityNotFoundException("There is no user with ID " + id);
        }
    }
}