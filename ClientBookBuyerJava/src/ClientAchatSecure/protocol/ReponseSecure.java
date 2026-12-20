package ClientAchatSecure.protocol;

import java.io.Serializable;

public class ReponseSecure implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String[] champs;
    private final byte[] data;
    private final byte[] hmac;

    public ReponseSecure(String[] champs, byte[] data, byte[] hmac) {
        this.champs = champs;
        this.data = data;
        this.hmac = hmac;
    }

    public String[] getChamps() {
        return champs;
    }

    public byte[] getData() {
        return data;
    }

    public byte[] getHmac() {
        return hmac;
    }
}