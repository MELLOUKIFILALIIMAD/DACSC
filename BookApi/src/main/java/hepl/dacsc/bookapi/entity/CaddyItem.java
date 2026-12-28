package hepl.dacsc.bookapi.entity;

public class CaddyItem {

    private Integer id;
    private Integer caddyId;
    private Book book;
    private int quantity;

    public CaddyItem() {
    }

    public CaddyItem(Integer id, Integer caddyId, Book book, int quantity) {
        this.id = id;
        this.caddyId = caddyId;
        this.book = book;
        this.quantity = quantity;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getCaddyId() { return caddyId; }
    public void setCaddyId(Integer caddyId) { this.caddyId = caddyId; }

    public Book getBook() { return book; }
    public void setBook(Book book) { this.book = book; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}