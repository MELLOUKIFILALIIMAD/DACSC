package Cryptographie;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.io.FileOutputStream;
import java.io.ObjectOutputStream;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Security;

public class GenereClesRSA {

    public static void main(String[] args) throws Exception {
        Security.addProvider(new BouncyCastleProvider());

        KeyPairGenerator genCles = KeyPairGenerator.getInstance("RSA", "BC");
        genCles.initialize(2048, new SecureRandom());
        KeyPair deuxCles = genCles.generateKeyPair();
        PublicKey clePublique = deuxCles.getPublic();
        PrivateKey clePrivee = deuxCles.getPrivate();

        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(MyCrypto.FICHIER_CLE_PUBLIQUE))) {
            oos.writeObject(clePublique);
        }
        System.out.println("Serialisation de la cle publique dans " + MyCrypto.FICHIER_CLE_PUBLIQUE);

        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(MyCrypto.FICHIER_CLE_PRIVEE))) {
            oos.writeObject(clePrivee);
        }
        System.out.println("Serialisation de la cle privee dans " + MyCrypto.FICHIER_CLE_PRIVEE);
    }
}