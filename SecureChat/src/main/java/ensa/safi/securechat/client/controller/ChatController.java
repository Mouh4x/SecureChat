package ensa.safi.securechat.client.controller;

import ensa.safi.securechat.client.net.ChatClient;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

public class ChatController {
    @FXML private TextArea chatArea;
    @FXML private TextField inputField;
    @FXML private Button sendButton;
    @FXML private ListView<String> usersList;

    private static ChatClient sharedClient;

    public static void setSharedClient(ChatClient c) { sharedClient = c; }

    @FXML
    public void initialize() {
        if (sharedClient != null) {
            sharedClient.setOnMessage(msg -> Platform.runLater(() -> chatArea.appendText(msg + "\n")));
            sharedClient.setOnUserListUpdate(list -> Platform.runLater(() -> {
                usersList.getItems().setAll(list);
            }));
            sharedClient.setOnDisconnect(() -> Platform.runLater(() -> chatArea.appendText("[Déconnecté]\n")));
            sharedClient.startReaderThread();
        }
    }

    @FXML
    public void onSend() {
        String text = inputField.getText().trim();
        if (text.isEmpty() || sharedClient == null) return;
        sharedClient.sendMessage(text);
        inputField.clear();
    }

    @FXML
    public void onQuit() {
        if (sharedClient != null) {
            sharedClient.close();
        }
        System.exit(0);
    }
}
