package ensa.safi.securechat.client;

import ensa.safi.securechat.client.controller.SceneNavigator;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class SecureChatClientApp extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        Scene login = SceneNavigator.loadLoginScene();
        stage.setTitle("SecureChat - Login");
        stage.setScene(login);
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
