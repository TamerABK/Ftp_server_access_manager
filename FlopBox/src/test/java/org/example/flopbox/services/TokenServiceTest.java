package org.example.flopbox.services;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TokenServiceTest {

    @Test
    void createToken_andLookup_returnsUsername() {
        TokenService svc = new TokenService();
        String token = svc.createToken("alice");
        assertNotNull(token);
        assertFalse(token.isBlank());
        assertEquals("alice", svc.getUsernameForToken(token));
    }

    @Test
    void createToken_twice_returnsDifferentTokens_bothResolve() {
        TokenService svc = new TokenService();
        String t1 = svc.createToken("alice");
        String t2 = svc.createToken("alice");

        assertNotEquals(t1, t2);
        assertEquals("alice", svc.getUsernameForToken(t1));
        assertEquals("alice", svc.getUsernameForToken(t2));
    }

    @Test
    void revoke_removesToken() {
        TokenService svc = new TokenService();
        String token = svc.createToken("alice");

        svc.revoke(token);
        assertNull(svc.getUsernameForToken(token));
    }
}
