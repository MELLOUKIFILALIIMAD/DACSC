package ClientAchatSecure.protocol;

import java.io.Serializable;

public class RequeteSecure implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String[] champs;
    private final byte[] data;
    private final byte[] signature;

    public RequeteSecure(String[] champs, byte[] data, byte[] signature) {
        this.champs = champs;
        this.data = data;
        this.signature = signature;
    }

    public String[] getChamps() {
        return champs;
    }

    public byte[] getData() {
        return data;
    }

    public byte[] getSignature() {
        return signature;
    }
}