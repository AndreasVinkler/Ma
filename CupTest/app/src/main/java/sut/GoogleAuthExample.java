package sut;

import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;

public class GoogleAuthExample {
    
    public static void main(String[] args) throws Exception {
        GoogleCredentials credentials = GoogleCredentials.newBuilder().build();

        HttpCredentialsAdapter adapter = new HttpCredentialsAdapter(credentials);

        System.out.println("Adapter class: " + adapter.getClass().getName());
        System.out.println("Credentials class: " + credentials.getClass().getName());
    }
}
