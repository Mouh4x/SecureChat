package ensa.safi.securechat.server;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import com.google.gson.Gson;
import ensa.safi.securechat.common.Message;
import ensa.safi.securechat.security.CryptoUtils;

public class ServerClientHandler implements Runnable {
    private final Socket socket;
    private final SecureChatServer server;
    private BufferedReader reader;
    private PrintWriter writer;
    private String nickname;
    private final Gson gson = new Gson();

    public ServerClientHandler(Socket socket, SecureChatServer server) {
        this.socket = socket; this.server = server;
    }

    @Override
    public void run() {
        try {
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);

            nickname = reader.readLine();
            if (nickname == null || nickname.isEmpty() || !server.registerClient(nickname, this)) {
                writer.println("ERROR");
                close();
                return;
            }
            // Confirm registration to this client BEFORE any broadcasts
            writer.println("OK");

            // Send RSA public key to client for AES key exchange
            writer.println("PUBKEY:" + server.getPublicKeyB64());

            // Expect AES key encrypted with RSA
            String aesLine = reader.readLine();
            if (aesLine == null || !aesLine.startsWith("AESKEY:")) {
                close();
                return;
            }
            String encKeyB64 = aesLine.substring(7);
            try {
                byte[] rawKey = CryptoUtils.rsaDecrypt(encKeyB64, server.getPrivateKey());
                SecretKey aesKey = new SecretKeySpec(rawKey, "AES");
                server.setClientKey(nickname, aesKey);
                System.out.println("[Secure] Chiffrement AES-GCM établi avec le client '" + nickname + "'.");
            } catch (Exception e) {
                close();
                return;
            }

            // Now notify others (encrypted) and update user lists
            server.broadcastEncrypted("[Server]", nickname + " a rejoint la discussion.");
            server.sendUserList();

            String line;
            while ((line = reader.readLine()) != null) {
                try {
                    if (line.startsWith("USERS:")) continue; // ignore malformed client input
                    if (line.startsWith("{")) {
                        // Encrypted JSON message from client
                        Message m = gson.fromJson(line, Message.class);
                        SecretKey key = server.getClientKey(nickname);
                        if (key == null) continue;
                        byte[] iv = java.util.Base64.getDecoder().decode(m.iv);
                        String plaintext = new String(CryptoUtils.aesGcmDecrypt(m.ciphertext, iv, key), StandardCharsets.UTF_8);
                        server.broadcastEncrypted(nickname, plaintext);
                    } else {
                        // Encrypted-only mode: ignore any non-JSON chat payloads
                    }
                } catch (Exception ignored) {
                }
            }
        } catch (IOException ignored) {
        } finally {
            if (nickname != null) server.removeClient(nickname);
            close();
        }
    }

    public void send(String msg) {
        if (writer != null) writer.println(msg);
    }

    private void close() {
        try { if (writer != null) writer.close(); } catch (Exception ignored) {}
        try { if (reader != null) reader.close(); } catch (Exception ignored) {}
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
    }
}
