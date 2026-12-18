package com.example.lab2jee.security;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.security.enterprise.credential.UsernamePasswordCredential;
import jakarta.security.enterprise.identitystore.CredentialValidationResult;
import jakarta.security.enterprise.identitystore.IdentityStore;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.logging.Logger;

// In-memory identity store. The users and their groups are fixed here,
// the passwords come from users.properties which is NOT committed to Git
// (copy users.properties.example and pick your own passwords).
@ApplicationScoped
public class LocalIdentityStore implements IdentityStore {
    private static final Logger LOG = Logger.getLogger(LocalIdentityStore.class.getName());

    private static final Map<String, Set<String>> GROUPS = Map.of(
            "librarian", Set.of("STAFF"),
            "student", Set.of("MEMBER"));

    private final Properties passwords = new Properties();

    @PostConstruct
    void loadPasswords() {
        try (InputStream in = getClass().getResourceAsStream("/users.properties")) {
            if (in == null) {
                LOG.warning("users.properties not found, nobody will be able to log in");
                return;
            }
            passwords.load(in);
        } catch (IOException e) {
            LOG.warning("could not read users.properties: " + e.getMessage());
        }
    }

    public CredentialValidationResult validate(UsernamePasswordCredential credential) {
        String user = credential.getCaller();
        String expected = passwords.getProperty(user);
        if (expected != null && GROUPS.containsKey(user) && credential.compareTo(user, expected)) {
            return new CredentialValidationResult(user, GROUPS.get(user));
        }
        return CredentialValidationResult.INVALID_RESULT;
    }
}
