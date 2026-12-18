package gui;

import domain.User;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import service.FriendSuggestion;
import service.HistoryEntry;
import service.ReportService;
import service.Statistics;
import service.UserStat;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Controller of the Reports window: one tab for each report of the current user.
 * A report is computed only when its button is pressed. The controller only calls the report service.
 */
public class ReportsController {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    // vin din MainController, prin setData
    private ReportService reportService;
    private User currentUser;
    private Stage stage;

    // cand lista se schimba, tabelul se actualizeaza singur
    private final ObservableList<HistoryEntry> history = FXCollections.observableArrayList();
    private final ObservableList<UserStat> topUsers = FXCollections.observableArrayList();
    private final ObservableList<FriendSuggestion> suggestions = FXCollections.observableArrayList();

    // create din FXML, numele trebuie sa fie ca fx:id
    @FXML
    private Label titleLabel;

    @FXML
    private DatePicker fromPicker;
    @FXML
    private DatePicker toPicker;
    @FXML
    private TableView<HistoryEntry> historyTable;
    @FXML
    private TableColumn<HistoryEntry, String> historyDateColumn;
    @FXML
    private TableColumn<HistoryEntry, String> historyTypeColumn;
    @FXML
    private TableColumn<HistoryEntry, String> historyUserColumn;
    @FXML
    private TableColumn<HistoryEntry, String> historyStatusColumn;

    @FXML
    private Spinner<Integer> topSpinner;
    @FXML
    private TableView<UserStat> topTable;
    @FXML
    private TableColumn<UserStat, String> topUserColumn;
    @FXML
    private TableColumn<UserStat, Long> topFriendsColumn;

    @FXML
    private TableView<FriendSuggestion> suggestionTable;
    @FXML
    private TableColumn<FriendSuggestion, String> suggestionUserColumn;
    @FXML
    private TableColumn<FriendSuggestion, Long> suggestionCommonColumn;

    @FXML
    private PieChart statusChart;
    @FXML
    private BarChart<String, Number> monthChart;

    /**
     * Called by FXMLLoader: connects the columns and the lists and sets the default period.
     */
    @FXML
    private void initialize() {
        // ce afiseaza fiecare coloana din obiectul de pe rand
        historyDateColumn.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(c.getValue().date().format(DATE_FORMAT)));
        historyTypeColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(typeText(c.getValue())));
        historyUserColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(fullName(c.getValue().otherUser())));
        historyStatusColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().status() == null ? "" : c.getValue().status().toString()));   // prietenia nu are status
        topUserColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(fullName(c.getValue().user())));
        topFriendsColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().friendCount()));
        suggestionUserColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(fullName(c.getValue().user())));
        suggestionCommonColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().commonFriends()));

        // fiecare tabel primeste lista lui
        historyTable.setItems(history);
        topTable.setItems(topUsers);
        suggestionTable.setItems(suggestions);
        historyTable.setPlaceholder(new Label("Press Show to see the history"));
        monthChart.setAnimated(false);                              // etichetele axei apar imediat, fara animatie
        statusChart.setAnimated(false);

        // perioada implicita: ultima luna
        toPicker.setValue(LocalDate.now());
        fromPicker.setValue(LocalDate.now().minusMonths(1));
    }

    /**
     * Gives the window the service and the user it shows the reports for.
     *
     * @param reportService the report service
     * @param currentUser   the user whose reports are shown
     * @param stage         this window, the owner of the messages
     */
    public void setData(ReportService reportService, User currentUser, Stage stage) {
        this.reportService = reportService;
        this.currentUser = currentUser;
        this.stage = stage;
        titleLabel.setText("Reports for " + fullName(currentUser));
    }

    /**
     * R1: shows the history of the current user for the chosen period.
     */
    @FXML
    private void onShowHistory() {
        history.clear();                                            // sa nu ramana rezultatul vechi daca perioada e gresita
        run(() -> {
            // perioada invalida (lipsa sau de la > pana la) face service-ul sa arunce o exceptie, prinsa de run
            history.setAll(reportService.getHistory(currentUser.getID(), fromPicker.getValue(), toPicker.getValue()));
            if (history.isEmpty()) {
                showEmpty("There is no activity in the chosen period.");
            }
        });
    }

    /**
     * R2: shows the N users with the most friends.
     */
    @FXML
    private void onShowTop() {
        topUsers.clear();
        run(() -> {
            topSpinner.increment(0);                                // citeste si numarul scris de mana in spinner
            topUsers.setAll(reportService.getTopUsers(topSpinner.getValue()));
            if (topUsers.isEmpty()) {
                showEmpty("There are no users.");
            }
        });
    }

    /**
     * R3: shows the friend suggestions of the current user.
     */
    @FXML
    private void onShowSuggestions() {
        suggestions.clear();
        run(() -> {
            suggestions.setAll(reportService.getSuggestions(currentUser.getID()));
            if (suggestions.isEmpty()) {
                showEmpty("There are no suggestions for " + fullName(currentUser) + ".");
            }
        });
    }

    /**
     * R4: shows the requests by status and the new friendships by month.
     */
    @FXML
    private void onShowStatistics() {
        statusChart.getData().clear();
        monthChart.getData().clear();
        run(() -> {
            Statistics statistics = reportService.getStatistics(currentUser.getID());

            // graficul rotund: doar statusurile care au cereri, ca felia cu 0 sa nu incurce
            statusChart.setData(FXCollections.observableArrayList(
                    statistics.requestsByStatus().stream()
                            .filter(s -> s.count() > 0)
                            .map(s -> new PieChart.Data(s.status() + " (" + s.count() + ")", s.count()))
                            .toList()));

            // graficul cu bare: o bara pe luna
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.getData().setAll(statistics.newFriendshipsByMonth().stream()
                    .map(m -> new XYChart.Data<String, Number>(m.month().toString(), m.newFriendships()))
                    .toList());
            monthChart.getData().add(series);

            if (statusChart.getData().isEmpty() && series.getData().isEmpty()) {
                showEmpty("There are no requests or friendships for " + fullName(currentUser) + ".");
            }
        });
    }

    // raport gol: mesaj, nu eroare
    private void showEmpty(String text) {
        MessageAlert.showMessage(stage, Alert.AlertType.INFORMATION, "Empty report", text);
    }

    // exceptiile devin mesaj pe ecran
    private boolean run(Runnable action) {
        return ErrorHandling.run(stage, action);
    }

    private static String typeText(HistoryEntry entry) {
        return switch (entry.type()) {
            case FRIENDSHIP -> "Friendship";
            case REQUEST_SENT -> "Request sent";
            case REQUEST_RECEIVED -> "Request received";
        };
    }

    private static String fullName(User user) {
        return user == null ? "" : user.getFirstName() + " " + user.getLastName();
    }
}