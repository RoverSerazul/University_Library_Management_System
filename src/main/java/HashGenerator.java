import org.mindrot.jbcrypt.BCrypt;

public class HashGenerator {
    public static void main(String[] args) {
        String password = "1122"; // replace
        String hash = BCrypt.hashpw(password, BCrypt.gensalt(12));
        System.out.println(hash);
    }
}
