package org.nrg.xnattools;

import org.apache.http.Header;
import org.apache.http.HeaderElement;
import org.apache.http.HttpResponse;
import org.apache.http.ProtocolVersion;
import org.apache.http.ParseException;
import org.apache.http.message.BasicHeaderElement;
import org.apache.http.message.BasicHttpResponse;
import org.junit.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SessionManagerTest {

    @Test
    public void sessionExpirationAcceptsAbsoluteExpirationTime() throws Exception {
        SessionManager sessionManager = newSessionManager();
        long expirationTime = System.currentTimeMillis() + 900000L;

        setSessionExpirationTime(sessionManager, Long.toString(expirationTime));

        assertEquals(expirationTime, sessionManager.sessionTimeout);
    }

    @Test
    public void sessionExpirationAcceptsLegacyRequestTimeAndDuration() throws Exception {
        SessionManager sessionManager = newSessionManager();
        long requestTime = System.currentTimeMillis() - 1000L;
        long hostRequestTime = requestTime + 500L;
        long duration = 900000L;
        sessionManager.requestTime = requestTime;

        long before = System.currentTimeMillis();
        setSessionExpirationTime(sessionManager, hostRequestTime + "," + duration);
        long after = System.currentTimeMillis();

        long lowerBound = before - (hostRequestTime - requestTime) + duration;
        long upperBound = after - (hostRequestTime - requestTime) + duration + 1000L;
        assertTrue(sessionManager.sessionTimeout >= lowerBound);
        assertTrue(sessionManager.sessionTimeout <= upperBound);
    }

    private SessionManager newSessionManager() throws Exception {
        Constructor<SessionManager> constructor = SessionManager.class.getDeclaredConstructor(String.class, String.class, String.class);
        constructor.setAccessible(true);
        return constructor.newInstance("http://localhost:8080/xnat", "user", "password");
    }

    private void setSessionExpirationTime(SessionManager sessionManager, String expirationValue) throws Exception {
        HttpResponse response = new BasicHttpResponse(new ProtocolVersion("HTTP", 1, 1), 200, "OK");
        response.addHeader(new SessionExpirationTimeHeader(expirationValue));
        Method method = SessionManager.class.getDeclaredMethod("setSessionExpirationTime", HttpResponse.class);
        method.setAccessible(true);
        method.invoke(sessionManager, response);
    }

    private static class SessionExpirationTimeHeader implements Header {
        private final String expirationValue;

        private SessionExpirationTimeHeader(String expirationValue) {
            this.expirationValue = expirationValue;
        }

        @Override
        public String getName() {
            return "Set-Cookie";
        }

        @Override
        public String getValue() {
            return SessionManager.SESSION_EXPIRATION_TIME + "=" + expirationValue;
        }

        @Override
        public HeaderElement[] getElements() throws ParseException {
            return new HeaderElement[]{new BasicHeaderElement(SessionManager.SESSION_EXPIRATION_TIME, expirationValue)};
        }
    }
}
