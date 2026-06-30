package com.example.chemsburyapp.network;

public class LoginResponse {

    public boolean success;
    public String message;
    public String token;
    public User user;

    public static class User {

        public int id;
        public String name;
        public String email;
        public String role;
        public String status;

    }

}