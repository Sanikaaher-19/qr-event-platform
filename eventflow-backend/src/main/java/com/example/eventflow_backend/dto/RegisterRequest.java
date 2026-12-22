package com.example.eventflow_backend.dto;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
@Data
public class RegisterRequest {
    @NotBlank(message="Name is required")
    @Size(max = 100, message = "Name cannot exceed 100 characters")
    private String name;

    @NotBlank (message="Email is required")
    @Email(message="Enter a valid email address")
    @Size(max = 254, message = "Email cannot exceed 254 characters")
    private String email;

    @NotBlank (message="Phone is required")
    @Pattern(regexp="^\\+?[0-9]{10,15}$", message="Invalid phone number")
    private String phone;

    @NotBlank (message="password is required")
    @Size(min=8, max = 72, message="Password must contain 8 to 72 characters")
    private String password;
    
}
