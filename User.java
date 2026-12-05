package com.aisqlassistant.model;

/**
 * Simple immutable-ish POJO representing an application user.
 */
public class User {
    private int id;
    private String username;
    private String passwordHash;
    private String salt;

    public User() { }

    public User(int id, String username) {
        this.id = id;
        this.username = username;
    }

    public User(String username, String passwordHash, String salt) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = salt; }

    @Override
    public String toString() {
        return username;
    }
}
