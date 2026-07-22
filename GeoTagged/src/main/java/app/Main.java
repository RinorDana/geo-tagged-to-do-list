package app;

import app.services.ReminderService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

public class Main extends Application {
    @Override
    public void start(Stage stage) throws Exception {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/view/LoginView.fxml")
        );

        Parent root = loader.load();
        Scene scene = new Scene(root, 900, 600);

        stage.setTitle("Geo To-Do List");
        stage.setScene(scene);
        stage.getIcons().add(new Image(
        getClass().getResourceAsStream("/GeoTaggedIcon.png")
        ));
        stage.show();
        ReminderService.start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
