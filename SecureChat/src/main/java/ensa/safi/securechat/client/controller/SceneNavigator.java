package ensa.safi.securechat.client.controller;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;

public class SceneNavigator {
    public static Scene loadLoginScene() throws Exception {
        Parent root = FXMLLoader.load(SceneNavigator.class.getResource("/fxml/login.fxml"));
        return new Scene(root);
    }
    public static Scene loadChatScene() throws Exception {
        Parent root = FXMLLoader.load(SceneNavigator.class.getResource("/fxml/chat.fxml"));
        return new Scene(root);
    }
}
