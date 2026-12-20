package dev.w0fv1.uclient.karvl;

import dev.w0fv1.uclient.value.karvl.KarvlCatalog;
import dev.w0fv1.uclient.value.karvl.KarvlException;
import dev.w0fv1.uclient.value.karvl.KarvlServer;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

final class KarvlParser {
    private static final Pattern VM_LIMIT = Pattern.compile(
            "You have reached a maximum of (\\d+) virtual machines\\.", Pattern.CASE_INSENSITIVE);
    private final ObjectMapper mapper;

    KarvlParser(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    KarvlCatalog catalog(String html) {
        Document document = Jsoup.parse(html);
        Element form = document.getElementById("create-vm-form");
        if (form == null || form.selectFirst("input[name=cmd][value=create_vm]") == null) {
            throw KarvlException.FormatChanged();
        }
        List<KarvlCatalog.Region> regions = new ArrayList<>();
        for (Element element : form.select("[regionid][regionname]")) {
            regions.add(new KarvlCatalog.Region(formValue(document, element.attr("regionid"), "region"),
                    requiredAttribute(element, "regionname")));
        }
        List<KarvlCatalog.Image> images = new ArrayList<>();
        for (Element element : form.select("[osid][osname][imagetype]")) {
            BigDecimal storage = BigDecimal.ZERO;
            if (element.hasAttr("vmdiskspace")) {
                storage = decimal(element, "vmdiskspace");
            }
            images.add(new KarvlCatalog.Image(formValue(document, element.attr("osid"), "os"),
                    requiredAttribute(element, "osname"), requiredAttribute(element, "imagetype"), storage));
        }
        List<KarvlCatalog.Plan> plans = new ArrayList<>();
        for (Element row : form.select("[id=product-parent-row][region-id][product-id]")) {
            Element element = row.selectFirst("[id=product]");
            if (element == null || !List.of("0", "1").contains(element.attr("product-disabled"))) {
                throw KarvlException.FormatChanged();
            }
            plans.add(new KarvlCatalog.Plan(formValue(document, row.attr("product-id"), "product"),
                    formValue(document, row.attr("region-id"), "region"),
                    requiredAttribute(element, "product-plan-name"), requiredAttribute(element, "product-plan-detail"),
                    decimal(element, "monthly-price"), decimal(element, "hourly-price"), decimal(element, "storage"),
                    element.attr("product-disabled").equals("0")));
        }
        List<KarvlCatalog.SshKey> keys = new ArrayList<>();
        for (Element option : form.select("select[name=ssh_key] option[value]")) {
            if (!option.val().isBlank()) {
                keys.add(new KarvlCatalog.SshKey(option.val(), option.text()));
            }
        }
        if (regions.isEmpty() || images.isEmpty() || plans.isEmpty()) {
            throw KarvlException.FormatChanged();
        }
        return new KarvlCatalog(regions, images, plans, keys);
    }

    List<KarvlServer.Summary> list(String html) {
        Document document = Jsoup.parse(html);
        if (!document.title().contains("Virtual Machine") || document.selectFirst("a[href$=/vm/create]") == null) {
            throw KarvlException.FormatChanged();
        }
        List<KarvlServer.Summary> servers = new ArrayList<>();
        for (Element row : document.select(".list-of-vm-row[service-id]")) {
            Element link = row.selectFirst("a[href*=usage?s=]");
            Element specification = row.selectFirst(".vm-description-detail-row");
            if (link == null || specification == null || row.childrenSize() < 3) {
                throw KarvlException.FormatChanged();
            }
            try {
                servers.add(new KarvlServer.Summary(UUID.fromString(requiredAttribute(row, "service-id")),
                        link.text(), specification.text(), row.child(2).text()));
            } catch (IllegalArgumentException exception) {
                throw KarvlException.FormatChanged(exception);
            }
        }
        return List.copyOf(servers);
    }

    KarvlServer detail(JsonNode node, UUID service) {
        if (!node.isObject() || !node.path("service").asString("").equals(service.toString())
                || node.path("status").asString("").isBlank() || !node.hasNonNull("progress")) {
            throw KarvlException.FormatChanged();
        }
        try {
            return mapper.treeToValue(node, KarvlServer.class);
        } catch (JacksonException exception) {
            throw KarvlException.FormatChanged(exception);
        }
    }

    JsonNode json(String body) {
        try {
            JsonNode node = mapper.readTree(body);
            if (node == null || node.isNull() || node.isBoolean()) {
                throw new KarvlException("UPSTREAM_REJECTED", "Karvl 未返回请求的数据，请检查服务器标识与访问权限");
            }
            if (!node.isObject() && !node.isArray()) {
                throw KarvlException.FormatChanged();
            }
            return node;
        } catch (JacksonException exception) {
            throw KarvlException.FormatChanged(exception);
        }
    }

    void requireNoError(String html) {
        Document document = Jsoup.parse(html);
        Element notice = document.selectFirst(".alert-danger, .alert-warning, .notice-border-2");
        if (notice != null) {
            String message = notice.text();
            Matcher limit = VM_LIMIT.matcher(message);
            if (limit.find()) {
                throw new KarvlException("VM_LIMIT_REACHED", "Karvl 当前账号最多允许 " + limit.group(1)
                        + " 台服务器，已达到数量上限。本次未创建服务器，请申请提高限额。");
            }
            throw new KarvlException("UPSTREAM_REJECTED", "Karvl 拒绝了操作：" + message);
        }
    }

    private String formValue(Document document, String id, String field) {
        Element input = document.getElementById(id);
        if (input == null || !input.attr("name").equals(field) || input.val().isBlank()) {
            throw KarvlException.FormatChanged();
        }
        return input.val();
    }

    private String requiredAttribute(Element element, String name) {
        String value = element.attr(name);
        if (value.isBlank()) {
            throw KarvlException.FormatChanged();
        }
        return value;
    }

    private BigDecimal decimal(Element element, String name) {
        try {
            return new BigDecimal(requiredAttribute(element, name));
        } catch (NumberFormatException exception) {
            throw KarvlException.FormatChanged(exception);
        }
    }
}
