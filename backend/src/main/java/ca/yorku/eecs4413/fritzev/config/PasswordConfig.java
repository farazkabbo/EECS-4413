package ca.yorku.eecs4413.fritzev.config; 

import org.springframework.context.annotation.Bean; 
import org.springframework.context.annotation.Configuration; 
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder; 
import org.springframework.security.crypto.password.PasswordEncoder; 
import org.springframework.beans.factory.annotation.Value;

// BCrypt encoder for the Account Manager (M4). 
@Configuration 
public class PasswordConfig { 

    @Bean 
    public PasswordEncoder passwordEncoder(@Value("${fritzev.security.bcrypt-strength:12}") int strength) {
        if (strength < 10 || strength > 14) throw new IllegalArgumentException("BCrypt strength must be between 10 and 14");
        return new BCryptPasswordEncoder(strength);
    } 
} 
