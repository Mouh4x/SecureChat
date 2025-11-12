package ensa.safi.securechat.server;

import com.google.gson.Gson;
import ensa.safi.securechat.common.Message;
import ensa.safi.securechat.security.CryptoUtils;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Base64;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;

public class SecureChatServer {
    private final int port;
    private final Map<String, ServerClientHandler> clients = Collections.synchronizedMap(new HashMap<>());
    private final Map<String, SecretKey> clientKeys = Collections.synchronizedMap(new HashMap<>());
    private final KeyPair rsaKeyPair;
    private final Gson gson = new Gson();

    public SecureChatServer(int port) throws RuntimeException {
        this.port = port;
        try {
            this.rsaKeyPair = CryptoUtils.generateRSAKeyPair();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("SecureChat Server started on port " + port);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                ServerClientHandler handler = new ServerClientHandler(clientSocket, this);
                new Thread(handler, "ClientHandler").start();
            }
        }
    }

    protected boolean registerClient(String nickname, ServerClientHandler handler) {
        synchronized (clients) {
            if (clients.containsKey(nickname)) return false;
            clients.put(nickname, handler);
        }
        return true;
    }

    protected void removeClient(String nickname) {
        synchronized (clients) {
            clients.remove(nickname);
        }
        synchronized (clientKeys) { clientKeys.remove(nickname); }
        broadcastEncrypted("[Server]", nickname + " s'est déconnecté.");
        sendUserList();
    }

    protected void broadcast(String message) {
        synchronized (clients) {
            for (ServerClientHandler h : clients.values()) {
                h.send(message);
            }
        }
    }

    protected void sendUserList() {
        String list;
        synchronized (clients) { list = String.join(",", clients.keySet()); }
        String line = "USERS:" + list;
        synchronized (clients) {
            for (ServerClientHandler h : clients.values()) h.send(line);
        }
    }

    public String getPublicKeyB64() {
        return Base64.getEncoder().encodeToString(rsaKeyPair.getPublic().getEncoded());
    }

    public java.security.PrivateKey getPrivateKey() { return rsaKeyPair.getPrivate(); }

    public void setClientKey(String nickname, SecretKey key) {
        synchronized (clientKeys) { clientKeys.put(nickname, key); }
    }

    public SecretKey getClientKey(String nickname) {
        synchronized (clientKeys) { return clientKeys.get(nickname); }
    }

    public void broadcastEncrypted(String sender, String plaintext) {
        synchronized (clients) {
            for (Map.Entry<String, ServerClientHandler> entry : clients.entrySet()) {
                String nick = entry.getKey();
                ServerClientHandler h = entry.getValue();
                SecretKey key = getClientKey(nick);
                if (key == null) continue;
                try {
                    byte[] iv = CryptoUtils.randomIV();
                    String cipherB64 = CryptoUtils.aesGcmEncrypt(plaintext.getBytes(StandardCharsets.UTF_8), iv, key);
                    Message m = new Message(sender, System.currentTimeMillis(), Base64.getEncoder().encodeToString(iv), cipherB64, null);
                    h.send(gson.toJson(m));
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        int port = 5555;
        if (args.length > 0) port = Integer.parseInt(args[0]);
        new SecureChatServer(port).start();
    }
}
