package gui;

import domain.FriendRequestStatus;
import domain.User;
import exceptions.RepositoryException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import service.*;
import util.paging.Page;
import utils.events.EntityChangeEvent;
import utils.observer.Observer;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Controller of the main window: the paged users table and, for the selected (current) user,
 * the paged friends and the received requests. It only calls services.
 */
public class MainController implements Observer<EntityChangeEvent> {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    // service-urile vin din StartApplication, prin setter
    private UserService userService;
    private FriendRequestService requestService;
    private int pageSize;

    // cand lista se schimba, tabelul se actualizeaza singur
    private final ObservableList<User> users = FXCollections.observableArrayList();
    private final ObservableList<User> friends = FXCollections.observableArrayList();
    private final ObservableList<ReceivedRequest> requests = FXCollections.observableArrayList();
    private final ObservableList<User> receivers = FXCollections.observableArrayList();

    private int userPage = 0;       // paginile se numara de la 0
    private int friendPage = 0;
    private User currentUser;       // utilizatorul selectat in tabel
    private boolean reloading;      // ignor evenimentele de selectie produse de reincarcare

    private ReportService reportService;

    // creat din FXML, numele trebuie sa fie ca fx:id
    @FXML
    private TableView<User> userTable;
    @FXML
    private TableColumn<User, Integer> idColumn;
    @FXML
    private TableColumn<User, String> firstNameColumn;
    @FXML
    private TableColumn<User, String> lastNameColumn;
    @FXML
    private Label userPageLabel;
    @FXML
    private Button previousUsersButton;
    @FXML
    private Button nextUsersButton;
    @FXML
    private Button updateButton;
    @FXML
    private Button deleteButton;
    @FXML
    private Button reportsButton;



    @FXML
    private Label currentUserLabel;
    @FXML
    private TableView<User> friendTable;
    @FXML
    private TableColumn<User, String> friendFirstNameColumn;
    @FXML
    private TableColumn<User, String> friendLastNameColumn;
    @FXML
    private Label friendPageLabel;
    @FXML
    private Button previousFriendsButton;
    @FXML
    private Button nextFriendsButton;

    @FXML
    private ComboBox<User> receiverBox;
    @FXML
    private Button sendButton;

    @FXML
    private TableView<ReceivedRequest> requestTable;
    @FXML
    private TableColumn<ReceivedRequest, String> senderColumn;
    @FXML
    private TableColumn<ReceivedRequest, FriendRequestStatus> statusColumn;
    @FXML
    private TableColumn<ReceivedRequest, String> dateColumn;
    @FXML
    private Button approveButton;
    @FXML
    private Button rejectButton;

    /**
     * Called by FXMLLoader: connects the columns, the lists and the listeners.
     */
    @FXML
    private void initialize() {
        // ce afiseaza fiecare coloana din obiectul de pe rand
        idColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getID()));
        firstNameColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getFirstName()));
        lastNameColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getLastName()));
        friendFirstNameColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getFirstName()));
        friendLastNameColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getLastName()));
        senderColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(fullName(c.getValue().sender())));
        statusColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().cerere().getStatus()));
        dateColumn.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(c.getValue().cerere().getDate().format(DATE_FORMAT)));

        // fiecare tabel primeste lista lui
        userTable.setItems(users);
        friendTable.setItems(friends);
        requestTable.setItems(requests);
        receiverBox.setItems(receivers);
        receiverBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(User user) {
                return user == null ? "" : user.getID() + ". " + fullName(user);
            }

            @Override
            public User fromString(String text) {
                return null;
            }
        });

        // utilizatorul selectat devine utilizatorul curent
        userTable.getSelectionModel().selectedItemProperty().addListener((observable, old, selected) -> {
            if (!reloading) {
                currentUser = selected;
                friendPage = 0;
                run(this::loadCurrentUser);
            }
        });
        requestTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, old, selected) -> updateAnswerButtons());
        receiverBox.valueProperty()
                .addListener((observable, old, selected) -> sendButton.setDisable(selected == null));
    }

    /**
     * @param pageSize the number of rows on a page; must be set before the services
     */
    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    /**
     * Receives the services, registers as their observer and loads the data.
     *
     * @param userService       the user service
     * @param friendshipService the friendship service
     * @param requestService    the friend request service
     */
    public void setServices(UserService userService, FriendshipService friendshipService,
                            FriendRequestService requestService) {
        this.userService = userService;
        this.requestService = requestService;
        // ma abonez: service-ul ma anunta la orice modificare
        userService.addObserver(this);
        friendshipService.addObserver(this);
        requestService.addObserver(this);
        run(this::loadUsers);
    }

    /**
     * Receives the service used by the Reports window.
     *
     * @param reportService the report service
     */
    public void setReportService(ReportService reportService) {
        this.reportService = reportService;
    }

    /**
     * Reloads the lists after any change made through the services.
     */
    @Override
    public void update(EntityChangeEvent event) {
        // service-ul a anuntat o modificare, deci reincarc
        run(this::loadUsers);
    }

    /**
     * Loads the current page of users and keeps the current user selected if still on it.
     */
    private void loadUsers() {
        // cer service-ului doar pagina curenta
        Page<User> page = userService.findAllOnPage(userPage, pageSize);
        int totalPages = Math.max(1, page.totalPages(pageSize));
        if (userPage >= totalPages) {               // ex. am sters ultimul user de pe ultima pagina
            userPage = totalPages - 1;
            page = userService.findAllOnPage(userPage, pageSize);
        }
        // pun datele in tabel si pastrez selectia
        reloading = true;
        try {
            userTable.getSelectionModel().clearSelection();
            users.setAll(page.elementsOnPage());
            // User.equals compara id-ul: iau obiectul nou, cu numele actualizat
            currentUser = users.stream().filter(u -> Objects.equals(u, currentUser)).findFirst().orElse(null);
            if (currentUser != null) {
                userTable.getSelectionModel().select(currentUser);
            }
        } finally {
            reloading = false;
        }
        // actualizez Page x of y si butoanele de pagina
        userPageLabel.setText("Page " + (userPage + 1) + " of " + totalPages);
        previousUsersButton.setDisable(userPage == 0);
        nextUsersButton.setDisable(userPage >= totalPages - 1);
        loadCurrentUser();
    }

    /**
     * Loads everything that depends on the current user.
     */
    private void loadCurrentUser() {
        // daca nu e selectat nimeni, golesc si dezactivez
        boolean none = currentUser == null;
        updateButton.setDisable(none);
        deleteButton.setDisable(none);
        reportsButton.setDisable(none);
        receiverBox.setDisable(none);
        receiverBox.setValue(null);
        currentUserLabel.setText(none ? "Select a user in the table" : "Current user: " + fullName(currentUser));
        if (none) {
            receivers.clear();
            requests.clear();
        } else {
            receivers.setAll(userService.findAll().stream().filter(u -> !u.equals(currentUser)).toList());
            // cererile primite vin cu expeditorul
            requests.setAll(requestService.getReceivedRequests(currentUser.getID()));
        }
        loadFriends();
        updateAnswerButtons();
    }

    /**
     * Loads the current page of friends.
     */
    private void loadFriends() {
        if (currentUser == null) {
            friends.clear();
            friendPageLabel.setText("Page 0 of 0");
            previousFriendsButton.setDisable(true);
            nextFriendsButton.setDisable(true);
            return;
        }
        Page<User> page = userService.getFriendsOnPage(currentUser.getID(), friendPage, pageSize);
        int totalPages = Math.max(1, page.totalPages(pageSize));
        if (friendPage >= totalPages) {
            friendPage = totalPages - 1;
            page = userService.getFriendsOnPage(currentUser.getID(), friendPage, pageSize);
        }
        friends.setAll(page.elementsOnPage());
        friendPageLabel.setText("Page " + (friendPage + 1) + " of " + totalPages);
        previousFriendsButton.setDisable(friendPage == 0);
        nextFriendsButton.setDisable(friendPage >= totalPages - 1);
    }

    /**
     * Accept / Reject are active only for a selected PENDING request.
     */
    private void updateAnswerButtons() {
        // se poate raspunde doar la cereri PENDING
        ReceivedRequest selected = requestTable.getSelectionModel().getSelectedItem();
        boolean disabled = selected == null || selected.cerere().getStatus() != FriendRequestStatus.PENDING;
        approveButton.setDisable(disabled);
        rejectButton.setDisable(disabled);
    }

    @FXML
    private void onPreviousUsers() {
        // schimb pagina si reincarc
        userPage--;
        run(this::loadUsers);
    }

    @FXML
    private void onNextUsers() {
        userPage++;
        run(this::loadUsers);
    }

    @FXML
    private void onPreviousFriends() {
        friendPage--;
        run(this::loadFriends);
    }

    @FXML
    private void onNextFriends() {
        friendPage++;
        run(this::loadFriends);
    }

    @FXML
    private void onAddUser() {
        run(() -> openEditWindow(null));
    }

    @FXML
    private void onUpdateUser() {
        run(() -> openEditWindow(currentUser));
    }

    @FXML
    private void onDeleteUser() {
        User user = currentUser;
        // confirmare, apoi sterge service-ul
        if (user != null && MessageAlert.confirm(stage(), "Delete " + fullName(user) + "?")) {
            run(() -> userService.removeUser(user.getID()));
        }
    }

    @FXML
    private void onSendRequest() {
        // regulile sunt verificate in service
        User receiver = receiverBox.getValue();
        User sender = currentUser;
        if (sender != null && receiver != null && run(() -> requestService.sendRequest(sender.getID(), receiver.getID()))) {
            MessageAlert.showMessage(stage(), Alert.AlertType.INFORMATION,
                    "Request sent", "The request was sent to " + fullName(receiver) + ".");
        }
    }

    @FXML
    private void onApprove() {
        ReceivedRequest selected = requestTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            // service-ul salveaza si prietenia
            run(() -> requestService.approve(selected.cerere().getID(), currentUser.getID()));
        }
    }

    @FXML
    private void onReject() {
        ReceivedRequest selected = requestTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            run(() -> requestService.reject(selected.cerere().getID(), currentUser.getID()));
        }
    }

    @FXML
    private void onReports() {
        // fereastra Rapoarte pentru utilizatorul curent
        run(() -> openReportsWindow(currentUser));
    }

    /**
     * Opens the Reports window for a user.
     */
    private void openReportsWindow(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(MainController.class.getResource("/views/reports-view.fxml"));
            Stage window = new Stage();
            window.setScene(new Scene(loader.load()));
            window.setTitle("Reports");
            window.initModality(Modality.WINDOW_MODAL);
            window.initOwner(stage());
            ReportsController controller = loader.getController();
            controller.setData(reportService, user, window);
            window.show();
        } catch (IOException e) {
            throw new RepositoryException("Cannot open the reports window: " + e.getMessage(), e);
        }
    }

    /**
     * Opens the add (user == null) or update window.
     */
    private void openEditWindow(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(MainController.class.getResource("/views/edit-user-view.fxml"));
            Stage dialog = new Stage();
            dialog.setScene(new Scene(loader.load()));
            dialog.setTitle(user == null ? "Add user" : "Update user");
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.initOwner(stage());
            EditUserController controller = loader.getController();
            controller.setService(userService, dialog, user);
            dialog.show();
        } catch (IOException e) {
            throw new RepositoryException("Cannot open the user window: " + e.getMessage(), e);
        }
    }

    // exceptiile devin mesaj pe ecran
    private boolean run(Runnable action) {
        return ErrorHandling.run(stage(), action);
    }

    private Stage stage() {
        return userTable.getScene() == null ? null : (Stage) userTable.getScene().getWindow();
    }

    private static String fullName(User user) {
        return user == null ? "" : user.getFirstName() + " " + user.getLastName();
    }
}