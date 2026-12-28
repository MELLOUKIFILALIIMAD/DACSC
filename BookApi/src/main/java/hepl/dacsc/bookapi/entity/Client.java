package hepl.dacsc.bookapi.entity;

public class Client {

    private Integer id;
    private String name;
    private String firstName;
    private String address;

    public Client() {
    }

    public Client(Integer id, String name, String firstName, String address) {
        this.id = id;
        this.name = name;
        this.firstName = firstName;
        this.address = address;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
}