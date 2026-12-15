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

    void start() {
        java.util.Set<SiteIdentity> identities = new java.util.HashSet<>();
        for (Userver site : sites) {
            UserverWebsiteCredential credential = site.config().getWebsiteCredential();
            if (credential != null && credential.isValid() &&
                    !identities.add(new SiteIdentity(site.config().getHost(), credential.getId()))) {
                throw new IllegalStateException("Duplicate userver site identity: " + credential.getId());
            }
        }
        for (Userver site : sites) {
            UserverWebsiteCredential credential = site.config().getWebsiteCredential();
            if (credential != null && credential.isValid()) {
                UserverSiteCallbackRegistry registry = callbacks.get(site.web().name());
                connections.add(UserverPushConnection.connect(URI.create(site.config().getHost()),
                        credential.getId().toString(), credential.getSecret(),
                        (event, data) -> UserverSiteRouteRegistry.dispatch(site, registry, event, data).status() == HttpStatus.OK));
            }
        }
    }

    @Override
    public void close() {
        connections.forEach(UserverPushConnection::close);
    }
}
