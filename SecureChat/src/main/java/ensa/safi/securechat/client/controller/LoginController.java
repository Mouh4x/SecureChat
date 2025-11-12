package ensa.safi.securechat.client.controller;

import ensa.safi.securechat.client.net.ChatClient;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class LoginController {
    @FXML private TextField ipField;
    @FXML private TextField portField;
    @FXML private TextField nicknameField;
    @FXML private Button connectButton;

    @FXML
    public void onConnect(ActionEvent event) {
        String ip = ipField.getText().trim();
        String portStr = portField.getText().trim();
        String nick = nicknameField.getText().trim();
        if (ip.isEmpty() || portStr.isEmpty() || nick.isEmpty()) {
            showError("Veuillez remplir IP, Port et Pseudo");
            return;
        }
        int port;
        try { port = Integer.parseInt(portStr); } catch (Exception e) { showError("Port invalide"); return; }
        try {
            ChatClient client = new ChatClient(ip, port, nick);
            if (!client.connect()) {
                showError("Connexion échouée");
                return;
            }
            ChatController.setSharedClient(client);
            Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
            stage.setTitle("SecureChat - "+nick);
            stage.setScene(SceneNavigator.loadChatScene());
        } catch (Exception e) {
            showError("Erreur: "+e.getMessage());
        }
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }
}
