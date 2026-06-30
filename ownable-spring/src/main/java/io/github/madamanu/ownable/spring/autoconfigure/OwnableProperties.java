package io.github.madamanu.ownable.spring.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for Ownable.
 * 
 * Usage in application.yml:
 * {@code
 * ownable:
 *   enabled: true
 *   owner-property-name: ownerId
 * }
 */
@ConfigurationProperties(prefix = "ownable")
public class OwnableProperties {

    /**
     * Enable or disable Ownable authorization. Default: true
     */
    private boolean enabled = true;

    /**
     * The property name to look for when extracting owner ID from resources.
     * If empty, will auto-detect common patterns (ownerId, owner, userId, etc.)
     * Default: (empty - auto-detect)
     */
    private String ownerPropertyName = "";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getOwnerPropertyName() {
        return ownerPropertyName;
    }

    public void setOwnerPropertyName(String ownerPropertyName) {
        this.ownerPropertyName = ownerPropertyName;
    }
}

