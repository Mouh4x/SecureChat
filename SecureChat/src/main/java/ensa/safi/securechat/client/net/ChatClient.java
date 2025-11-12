package ensa.safi.securechat.client.net;

import java.io.*;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.crypto.SecretKey;
import com.google.gson.Gson;
import ensa.safi.securechat.common.Message;
import ensa.safi.securechat.security.CryptoUtils;
import java.nio.charset.StandardCharsets;

public class ChatClient {
    private final String host;
    private final int port;
    private final String nickname;

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;

    private Thread readerThread;

    private Consumer<String> onMessage = s -> {};
    private Consumer<List<String>> onUserListUpdate = l -> {};
    private Runnable onDisconnect = () -> {};

    private SecretKey aesKey;
    private final Gson gson = new Gson();

    public ChatClient(String host, int port, String nickname) {
        this.host = host; this.port = port; this.nickname = nickname;
    }

    public boolean connect() {
        try {
            socket = new Socket(host, port);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
            writer.println(nickname);
            String resp = reader.readLine();
            if (resp == null || !resp.equals("OK")) {
                close();
                return false;
            }
            // Receive server RSA public key
            String pkLine = reader.readLine();
            if (pkLine == null || !pkLine.startsWith("PUBKEY:")) {
                close();
                return false;
            }
            String pubKeyB64 = pkLine.substring(7);
            // Generate AES and send encrypted key
            aesKey = CryptoUtils.generateAESKey();
            String encKeyB64 = CryptoUtils.rsaEncrypt(aesKey.getEncoded(), CryptoUtils.decodeRSAPublicKeyFromB64(pubKeyB64));
            writer.println("AESKEY:" + encKeyB64);
            return true;
        } catch (IOException e) {
            return false;
        } catch (Exception e) {
            close();
            return false;
        }
    }

    public void startReaderThread() {
        readerThread = new Thread(() -> {
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("USERS:")) {
                        String[] parts = line.substring(6).split(",");
                        List<String> list = new ArrayList<>();
                        for (String p: parts) if (!p.isEmpty()) list.add(p);
                        onUserListUpdate.accept(list);
                    } else if (line.startsWith("{")) {
                        try {
                            Message m = gson.fromJson(line, Message.class);
                            if (aesKey != null) {
                                byte[] iv = java.util.Base64.getDecoder().decode(m.iv);
                                String plaintext = new String(CryptoUtils.aesGcmDecrypt(m.ciphertext, iv, aesKey), StandardCharsets.UTF_8);
                                onMessage.accept(m.sender + ": " + plaintext);
                            } else {
                                onMessage.accept(line);
                            }
                        } catch (Exception ex) {
                            onMessage.accept(line);
                        }
                    } else {
                        onMessage.accept(line);
                    }
                }
            } catch (IOException ignored) {
            } finally {
                onDisconnect.run();
                close();
            }
        }, "ChatClient-Reader");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    public void sendMessage(String text) {
        if (writer == null) return;
        try {
            if (aesKey != null) {
                byte[] iv = CryptoUtils.randomIV();
                String cipherB64 = CryptoUtils.aesGcmEncrypt(text.getBytes(StandardCharsets.UTF_8), iv, aesKey);
                Message m = new Message(nickname, System.currentTimeMillis(), java.util.Base64.getEncoder().encodeToString(iv), cipherB64, null);
                writer.println(gson.toJson(m));
            } else {
                writer.println(text);
            }
        } catch (Exception e) {
            // fallback
            writer.println(text);
        }
    }

    public void close() {
        try { if (writer != null) writer.close(); } catch (Exception ignored) {}
        try { if (reader != null) reader.close(); } catch (Exception ignored) {}
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
    }

    public void setOnMessage(Consumer<String> onMessage) { this.onMessage = onMessage; }
    public void setOnUserListUpdate(Consumer<List<String>> onUserListUpdate) { this.onUserListUpdate = onUserListUpdate; }
    public void setOnDisconnect(Runnable onDisconnect) { this.onDisconnect = onDisconnect; }
}
