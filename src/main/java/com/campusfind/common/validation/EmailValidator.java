package com.campusfind.common.validation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Email validation utility that checks:
 * 1. Email format validity
 * 2. Domain has MX (Mail Exchange) records (can receive emails)
 */
@Component
public class EmailValidator {
    
    private static final Logger log = LoggerFactory.getLogger(EmailValidator.class);
    
    // RFC 5322 compliant email pattern (simplified)
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$"
    );
    
    // Common disposable email domains to block
    private static final List<String> DISPOSABLE_DOMAINS = List.of(
        "tempmail.com", "throwaway.email", "guerrillamail.com", 
        "mailinator.com", "10minutemail.com", "trashmail.com"
    );
    
    /**
     * Validate email format and check if domain can receive emails
     * 
     * @param email the email address to validate
     * @return true if email is valid and domain has MX records
     */
    public boolean isValidEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        
        String normalizedEmail = InputNormalizer.normalizeEmail(email);
        
        // Check format
        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            return false;
        }
        
        // Extract domain
        String domain = extractDomain(normalizedEmail);
        if (domain == null) {
            return false;
        }
        
        // Block disposable email domains
        if (isDisposableDomain(domain)) {
            log.warn("Blocked disposable email domain: {}", domain);
            return false;
        }
        
        // Check if domain has MX records
        return hasMXRecords(domain);
    }
    
    /**
     * Validate email and return detailed error message if invalid
     * 
     * @param email the email address to validate
     * @return error message if invalid, null if valid
     */
    public String validateWithMessage(String email) {
        if (email == null || email.isBlank()) {
            return "Email address is required";
        }
        
        String normalizedEmail = InputNormalizer.normalizeEmail(email);
        
        // Check format
        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            return "Please enter your correct email";
        }
        
        // Extract domain
        String domain = extractDomain(normalizedEmail);
        if (domain == null) {
            return "Please enter your correct email";
        }
        
        // Block disposable email domains
        if (isDisposableDomain(domain)) {
            return "Disposable email addresses are not allowed";
        }
        
        // Check if domain has MX records
        if (!hasMXRecords(domain)) {
            return "Please enter your correct email";
        }
        
        return null; // Valid
    }
    
    /**
     * Check if domain has MX (Mail Exchange) records
     * 
     * @param domain the domain to check
     * @return true if domain has MX records
     */
    private boolean hasMXRecords(String domain) {
        try {
            Hashtable<String, String> env = new Hashtable<>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            
            DirContext ctx = new InitialDirContext(env);
            Attributes attrs = ctx.getAttributes(domain, new String[]{"MX"});
            Attribute mx = attrs.get("MX");
            
            if (mx != null && mx.size() > 0) {
                log.debug("Domain {} has {} MX record(s)", domain, mx.size());
                return true;
            }
            
            log.warn("Domain {} has no MX records", domain);
            return false;
            
        } catch (NamingException e) {
            // DNS lookup failed - could be network issue or invalid domain
            log.warn("DNS lookup failed for domain {}: {}", domain, e.getMessage());
            
            // For well-known domains, allow even if DNS temporarily fails
            if (isWellKnownDomain(domain)) {
                log.info("Allowing well-known domain {} despite DNS lookup failure", domain);
                return true;
            }
            
            return false;
        }
    }
    
    /**
     * Extract domain from email address
     * 
     * @param email the email address
     * @return domain part, or null if invalid
     */
    private String extractDomain(String email) {
        int atIndex = email.lastIndexOf('@');
        if (atIndex <= 0 || atIndex >= email.length() - 1) {
            return null;
        }
        return email.substring(atIndex + 1).toLowerCase();
    }
    
    /**
     * Check if domain is a disposable email service
     * 
     * @param domain the domain to check
     * @return true if domain is disposable
     */
    private boolean isDisposableDomain(String domain) {
        return DISPOSABLE_DOMAINS.stream()
                .anyMatch(disposable -> domain.equalsIgnoreCase(disposable));
    }
    
    /**
     * Check if domain is a well-known email provider
     * Used as fallback when DNS lookup fails
     * 
     * @param domain the domain to check
     * @return true if well-known provider
     */
    private boolean isWellKnownDomain(String domain) {
        List<String> wellKnownDomains = List.of(
            "gmail.com", "yahoo.com", "outlook.com", "hotmail.com",
            "icloud.com", "protonmail.com", "aol.com", "mail.com",
            "zoho.com", "yandex.com", "gmx.com", "bdu.edu.et"
        );
        if (wellKnownDomains.stream().anyMatch(known -> domain.equalsIgnoreCase(known))) {
            return true;
        }
        String lower = domain.toLowerCase();
        return lower.endsWith(".edu.et") || lower.endsWith(".edu");
    }
    
    /**
     * Get list of MX records for a domain (for debugging/testing)
     * 
     * @param domain the domain to check
     * @return list of MX record hosts
     */
    public List<String> getMXRecords(String domain) {
        List<String> mxRecords = new ArrayList<>();
        
        try {
            Hashtable<String, String> env = new Hashtable<>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            
            DirContext ctx = new InitialDirContext(env);
            Attributes attrs = ctx.getAttributes(domain, new String[]{"MX"});
            Attribute mx = attrs.get("MX");
            
            if (mx != null) {
                for (int i = 0; i < mx.size(); i++) {
                    mxRecords.add(mx.get(i).toString());
                }
            }
            
        } catch (NamingException e) {
            log.debug("Could not retrieve MX records for {}: {}", domain, e.getMessage());
        }
        
        return mxRecords;
    }
}
