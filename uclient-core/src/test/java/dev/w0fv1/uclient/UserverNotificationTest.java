package dev.w0fv1.uclient;

import dev.w0fv1.uclient.dto.SendNotification;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class UserverNotificationTest {
    @Test
    void sendsUrlAndThreadAndReadsTheNotificationUrl() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse().setHeader("Content-Type", "application/json")
                    .setBody("""
                            {"code":"1","msg":"no error","data":"00000000-0000-0000-0000-000000000001","isf":false}
                            """));
            server.enqueue(new MockResponse().setHeader("Content-Type", "application/json")
                    .setBody("""
                            {"code":"1","msg":"no error","isf":false,"data":[{
                              "id":"00000000-0000-0000-0000-000000000001","recipient":"alice","eventId":"event",
                              "title":"通知","body":"正文","url":"/message","createdTime":"2026-12-09T00:00:00Z",
                              "readTime":null,"senderAccessId":null,"channel":"inbox"
                            }]}
                            """));
            Userver userver = new Userver(UserverConfig.builder().protocol("http")
                    .baseUrl(server.getHostName() + ":" + server.getPort())
                    .websiteCredential(new UserverWebsiteCredential(7L, "site", "site-secret")).build());
            SendNotification input = new SendNotification("inbox", "alice", "event", "通知", "正文", "/message")
                    .withThread("thread-one");

            assertThat(userver.sendNotification(input).isSuccess()).isTrue();
            RecordedRequest send = server.takeRequest();
            assertThat(send.getPath()).isEqualTo("/apiw/w/7/notification");
            JsonNode body = JsonMapper.shared().readTree(send.getBody().readUtf8());
            assertThat(body.get("url").asString()).isEqualTo("/message");
            assertThat(body.get("thread").asString()).isEqualTo("thread-one");
            assertThat(body.has("path")).isFalse();
            assertThat(body.has("threadUuid")).isFalse();

            assertThat(userver.notificationInbox("alice", "inbox", 0, 20).getData())
                    .singleElement().satisfies(notification -> assertThat(notification.url()).isEqualTo("/message"));
        }
    }
}
