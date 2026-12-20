package Cryptographie;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Security;
import java.security.Signature;
import java.util.Arrays;

public class MyCrypto {

    public static final String FICHIER_CLE_PUBLIQUE = "clePubliqueClient.ser";
    public static final String FICHIER_CLE_PRIVEE = "clePriveeClient.ser";

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    public static byte[] creerSel() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        dos.writeLong(System.currentTimeMillis());
        dos.writeDouble(new SecureRandom().nextDouble());
        return baos.toByteArray();
    }

    public static byte[] digestSale(String numeroClient, byte[] sel) throws GeneralSecurityException {
        MessageDigest md = MessageDigest.getInstance("SHA-256", "BC");
        md.update(numeroClient.getBytes());
        md.update(sel);
        return md.digest();
    }

    public static boolean digestsIdentiques(byte[] a, byte[] b) {
        return MessageDigest.isEqual(a, b);
    }

    public static SecretKey genererCleSession() throws GeneralSecurityException {
        KeyGenerator cleGen = KeyGenerator.getInstance("AES", "BC");
        cleGen.init(128, new SecureRandom());
        return cleGen.generateKey();
    }

    public static SecretKey cleSessionDepuisBytes(byte[] octets) {
        return new SecretKeySpec(octets, "AES");
    }

    public static byte[] CryptSymAES(SecretKey cle, byte[] data) throws GeneralSecurityException {
        byte[] vecteurInit = new byte[16];
        new SecureRandom().nextBytes(vecteurInit);
        Cipher chiffrement = Cipher.getInstance("AES/CBC/PKCS5Padding", "BC");
        chiffrement.init(Cipher.ENCRYPT_MODE, cle, new IvParameterSpec(vecteurInit));
        byte[] crypte = chiffrement.doFinal(data);
        byte[] resultat = new byte[16 + crypte.length];
        System.arraycopy(vecteurInit, 0, resultat, 0, 16);
        System.arraycopy(crypte, 0, resultat, 16, crypte.length);
        return resultat;
    }

    public static byte[] DecryptSymAES(SecretKey cle, byte[] data) throws GeneralSecurityException {
        if (data == null || data.length <= 16) {
            throw new GeneralSecurityException("Donnees chiffrees invalides");
        }
        byte[] vecteurInit = Arrays.copyOfRange(data, 0, 16);
        byte[] crypte = Arrays.copyOfRange(data, 16, data.length);
        Cipher chiffrement = Cipher.getInstance("AES/CBC/PKCS5Padding", "BC");
        chiffrement.init(Cipher.DECRYPT_MODE, cle, new IvParameterSpec(vecteurInit));
        return chiffrement.doFinal(crypte);
    }

    public static byte[] CryptAsymRSA(PublicKey cle, byte[] data) throws GeneralSecurityException {
        Cipher chiffrementE = Cipher.getInstance("RSA/ECB/PKCS1Padding", "BC");
        chiffrementE.init(Cipher.ENCRYPT_MODE, cle);
        return chiffrementE.doFinal(data);
    }

    public static byte[] DecryptAsymRSA(PrivateKey cle, byte[] data) throws GeneralSecurityException {
        Cipher chiffrementD = Cipher.getInstance("RSA/ECB/PKCS1Padding", "BC");
        chiffrementD.init(Cipher.DECRYPT_MODE, cle);
        return chiffrementD.doFinal(data);
    }

    public static byte[] signer(PrivateKey clePrivee, byte[] data) throws GeneralSecurityException {
        Signature s = Signature.getInstance("SHA256withRSA", "BC");
        s.initSign(clePrivee);
        s.update(data);
        return s.sign();
    }

    public static boolean verifierSignature(PublicKey clePublique, byte[] data, byte[] signature) throws GeneralSecurityException {
        if (signature == null) {
            return false;
        }
        Signature s = Signature.getInstance("SHA256withRSA", "BC");
        s.initVerify(clePublique);
        s.update(data);
        return s.verify(signature);
    }

    public static byte[] hmac(SecretKey cleSession, byte[] data) throws GeneralSecurityException {
        Mac hm = Mac.getInstance("HMAC-SHA256", "BC");
        hm.init(cleSession);
        hm.update(data);
        return hm.doFinal();
    }

    public static boolean verifierHmac(SecretKey cleSession, byte[] data, byte[] hmacRecu) throws GeneralSecurityException {
        if (hmacRecu == null) {
            return false;
        }
        return MessageDigest.isEqual(hmac(cleSession, data), hmacRecu);
    }

    public static byte[] donneesASigner(String commande, String clientId, byte[] complement) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        dos.writeUTF(commande);
        dos.writeUTF(clientId);
        if (complement != null) {
            dos.write(complement);
        }
        return baos.toByteArray();
    }

    public static byte[] donneesReponse(String[] champs) {
        return String.join("#", champs).getBytes();
    }

    public static PublicKey RecupereClePubliqueClient() throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(FICHIER_CLE_PUBLIQUE))) {
            return (PublicKey) ois.readObject();
        }
    }

    public static PrivateKey RecupereClePriveeClient() throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(FICHIER_CLE_PRIVEE))) {
            return (PrivateKey) ois.readObject();
        }
    }
}