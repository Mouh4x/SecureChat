package ensa.safi.securechat.security;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.util.Base64;
import java.security.SecureRandom;
import java.security.spec.X509EncodedKeySpec;

public class CryptoUtils {
    public static KeyPair generateRSAKeyPair() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        return kpg.generateKeyPair();
    }

    public static SecretKey generateAESKey() throws Exception {
        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(256);
        return kg.generateKey();
    }

    public static String rsaEncrypt(byte[] data, PublicKey key) throws Exception {
        Cipher c = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        c.init(Cipher.ENCRYPT_MODE, key);
        return Base64.getEncoder().encodeToString(c.doFinal(data));
    }

    public static byte[] rsaDecrypt(String b64, PrivateKey key) throws Exception {
        Cipher c = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        c.init(Cipher.DECRYPT_MODE, key);
        return c.doFinal(Base64.getDecoder().decode(b64));
    }

    public static String aesGcmEncrypt(byte[] plaintext, byte[] iv, SecretKey key) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        GCMParameterSpec spec = new GCMParameterSpec(128, iv);
        c.init(Cipher.ENCRYPT_MODE, key, spec);
        return Base64.getEncoder().encodeToString(c.doFinal(plaintext));
    }

    public static byte[] aesGcmDecrypt(String b64cipher, byte[] iv, SecretKey key) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        GCMParameterSpec spec = new GCMParameterSpec(128, iv);
        c.init(Cipher.DECRYPT_MODE, key, spec);
        return c.doFinal(Base64.getDecoder().decode(b64cipher));
    }

    public static String encodeKey(SecretKey key) {
        return Base64.getEncoder().encodeToString(key.getEncoded());
    }

    public static SecretKey decodeAesKey(String b64) {
        byte[] d = Base64.getDecoder().decode(b64);
        return new SecretKeySpec(d, "AES");
    }

    public static byte[] randomIV() {
        byte[] iv = new byte[12]; // 96-bit IV recommended for GCM
        new SecureRandom().nextBytes(iv);
        return iv;
    }

    public static String b64(byte[] data) { return Base64.getEncoder().encodeToString(data); }
    public static byte[] deb64(String s) { return Base64.getDecoder().decode(s); }

    public static PublicKey decodeRSAPublicKeyFromB64(String b64) throws Exception {
        byte[] enc = Base64.getDecoder().decode(b64);
        X509EncodedKeySpec spec = new X509EncodedKeySpec(enc);
        return java.security.KeyFactory.getInstance("RSA").generatePublic(spec);
    }
}
