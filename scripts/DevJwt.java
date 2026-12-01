import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.*;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;

/** Generates credentials for the local WireMock demonstration only. */
public class DevJwt {
    public static void main(String[] args) throws Exception {
        var directory = Path.of(".local-security");
        Files.createDirectories(directory);
        var privateKeyFile = directory.resolve("private-key.pk8");
        if (!Files.exists(privateKeyFile)) {
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            Files.write(privateKeyFile, generator.generateKeyPair().getPrivate().getEncoded());
        }
        var privateKey = (RSAPrivateCrtKey) KeyFactory.getInstance("RSA").generatePrivate(
                new PKCS8EncodedKeySpec(Files.readAllBytes(privateKeyFile)));
        String jwks = """
                {"keys":[{"kty":"RSA","kid":"cosmocats-dev","use":"sig","alg":"RS256","n":"%s","e":"%s"}]}
                """.formatted(unsigned(privateKey.getModulus()), unsigned(privateKey.getPublicExponent()));
        Files.writeString(directory.resolve("jwks.json"), jwks);
        var apiKeyFile = directory.resolve("api-key.txt");
        if (!Files.exists(apiKeyFile)) {
            byte[] bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            Files.writeString(apiKeyFile, base64(bytes));
        }
        long now = Instant.now().getEpochSecond();
        String header = base64("{\"alg\":\"RS256\",\"kid\":\"cosmocats-dev\",\"typ\":\"JWT\"}");
        String payload = base64("""
                {"sub":"demo-space-cat","iss":"http://localhost:8081","aud":"cosmocats-marketplace","iat":%d,"exp":%d,"scope":"marketplace:read marketplace:write"}
                """.formatted(now, now + 900));
        String input = header + "." + payload;
        var signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey);
        signature.update(input.getBytes(StandardCharsets.US_ASCII));
        Files.writeString(directory.resolve("token.txt"), input + "." + base64(signature.sign()));
        System.out.println("Local credentials written to .local-security; token expires in 15 minutes.");
    }

    private static String unsigned(BigInteger value) {
        byte[] bytes = value.toByteArray();
        return base64(bytes[0] == 0 ? Arrays.copyOfRange(bytes, 1, bytes.length) : bytes);
    }

    private static String base64(String value) {
        return base64(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String base64(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
