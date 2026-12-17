package com.lendledger.config;

import nl.martijndwars.webpush.PushService;
import nl.martijndwars.webpush.Utils;
import org.bouncycastle.jce.interfaces.ECPrivateKey;
import org.bouncycastle.jce.interfaces.ECPublicKey;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Security;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;
import java.util.Properties;

/**
 * VAPID keys identify OUR server to the browsers' push services (Google, Mozilla, ...).
 * <p>
 * Where the keys come from (first match wins):
 * <ol>
 *   <li>app.push.public-key / app.push.private-key in application.properties (or env vars);</li>
 *   <li>the key file (default {@code vapid-keys.properties} in the folder you start the backend from);</li>
 *   <li>otherwise a new key pair is generated ONCE and saved to that file.</li>
 * </ol>
 * The keys must stay the same between restarts - with new keys every browser would have
 * to subscribe again. That is why generated keys are saved to a file.
 * <p>
 * If anything fails, push is simply disabled; the rest of the app keeps working.
 */
@Component
public class VapidKeyProvider {

    private static final Logger log = LoggerFactory.getLogger(VapidKeyProvider.class);

    static {
        // The web-push library needs the BouncyCastle crypto provider.
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    private boolean enabled;
    private String publicKey;
    private PushService pushService;

    public VapidKeyProvider(@Value("${app.push.enabled:true}") boolean enabled,
                            @Value("${app.push.public-key:}") String publicKey,
                            @Value("${app.push.private-key:}") String privateKey,
                            @Value("${app.push.subject}") String subject,
                            @Value("${app.push.key-file}") String keyFile) {
        if (!enabled) {
            log.info("Web push is disabled (app.push.enabled=false)");
            return;
        }
        try {
            if (publicKey.isBlank() || privateKey.isBlank()) {
                String[] keys = loadOrCreateKeyFile(Paths.get(keyFile).toAbsolutePath());
                publicKey = keys[0];
                privateKey = keys[1];
            }
            this.pushService = new PushService(publicKey, privateKey, subject);
            this.publicKey = publicKey;
            this.enabled = true;
        } catch (Exception e) {
            log.warn("Web push disabled - could not load VAPID keys: {}", e.getMessage());
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Base64url public key the browser passes to pushManager.subscribe(). */
    public String getPublicKey() {
        return publicKey;
    }

    public PushService getPushService() {
        return pushService;
    }

    // ---------- key file ----------

    private static String[] loadOrCreateKeyFile(Path file) throws IOException, GeneralSecurityException {
        Properties props = new Properties();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                props.load(reader);
            }
            log.info("Loaded VAPID keys from {}", file);
        } else {
            String[] generated = generateKeyPair();
            props.setProperty("public-key", generated[0]);
            props.setProperty("private-key", generated[1]);
            try (Writer writer = Files.newBufferedWriter(file)) {
                props.store(writer, "LendLedger VAPID keys - keep this file private and do not commit it");
            }
            log.info("Generated new VAPID keys and saved them to {}", file);
        }
        return new String[]{props.getProperty("public-key"), props.getProperty("private-key")};
    }

    /** New P-256 key pair, both keys base64url-encoded (the format browsers and web-push expect). */
    static String[] generateKeyPair() throws GeneralSecurityException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("ECDH", BouncyCastleProvider.PROVIDER_NAME);
        generator.initialize(new ECGenParameterSpec(Utils.CURVE));
        KeyPair pair = generator.generateKeyPair();
        Base64.Encoder base64 = Base64.getUrlEncoder().withoutPadding();
        return new String[]{
                base64.encodeToString(Utils.encode((ECPublicKey) pair.getPublic())),
                base64.encodeToString(Utils.encode((ECPrivateKey) pair.getPrivate()))
        };
    }
}
