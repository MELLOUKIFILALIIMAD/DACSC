package hepl.dacsc.bookapi.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Caddy {

    private Integer id;
    private Integer clientId;
    private LocalDateTime date;
    private BigDecimal amount;
    private boolean payed;

    public Caddy() {
    }

    public Caddy(Integer id, Integer clientId, LocalDateTime date, BigDecimal amount, boolean payed) {
        this.id = id;
        this.clientId = clientId;
        this.date = date;
        this.amount = amount;
        this.payed = payed;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getClientId() { return clientId; }
    public void setClientId(Integer clientId) { this.clientId = clientId; }

    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public boolean isPayed() { return payed; }
    public void setPayed(boolean payed) { this.payed = payed; }
}