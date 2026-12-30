package software.ulpgc.katas.adapters;

public class UserDto {
    public String gender;
    public Name name;
    public Location location;
    public Dob dob;

    public static class Name {
        public String first;
        public String last;
    }

    public static class Location {
        public String country;
    }

    public static class Dob {
        public int age;
    }
}