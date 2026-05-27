package itc.healthtrackapp.service;

import itc.healthtrackapp.model.UserProfile;

public final class AuthSession {
    private static AuthSession current;

    private final String uid;
    private final String email;
    private final String idToken;
    private final String refreshToken;
    private UserProfile profile;

    public AuthSession(String uid, String email, String idToken, String refreshToken) {
        this.uid = uid;
        this.email = email;
        this.idToken = idToken;
        this.refreshToken = refreshToken;
    }

    public static AuthSession current() {
        return current;
    }

    public static void setCurrent(AuthSession session) {
        current = session;
    }

    public static void clear() {
        current = null;
    }

    public String uid() {
        return uid;
    }

    public String email() {
        return email;
    }

    public String idToken() {
        return idToken;
    }

    public String refreshToken() {
        return refreshToken;
    }

    public UserProfile profile() {
        return profile;
    }

    public void setProfile(UserProfile profile) {
        this.profile = profile;
    }
}
