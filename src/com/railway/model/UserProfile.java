package com.railway.model;

import com.railway.exception.InvalidInputException;

public class UserProfile {
    private String fullName;
    private final String email;
    private String password;
    private String phone;
    private int age;
    private String gender;
    private String city;
    private CoachType preferredClass;

    public UserProfile(String fullName, String email, String password, String phone, int age, String gender, String city, CoachType preferredClass) {
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new InvalidInputException("Valid email is required.");
        }
        if (password == null || password.length() < 4) {
            throw new InvalidInputException("Password must be at least 4 characters.");
        }
        this.email = email.trim().toLowerCase();
        this.password = password;
        update(fullName, phone, age, gender, city, preferredClass);
    }

    public synchronized void update(String fullName, String phone, int age, String gender, String city, CoachType preferredClass) {
        if (fullName == null || fullName.isBlank()) {
            throw new InvalidInputException("Full name cannot be blank.");
        }
        if (age < 1 || age > 120) {
            throw new InvalidInputException("Age must be between 1 and 120.");
        }
        this.fullName = fullName.trim();
        this.phone = phone == null ? "" : phone.trim();
        this.age = age;
        this.gender = (gender == null || gender.isBlank()) ? "M" : gender.trim();
        this.city = city == null ? "" : city.trim();
        this.preferredClass = preferredClass == null ? CoachType.SL : preferredClass;
    }

    public synchronized boolean checkPassword(String candidate) {
        return candidate != null && this.password.equals(candidate);
    }

    public synchronized String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public synchronized String getPhone() { return phone; }
    public synchronized int getAge() { return age; }
    public synchronized String getGender() { return gender; }
    public synchronized String getCity() { return city; }
    public synchronized CoachType getPreferredClass() { return preferredClass; }
}
