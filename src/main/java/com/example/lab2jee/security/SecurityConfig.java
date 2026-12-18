package com.example.lab2jee.security;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.security.enterprise.authentication.mechanism.http.BasicAuthenticationMechanismDefinition;

// mechanism = HOW do we get the credentials (HTTP Basic header)
// identity store = WHO is this and which groups (see LocalIdentityStore)
@BasicAuthenticationMechanismDefinition(realmName = "library")
@ApplicationScoped
public class SecurityConfig { }
