package ca.yorku.eecs4413.fritzev; 

import org.springframework.boot.SpringApplication; 
import org.springframework.boot.autoconfigure.SpringBootApplication; 
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

// Fritz EV Online Store - back end entry point. 
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class FritzEvApplication { 

    public static void main(String[] args) { 
        SpringApplication.run(FritzEvApplication.class, args); 
    } 
} 
