package dev.w0fv1.uclient.karvl;

import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.karvl.KarvlCatalog;
import dev.w0fv1.uclient.value.karvl.KarvlCreate;
import dev.w0fv1.uclient.value.karvl.KarvlException;
import dev.w0fv1.uclient.value.karvl.KarvlPowerCommand;
import dev.w0fv1.uclient.value.karvl.KarvlServer;
import dev.w0fv1.uclient.value.karvl.KarvlUsageQuery;
import org.jsoup.Jsoup;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

public final class KarvlClient implements AutoCloseable {
    private final String email;
    private final String password;
    private final KarvlTransport transport;
    private final KarvlParser parser;
    private KarvlAuthorization authorization;
    private boolean closed;

    public KarvlClient(String email, String password) {
        this(email, password, new KarvlTransport());
    }

    public KarvlClient(String email, String password, String baseUrl) {
        this(email, password, new KarvlTransport(okhttp3.HttpUrl.get(baseUrl)));
    }

    private KarvlClient(String email, String password, KarvlTransport transport) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Karvl 账号与密码不能为空");
        }
        this.email = email;
        this.password = password;
        this.transport = transport;
        this.parser = new KarvlParser(JsonMapper.builder().build());
    }

    public Result<KarvlCatalog> catalog() {
        return call(session -> {
            KarvlTransport.Page page = session.get("/vm/create");
            page.requireAuthenticated();
            return parser.catalog(page.body());
        });
    }

    public Result<List<KarvlServer.Summary>> list() {
        return call(session -> {
            KarvlTransport.Page page = session.get("/vm/");
            page.requireAuthenticated();
            return parser.list(page.body());
        });
    }

    public Result<List<KarvlServer.Summary>> get() {
        return list();
    }

    public Result<KarvlServer> detail(UUID service) {
        if (service == null) return Result.fail("INVALID_REQUEST", "服务器标识不能为空");
        return call(session -> parser.detail(query(session, "/vm/getservicedetailvm",
                Map.of("service", service.toString())), service));
    }

    public Result<KarvlServer> get(String service) {
        try {
            return detail(UUID.fromString(service));
        } catch (IllegalArgumentException exception) {
            return Result.fail("INVALID_REQUEST", "服务器标识无效");
        }
    }

    public Result<KarvlServer.Credential> credentials(UUID service) {
        if (service == null) return Result.fail("INVALID_REQUEST", "服务器标识不能为空");
        return call(session -> {
            KarvlTransport.Page page = session.get("/vm/usage?s=" + service);
            page.requireAuthenticated();
            Document document = Jsoup.parse(page.body());
            Element server = document.getElementById("service-vm");
            Element password = document.getElementById("displayed-password");
            if (server == null || !server.attr("service-id").equals(service.toString()) || password == null) {
                throw KarvlException.FormatChanged();
            }
            if (password.attr("vmpassword").isBlank()) {
                throw new KarvlException("INVALID_STATE", "Karvl 暂未提供服务器密码，请等待部署完成或使用指定 SSH Key");
            }
            return new KarvlServer.Credential(service, password.attr("vmpassword"));
        });
    }

    public Result<JsonNode> usage(KarvlUsageQuery query) {
        if (query == null) return Result.fail("INVALID_REQUEST", "用量查询不能为空");
        if (!query.start().isBefore(query.end())) {
            return Result.fail("INVALID_REQUEST", "用量查询开始时间必须早于结束时间");
        }
        return call(session -> query(session, "/vm/getvmusage", Map.of(
                "service", query.service().toString(),
                "start", Long.toString(query.start().toEpochSecond()),
                "end", Long.toString(query.end().toEpochSecond()))));
    }

    public Result<KarvlServer.Command> create(KarvlCreate create) {
        if (create == null) return Result.fail("INVALID_REQUEST", "创建参数不能为空");
        return call(session -> {
            KarvlTransport.Page page = session.get("/vm/create");
            page.requireAuthenticated();
            KarvlCatalog catalog = parser.catalog(page.body());
            KarvlCatalog.Plan plan = catalog.plans().stream().filter(candidate -> candidate.id().equals(create.planId())).findFirst()
                    .orElseThrow(() -> new KarvlException("INVALID_SELECTION", "套餐不存在，请重新读取目录"));
            if (!plan.regionId().equals(create.regionId()) || !plan.available()) {
                throw new KarvlException("INVALID_SELECTION", "套餐不属于指定地区或暂不可用");
            }
            KarvlCatalog.Image image = catalog.images().stream().filter(candidate -> candidate.id().equals(create.imageId())).findFirst()
                    .orElseThrow(() -> new KarvlException("INVALID_SELECTION", "镜像不存在，请重新读取目录"));
            if (plan.storageGb().compareTo(image.minimumStorageGb()) < 0) {
                throw new KarvlException("INVALID_SELECTION", "套餐磁盘容量不足以安装所选镜像");
            }
            String sshKey = org.apache.commons.lang3.StringUtils.defaultString(create.sshKeyId());
            if (!sshKey.isEmpty() && catalog.sshKeys().stream().noneMatch(key -> key.id().equals(sshKey))) {
                throw new KarvlException("INVALID_SELECTION", "SSH Key 不属于当前账户");
            }
            KarvlTransport.Page result = session.mutate("/vm/cmd", Map.of("cmd", "create_vm", "region", create.regionId(),
                    "os", create.imageId(), "product", create.planId(), "server_hostname", create.hostname(),
                    "ssh_key", sshKey));
            result.requireAuthenticated();
            parser.requireNoError(result.body());
            String serviceId = result.url().queryParameter("s");
            if (serviceId == null || !result.url().encodedPath().startsWith("/vm/")) {
                throw KarvlException.OutcomeUnknown();
            }
            UUID service;
            try {
                service = UUID.fromString(serviceId);
            } catch (IllegalArgumentException exception) {
                throw KarvlException.OutcomeUnknown(exception);
            }
            Document document = Jsoup.parse(result.body());
            Element server = document.getElementById("service-vm");
            if (server == null || !server.attr("service-id").equals(service.toString())) {
                throw KarvlException.OutcomeUnknown();
            }
            return new KarvlServer.Command(service, "SUBMITTED");
        });
    }

    public Result<KarvlServer.Command> power(KarvlPowerCommand command) {
        if (command == null) return Result.fail("INVALID_REQUEST", "电源操作不能为空");
        UUID service = command.service();
        return call(session -> {
            KarvlServer detail = parser.detail(query(session, "/vm/getservicedetailvm",
                    Map.of("service", service.toString())), service);
            if (!"Active".equals(detail.status()) || !("ON".equals(detail.power()) || "OFF".equals(detail.power()))) {
                throw new KarvlException("INVALID_STATE", "服务器正在执行其他操作，无法更改电源状态");
            }
            if ((command.action() == KarvlServer.PowerAction.ON && "ON".equals(detail.power()))
                    || (command.action() != KarvlServer.PowerAction.ON && "OFF".equals(detail.power()))) {
                throw new KarvlException("INVALID_STATE", "服务器已经处于请求的电源状态");
            }
            KarvlTransport.Page result = session.mutate("/vm/cmd", Map.of("cmd", command.action().command(),
                    "service", service.toString()));
            result.requireAuthenticated();
            parser.requireNoError(result.body());
            if (!service.toString().equals(result.url().queryParameter("s"))
                    || Jsoup.parse(result.body()).selectFirst("[id=service-vm][service-id=" + service + "]") == null) {
                throw KarvlException.OutcomeUnknown();
            }
            return new KarvlServer.Command(service, "SUBMITTED");
        });
    }

    public Result<KarvlServer.Command> destroy(UUID service) {
        if (service == null) return Result.fail("INVALID_REQUEST", "服务器标识不能为空");
        return call(session -> {
            KarvlTransport.Page page = session.get("/vm/destroy?s=" + service);
            page.requireAuthenticated();
            Element form = Jsoup.parse(page.body()).getElementById("destroy-form");
            if (form == null || !"cmd".equals(form.attr("action")) || !"POST".equalsIgnoreCase(form.attr("method"))
                    || form.selectFirst("input[name=cmd][value=vm_destroy]") == null
                    || form.selectFirst("input[name=service][value=" + service + "]") == null) {
                throw KarvlException.FormatChanged();
            }
            KarvlTransport.Page result = session.mutate("/vm/cmd", Map.of("cmd", "vm_destroy", "service", service.toString()));
            result.requireAuthenticated();
            parser.requireNoError(result.body());
            if (result.url().encodedPath().equals("/vm/") || result.url().encodedPath().equals("/vm")) {
                boolean exists = parser.list(result.body()).stream()
                        .anyMatch(server -> server.service().equals(service));
                return new KarvlServer.Command(service, exists ? "SUBMITTED" : "DESTROYED");
            }
            if (service.toString().equals(result.url().queryParameter("s"))
                    && Jsoup.parse(result.body()).selectFirst("[id=service-vm][service-id=" + service + "]") != null) {
                return new KarvlServer.Command(service, "SUBMITTED");
            }
            throw KarvlException.OutcomeUnknown();
        });
    }

    @Override
    public void close() {
        closed = true;
        authorization = null;
    }

    private <T> Result<T> call(Function<KarvlTransport.Session, T> action) {
        try {
            ensureLogin();
            try {
                return Result.success(execute(action));
            } catch (KarvlException exception) {
                if (!"AUTH_EXPIRED".equals(exception.getCode())) throw exception;
                authorization = null;
                ensureLogin();
                return Result.success(execute(action));
            }
        } catch (KarvlException exception) {
            org.slf4j.LoggerFactory.getLogger(KarvlClient.class).warn("Karvl 请求失败", exception);
            return Result.failWithCause(exception.getCode(), exception.getMessage(), exception);
        } catch (RuntimeException exception) {
            org.slf4j.LoggerFactory.getLogger(KarvlClient.class).warn("Karvl 服务不可用", exception);
            return Result.failWithCause("UPSTREAM_UNAVAILABLE",
                    exception.getClass().getSimpleName() + "：" + exception.getMessage(), exception);
        }
    }

    private <T> T execute(Function<KarvlTransport.Session, T> action) {
        KarvlTransport.Session session = transport.open(authorization);
        try {
            return action.apply(session);
        } finally {
            authorization = session.authorizationOrNull();
        }
    }

    private void ensureLogin() {
        if (closed) throw new KarvlException("AUTH_EXPIRED", "请重新登录 Karvl");
        if (authorization != null) return;
        KarvlTransport.Session session = transport.open(null);
        KarvlTransport.Page form = session.get("/login/");
        Document document = Jsoup.parse(form.body());
        if (document.selectFirst("input[name=email]") == null
                || document.selectFirst("input[name=password]") == null) {
            throw KarvlException.FormatChanged();
        }
        KarvlTransport.Page result = session.authenticate("/login/", Map.of("email", email, "password", password,
                "fingerprint", "", "browserInfo", KarvlTransport.USER_AGENT, "language", "",
                "screenResolution", ""));
        if (result.url().encodedPath().startsWith("/login")) {
            throw new KarvlException("LOGIN_REJECTED", "Karvl 登录未通过，请核对账密或在控制台完成额外验证");
        }
        result.requireAuthenticated();
        parser.list(result.body());
        authorization = session.authorization();
    }

    private JsonNode query(KarvlTransport.Session session, String path, Map<String, String> fields) {
        KarvlTransport.Page page = session.query(path, fields);
        page.requireAuthenticated();
        try {
            return parser.json(page.body());
        } catch (KarvlException exception) {
            session.get("/vm/").requireAuthenticated();
            throw exception;
        }
    }
}
