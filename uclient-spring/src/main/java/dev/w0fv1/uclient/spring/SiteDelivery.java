package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;
import dev.w0fv1.uclient.push.UserverPushConnection;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import org.springframework.http.HttpStatus;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class SiteDelivery implements AutoCloseable {
    private final List<Userver> sites;
    private final Map<String, UserverSiteCallbackRegistry> callbacks;
    private final List<UserverPushConnection> connections = new ArrayList<>();

    SiteDelivery(List<Userver> sites, Map<String, UserverSiteCallbackRegistry> callbacks) {
        this.sites = sites;
        this.callbacks = callbacks;
    }

    List<Userver> sites() {
        return sites;
    }

    Map<String, UserverSiteCallbackRegistry> callbacks() {
        return callbacks;
    }

    private record SiteIdentity(String host, Long id) {}

    private static final System.Logger LOG = System.getLogger(SiteDelivery.class.getName());
    private final java.util.Set<SiteIdentity> identities = new java.util.HashSet<>();
    private Thread retry;

    void start() {
        List<Userver> pending = new ArrayList<>(sites);
        pending.removeIf(site -> connect(site, true));
        if (!pending.isEmpty()) {
            retry = Thread.startVirtualThread(() -> {
                int delay = 2;
                while (!pending.isEmpty() && !Thread.currentThread().isInterrupted()) {
                    try {
                        Thread.sleep(java.time.Duration.ofSeconds(delay));
                        pending.removeIf(site -> connect(site, false));
                        delay = Math.min(60, delay * 2);
                    } catch (InterruptedException stopped) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
        }
    }

    private boolean connect(Userver site, boolean startup) {
        UserverWebsiteCredential credential;
        try {
            credential = site.config().getWebsiteCredential();
        } catch (RuntimeException failure) {
            LOG.log(System.Logger.Level.WARNING, "Userver registration failed for " + site.web().name(), failure);
            return false;
        }
        if (credential == null || !credential.isValid()) {
            return true;
        }
        if (!identities.add(new SiteIdentity(site.config().getHost(), credential.getId()))) {
            String error = "Duplicate userver site identity: " + credential.getId();
            if (startup) {
                connections.forEach(UserverPushConnection::close);
                throw new IllegalStateException(error);
            }
            LOG.log(System.Logger.Level.ERROR, error);
            return true;
        }
        UserverSiteCallbackRegistry registry = callbacks.get(site.web().name());
        connections.add(UserverPushConnection.connect(URI.create(site.config().getHost()),
                credential.getId().toString(), credential.authorization(),
                (event, data) -> UserverSiteRouteRegistry.dispatch(site, registry, event, data).status() == HttpStatus.OK));
        return true;
    }

    @Override
    public void close() {
        if (retry != null) {
            retry.interrupt();
            try {
                retry.join();
            } catch (InterruptedException stopped) {
                Thread.currentThread().interrupt();
            }
        }
        connections.forEach(UserverPushConnection::close);
    }
}
