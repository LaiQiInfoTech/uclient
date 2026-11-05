package dev.w0fv1.uclient.value.karvl;

import java.math.BigDecimal;
import java.util.List;

public record KarvlCatalog(List<Region> regions, List<Image> images, List<Plan> plans, List<SshKey> sshKeys) {
    public KarvlCatalog {
        regions = List.copyOf(regions);
        images = List.copyOf(images);
        plans = List.copyOf(plans);
        sshKeys = List.copyOf(sshKeys);
    }

    public record Region(String id, String name) {
    }

    public record Image(String id, String name, String type, BigDecimal minimumStorageGb) {
    }

    public record Plan(String id, String regionId, String name, String specification, BigDecimal monthlyPrice,
                       BigDecimal hourlyPrice, BigDecimal storageGb, boolean available) {
    }

    public record SshKey(String id, String name) {
    }
}
