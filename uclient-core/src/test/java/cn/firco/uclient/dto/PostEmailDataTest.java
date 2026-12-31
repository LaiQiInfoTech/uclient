package cn.firco.uclient.dto;

import cn.firco.uclient.value.MailPriority;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PostEmailDataTest {
    @Test
    void priorityDefaultsToNormalForExistingCallersAndNullInput() {
        assertThat(new PostEmailData().getPriority()).isEqualTo(MailPriority.NORMAL);
        assertThat(new PostEmailData("Subject", "Body", "recipient@example.invalid").getPriority()).isEqualTo(MailPriority.NORMAL);
        PostEmailData mail = new PostEmailData(new String[]{"recipient@example.invalid"}, "Subject", "Body", "<p>Body</p>");
        assertThat(mail.getPriority()).isEqualTo(MailPriority.NORMAL);

        mail.setPriority(MailPriority.HIGH);
        assertThat(mail.getPriority()).isEqualTo(MailPriority.HIGH);

        mail.setPriority(null);
        assertThat(mail.getPriority()).isEqualTo(MailPriority.NORMAL);
    }
}
