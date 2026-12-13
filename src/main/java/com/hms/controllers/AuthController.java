package com.hms.controllers;

import com.hms.domain.DomainException;
import com.hms.domain.User;
import com.hms.storage.UserRepository;
import java.util.Optional;

public class AuthController{

    private final UserRepository userRepository;
    private User currentUser;
    private String statusMessage;
    private boolean isError;

    public AuthController(UserRepository userRepository){
        this.userRepository = DomainException.requireNonNull(userRepository, "UserRepository is required.");
        this.statusMessage = "";
        this.isError = false;
    }

    public boolean login(String id, String password){
        if (id == null || id.isBlank() || password == null || password.isBlank()){
            fail("ID and password are required.");
            return false;
        }

        Optional<User> found = userRepository.findById(id.trim());
        if (found.isEmpty() || !found.get().checkPassword(password)){
            fail("Invalid ID or password.");
            return false;
        }

        currentUser = found.get();
        succeed("Logged in successfully.");
        return true;
    }

    public void logout(){
        currentUser = null;
        succeed("Logged out successfully.");
    }

    public boolean updateCurrentUserProfile(String newName, String newPhone, String newPassword){
        if (currentUser == null){
            fail("You must be logged in to update your profile.");
            return false;
        }

        try{
            currentUser.updateProfile(newName, newPhone, newPassword);
            userRepository.save(currentUser);
            succeed("Profile updated successfully.");
            return true;
        }catch (DomainException e){
            fail(e.getMessage());
            return false;
        }
    }

    public boolean isAuthenticated(){
        return currentUser != null;
    }

    public User getCurrentUser(){
        return currentUser;
    }

    public String getStatusMessage(){
        return statusMessage;
    }

    public boolean isError(){
        return isError;
    }

    private void succeed(String message){
        this.statusMessage = message;
        this.isError = false;
    }

    private void fail(String message){
        this.statusMessage = message;
        this.isError = true;
    }
}
