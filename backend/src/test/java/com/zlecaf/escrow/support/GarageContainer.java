package com.zlecaf.escrow.support;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.Transferable;

/**
 * Un vrai Garage (stockage objet compatible S3) pour les tests, à la version déployée.
 *
 * <p>Au démarrage, Garage crée lui-même la clé d'accès et le seau : le test n'a rien à
 * amorcer. {@code /health} ne répond 200 qu'une fois les deux en place.
 */
public class GarageContainer extends GenericContainer<GarageContainer> {

    private static final String IMAGE = "dxflrs/garage:v2.4.1";
    private static final int S3_PORT = 3900;
    private static final int ADMIN_PORT = 3903;

    private static final String CONFIG = """
            metadata_dir = "/var/lib/garage/meta"
            data_dir = "/var/lib/garage/data"
            db_engine = "sqlite"
            replication_factor = 1
            rpc_bind_addr = "127.0.0.1:3901"
            rpc_public_addr = "127.0.0.1:3901"

            [s3_api]
            api_bind_addr = "0.0.0.0:3900"
            s3_region = "us-east-1"

            [admin]
            api_bind_addr = "0.0.0.0:3903"
            """;

    private final String accessKey = "escrow-storage";
    private final String secretKey = randomHex();

    public GarageContainer(String bucket) {
        super(IMAGE);
        withCopyToContainer(Transferable.of(CONFIG), "/etc/garage.toml");
        withEnv("GARAGE_RPC_SECRET", randomHex());
        withEnv("GARAGE_DEFAULT_ACCESS_KEY", accessKey);
        withEnv("GARAGE_DEFAULT_SECRET_KEY", secretKey);
        withEnv("GARAGE_DEFAULT_BUCKET", bucket);
        withCommand("/garage", "server", "--single-node", "--default-bucket");
        withExposedPorts(S3_PORT, ADMIN_PORT);
        waitingFor(Wait.forHttp("/health").forPort(ADMIN_PORT).forStatusCode(200)
                .withStartupTimeout(Duration.ofMinutes(1)));
    }

    public String endpoint() {
        return "http://" + getHost() + ":" + getMappedPort(S3_PORT);
    }

    public String accessKey() {
        return accessKey;
    }

    public String secretKey() {
        return secretKey;
    }

    private static String randomHex() {
        byte[] raw = new byte[32];
        new SecureRandom().nextBytes(raw);
        return HexFormat.of().formatHex(raw);
    }
}
