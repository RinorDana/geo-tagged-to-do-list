package app;

import app.services.LanguageManager;
import app.services.Session;
import app.services.SettingsState;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MainScreenController {

    @FXML private BorderPane rootPane;
    @FXML private Button mapBtn;
    @FXML private Button profileBtn;
    @FXML private Button tasksBtn;
    @FXML private Button settingsBtn;
    @FXML private Button logoutBtn;
    @FXML private Button exitBtn;
    @FXML private StackPane centerContainer;

    @FXML
    public void initialize() {
        refreshLanguage();
        applyTheme();
    }

    @FXML
    public void exitApp(ActionEvent e) {
        Platform.exit();
    }

    @FXML
    public void logout(ActionEvent e) {
        Session.clear();
        try {
            Parent loginRoot = FXMLLoader.load(getClass().getResource("/view/LoginView.fxml"));
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setScene(new Scene(loginRoot, 900, 600));
        } catch (Exception ex) {
            ex.printStackTrace();
            setCenter(new Label("Could not return to login."));
        }
    }

    @FXML
    public void showMap(ActionEvent e) {
        try {
            Node mapView = FXMLLoader.load(getClass().getResource("/view/MapView.fxml"));
            setCenter(mapView);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    @FXML
    public void showProfile(ActionEvent e) {
        applyTheme();

        StackPane wrapper = new StackPane();
        wrapper.setStyle("-fx-padding: 30;");
        wrapper.setAlignment(Pos.TOP_CENTER);

        VBox profileCard = new VBox(18);
        profileCard.prefWidthProperty().bind(wrapper.widthProperty().subtract(60));
        profileCard.setFillWidth(true);
        profileCard.setMaxWidth(700);
        profileCard.setStyle(cardStyle());

        Label titleLabel = new Label(LanguageManager.getText("profile"));
        titleLabel.setStyle(titleStyle());

        Label subtitleLabel = new Label(LanguageManager.getText("account_info"));
        subtitleLabel.setStyle(subtitleStyle());

        String emailText = Session.getEmail().isBlank()
                ? LanguageManager.getText("not_set")
                : Session.getEmail();

        profileCard.getChildren().addAll(
                titleLabel,
                subtitleLabel,
                makeProfileRow(LanguageManager.getText("name"), Session.getName()),
                makeProfileRow(LanguageManager.getText("username"), Session.getUsername()),
                makeProfileRow(LanguageManager.getText("email"), emailText),
                makeProfileRow(LanguageManager.getText("region"), Session.getRegion())
        );

        wrapper.getChildren().add(profileCard);
        setCenter(wrapper);
    }

    @FXML
    public void showTasks(ActionEvent e) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/TasksView.fxml"));
            Parent view = loader.load();
            setCenter(view);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    @FXML
    public void showSettings(ActionEvent e) {
        applyTheme();
        refreshLanguage();

        StackPane wrapper = new StackPane();
        wrapper.setStyle("-fx-padding: 30;");
        wrapper.setAlignment(Pos.TOP_CENTER);

        VBox settingsCard = new VBox(18);
        settingsCard.setFillWidth(true);
        settingsCard.setMaxWidth(700);
        settingsCard.prefWidthProperty().bind(wrapper.widthProperty().subtract(60));
        settingsCard.setStyle(cardStyle());

        Label titleLabel = new Label(LanguageManager.getText("settings"));
        titleLabel.setStyle(titleStyle());

        Label subtitleLabel = new Label(LanguageManager.getText("settings_subtitle"));
        subtitleLabel.setStyle(subtitleStyle());

        ComboBox<String> languageBox = new ComboBox<>();
        languageBox.getItems().addAll("English", "Spanish");
        languageBox.setValue(SettingsState.getLanguage());

        ComboBox<String> distanceBox = new ComboBox<>();
        distanceBox.getItems().addAll("Miles", "Kilometers");
        distanceBox.setValue(SettingsState.getDistanceUnit());

        ComboBox<String> themeBox = new ComboBox<>();
        themeBox.getItems().addAll("Dark", "Light");
        themeBox.setValue(SettingsState.getTheme());

        Button saveButton = new Button(LanguageManager.getText("save"));
        saveButton.setStyle(saveButtonStyle());
        saveButton.setOnAction(event -> {
            SettingsState.setLanguage(languageBox.getValue());
            SettingsState.setDistanceUnit(distanceBox.getValue());
            SettingsState.setTheme(themeBox.getValue());
            refreshLanguage();
            applyTheme();
            showSettings(null);
        });

        settingsCard.getChildren().addAll(
                titleLabel,
                subtitleLabel,
                makeSettingsGroup(LanguageManager.getText("language"), languageBox),
                makeSettingsGroup(LanguageManager.getText("distance"), distanceBox),
                makeSettingsGroup(LanguageManager.getText("theme"), themeBox),
                saveButton
        );

        wrapper.getChildren().add(settingsCard);
        setCenter(wrapper);
    }

    private void setCenter(Node node) {
        centerContainer.getChildren().setAll(node);
    }

    private void refreshLanguage() {
        mapBtn.setText(LanguageManager.getText("map"));
        profileBtn.setText(LanguageManager.getText("profile"));
        tasksBtn.setText(LanguageManager.getText("tasks"));
        settingsBtn.setText(LanguageManager.getText("settings"));
        logoutBtn.setText(LanguageManager.getText("logout"));
        exitBtn.setText(LanguageManager.getText("exit"));
    }

    private void applyTheme() {
        rootPane.getStyleClass().remove("main-root-light");
        if (SettingsState.isLightTheme()) {
            rootPane.getStyleClass().add("main-root-light");
        }
    }

    private VBox makeProfileRow(String labelText, String valueText) {
        Label label = new Label(labelText);
        label.setStyle(smallLabelStyle());

        Label value = new Label(valueText);
        value.setStyle(SettingsState.isLightTheme()
                ? "-fx-text-fill: #102315; -fx-font-size: 20px; -fx-font-weight: 600;"
                : "-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: 600;");

        VBox box = new VBox(4, label, value);
        box.setMaxWidth(Double.MAX_VALUE);
        box.setStyle(groupStyle());
        return box;
    }

    private VBox makeSettingsGroup(String labelText, ComboBox<String> comboBox) {
        Label label = new Label(labelText);
        label.setStyle(smallLabelStyle());

        comboBox.setMaxWidth(Double.MAX_VALUE);
        comboBox.getStyleClass().add("settings-combo");

        VBox group = new VBox(8, label, comboBox);
        group.setMaxWidth(Double.MAX_VALUE);
        group.setStyle(groupStyle());
        return group;
    }

    private String cardStyle() {
        if (SettingsState.isLightTheme()) {
            return "-fx-background-color: rgba(255,255,255,0.86);"
                    + "-fx-background-radius: 18;"
                    + "-fx-border-color: rgba(30,120,60,0.20);"
                    + "-fx-border-radius: 18;"
                    + "-fx-padding: 28;"
                    + "-fx-effect: dropshadow(gaussian, rgba(20,50,25,0.16), 18, 0.18, 0, 6);";
        }

        return "-fx-background-color: rgba(255,255,255,0.08);"
                + "-fx-background-radius: 20;"
                + "-fx-border-color: rgba(255,255,255,0.15);"
                + "-fx-border-radius: 20;"
                + "-fx-padding: 28;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.35), 18, 0.2, 0, 6);";
    }

    private String groupStyle() {
        return SettingsState.isLightTheme()
                ? "-fx-background-color: rgba(28,120,60,0.08); -fx-background-radius: 14; -fx-padding: 14 16 14 16;"
                : "-fx-background-color: rgba(255,255,255,0.05); -fx-background-radius: 14; -fx-padding: 14 16 14 16;";
    }

    private String titleStyle() {
        return SettingsState.isLightTheme()
                ? "-fx-text-fill: #102315; -fx-font-size: 30px; -fx-font-weight: bold;"
                : "-fx-text-fill: white; -fx-font-size: 30px; -fx-font-weight: bold;";
    }

    private String subtitleStyle() {
        return SettingsState.isLightTheme()
                ? "-fx-text-fill: rgba(30,70,40,0.74); -fx-font-size: 13px;"
                : "-fx-text-fill: rgba(220,235,225,0.72); -fx-font-size: 13px;";
    }

    private String smallLabelStyle() {
        return SettingsState.isLightTheme()
                ? "-fx-text-fill: rgba(30,70,40,0.80); -fx-font-size: 12px; -fx-font-weight: bold;"
                : "-fx-text-fill: rgba(210,230,220,0.78); -fx-font-size: 12px; -fx-font-weight: bold;";
    }

    private String saveButtonStyle() {
        return "-fx-background-color: linear-gradient(from 0% 0% to 0% 100%, #3e9b57, #246b38);"
                + "-fx-text-fill: white;"
                + "-fx-font-size: 14px;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 12;"
                + "-fx-padding: 10 18 10 18;"
                + "-fx-cursor: hand;";
    }
}
