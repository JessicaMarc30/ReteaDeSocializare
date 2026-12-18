package service;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.User;
import exceptions.DuplicateEntityException;
import exceptions.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import repository.Repository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests for {@link FriendRequestService}. The database is replaced by mocks. */
class FriendRequestServiceTest {
    @Mock
    private Repository<Long, FriendRequest> requestRepository;     // repository fals pentru cereri
    @Mock
    private Repository<Integer, User> userRepository;              // repository fals pentru utilizatori
    @Mock
    private FriendshipService friendshipService;                   // service fals pentru prietenii

    private FriendRequestService service;                          // service ul real, pe care il testam

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);                        // creeaza obiectele marcate cu @Mock
        service = new FriendRequestService(requestRepository, userRepository, friendshipService);
    }

    /** Makes the fake repository answer that users 1 and 2 exist. */
    private void usersOneAndTwoExist() {
        User ana = new User("Ana", "Pop");
        ana.setID(1);
        User bob = new User("Bob", "Ionescu");
        bob.setID(2);
        when(userRepository.findOne(1)).thenReturn(ana);           // utilizatorul 1 exista: Ana
        when(userRepository.findOne(2)).thenReturn(bob);           // utilizatorul 2 exista: Bob
    }

    /** A pending request from user 1 to user 2, with ID 10, found by the fake repository. */
    private FriendRequest pendingRequestOneToTwo() {
        FriendRequest request = new FriendRequest(1, 2, FriendRequestStatus.PENDING, LocalDateTime.now());
        request.setID(10L);                                        // ii dau id ul 10
        when(requestRepository.findOne(10L)).thenReturn(request);  // cand se cauta cererea 10, raspunde cu ea
        return request;
    }

    // trimit o cerere de la un utilizator catre el insusi si verific ca da eroare si nu salveaza nimic
    @Test
    void sendRequestToSelfThrowsAndSavesNothing() {
        assertThrows(ValidationException.class, () -> service.sendRequest(1, 1));   // cerere de la 1 la 1

        verify(requestRepository, never()).save(any());                             // nu s a salvat nimic
    }

    // exista deja o cerere PENDING intre 1 si 2, deci una noua intre ei da eroare, in orice sens
    @Test
    void sendRequestWhenOneIsAlreadyPendingThrows() {
        usersOneAndTwoExist();                                                      // utilizatorii exista
        FriendRequest pending = new FriendRequest(1, 2, FriendRequestStatus.PENDING, LocalDateTime.now());
        when(requestRepository.findAll(any())).thenReturn(List.of(pending));        // exista deja o cerere PENDING 1 -> 2

        assertThrows(DuplicateEntityException.class, () -> service.sendRequest(2, 1));   // incerc sensul invers: 2 -> 1

        verify(requestRepository, never()).save(any());                             // nu s a salvat nimic
    }

    // destinatarul accepta cererea, deci statusul devine APPROVED si prietenia se salveaza
    @Test
    void approveSetsApprovedAndSavesTheFriendship() {
        FriendRequest request = pendingRequestOneToTwo();                           // cerere PENDING 1 -> 2, cu id 10

        service.approve(10L, 2);                                                    // utilizatorul 2 accepta cererea 10

        assertEquals(FriendRequestStatus.APPROVED, request.getStatus());            // statusul a devenit APPROVED
        verify(friendshipService).addFriendship(1, 2);                              // prietenia 1 - 2 a fost salvata
        verify(requestRepository).update(request);                                  // noul status a fost salvat
    }

    // destinatarul respinge cererea, deci statusul devine REJECTED si prietenia NU se salveaza
    @Test
    void rejectSetsRejectedAndDoesNotSaveAFriendship() {
        FriendRequest request = pendingRequestOneToTwo();                           // cerere PENDING 1 -> 2, cu id 10

        service.reject(10L, 2);                                                     // utilizatorul 2 respinge cererea 10

        assertEquals(FriendRequestStatus.REJECTED, request.getStatus());            // statusul a devenit REJECTED
        verify(friendshipService, never()).addFriendship(any(), any());             // nicio prietenie nu s a salvat
        verify(requestRepository).update(request);                                  // noul status a fost salvat
    }
}