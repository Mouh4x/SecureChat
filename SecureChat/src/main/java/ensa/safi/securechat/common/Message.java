package ensa.safi.securechat.common;

public class Message {
    public String sender;
    public long timestamp;
    public String iv;
    public String ciphertext;
    public String tag;

    public Message() {}

    public Message(String sender, long timestamp, String iv, String ciphertext, String tag) {
        this.sender = sender;
        this.timestamp = timestamp;
        this.iv = iv;
        this.ciphertext = ciphertext;
        this.tag = tag;
    }
}
