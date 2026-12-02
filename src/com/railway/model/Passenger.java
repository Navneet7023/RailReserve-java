package com.railway.model;

import com.railway.exception.InvalidInputException;

public class Passenger {
    private final String name;
    private final int age;
    private final String gender;

    public Passenger(String name, int age, String gender) {
        if (name == null || name.isBlank()) {
            throw new InvalidInputException("Passenger name cannot be blank.");
        }
        if (age < 1 || age > 120) {
            throw new InvalidInputException("Passenger age must be between 1 and 120.");
        }
        if (gender == null || gender.isBlank()) {
            throw new InvalidInputException("Passenger gender cannot be blank.");
        }
        this.name = name.trim();
        this.age = age;
        this.gender = gender.trim();
    }

    public String getName() {
        return name;
    }

    public int getAge() {
        return age;
    }

    public String getGender() {
        return gender;
    }

    public boolean isSeniorCitizen() {
        return age >= 60;
    }
}
