package ua.studyplanner.account;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import ua.studyplanner.account.security.AuthThrottle;

import static org.junit.jupiter.api.Assertions.*;

class AuthThrottleTest {

    private record Result(boolean passed, MockHttpServletResponse response) {}

    private static Result send(AuthThrottle filter, String method, String path, String address) throws Exception {
        var request = new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        request.setRemoteAddr(address);
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        return new Result(chain.getRequest() != null, response);
    }

    @Test
    void loginAndRegistrationAttemptsAboveLimitAreRejected() throws Exception {
        var filter = new AuthThrottle();
        for (int i = 0; i < 15; i++) {
            assertTrue(send(filter, "POST", "/api/auth/login", "10.0.0.1").passed());
            assertTrue(send(filter, "POST", "/api/auth/register", "10.0.0.1").passed());
        }
        var blocked = send(filter, "POST", "/api/auth/login", "10.0.0.1");
        assertFalse(blocked.passed());
        assertEquals(429, blocked.response().getStatus());
        assertEquals("900", blocked.response().getHeader("Retry-After"));
        assertTrue(blocked.response().getContentAsString().contains("Забагато спроб"));
    }

    @Test
    void limitIsCountedSeparatelyForEachAddress() throws Exception {
        var filter = new AuthThrottle();
        for (int i = 0; i < 30; i++) send(filter, "POST", "/api/auth/login", "10.0.0.1");
        assertFalse(send(filter, "POST", "/api/auth/login", "10.0.0.1").passed());
        assertTrue(send(filter, "POST", "/api/auth/login", "10.0.0.2").passed());
    }

    @Test
    void otherRequestsAreNotLimited() throws Exception {
        var filter = new AuthThrottle();
        for (int i = 0; i < 40; i++) {
            assertTrue(send(filter, "GET", "/api/auth/me", "10.0.0.1").passed());
            assertTrue(send(filter, "POST", "/api/subjects", "10.0.0.1").passed());
        }
    }
}
