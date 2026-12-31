package cn.firco.uclient.dto;

import cn.firco.uclient.value.MailPriority;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.Objects;

@Data
@NoArgsConstructor
public class PostEmailData {
    private String[] to;
    private String subject;
    private String content;
    private String htmlContent;
    private MailPriority priority = MailPriority.NORMAL;

    public PostEmailData(String[] to, String subject, String content, String htmlContent) {
        this.to = to;
        this.subject = subject;
        this.content = content;
        this.htmlContent = htmlContent;
    }

    public PostEmailData(String subject, String content, String[] to) {
        this(to.clone(), subject, content, null);
    }

    public PostEmailData(String subject, String content, String to) {
        this(subject, content, new String[]{to});
    }

    public void setPriority(MailPriority priority) {
        this.priority = Objects.requireNonNullElse(priority, MailPriority.NORMAL);
    }

    public void addTo(String recipient) {
        if (to == null) {
            to = new String[]{recipient};
            return;
        }
        to = Arrays.copyOf(to, to.length + 1);
        to[to.length - 1] = recipient;
    }
}
