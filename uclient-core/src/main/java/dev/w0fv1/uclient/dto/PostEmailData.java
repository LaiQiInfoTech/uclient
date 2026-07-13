package dev.w0fv1.uclient.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;



@Data
@NoArgsConstructor
@AllArgsConstructor
public class PostEmailData {

    public PostEmailData(String subject, String content, String[] tos) {
        this.to = new String[tos.length];
        System.arraycopy(tos, 0, this.to, 0, tos.length);

        this.subject = subject;
        this.content = content;
    }

    public PostEmailData(String subject, String content, String to) {
        this(subject, content, new String[]{to});
    }


    public void addTo(String to) {
        if (this.to == null) {
            this.to = new String[]{to};
            return;
        }
        String[] newTo = new String[this.to.length + 1];
        System.arraycopy(this.to, 0, newTo, 0, this.to.length);
        newTo[this.to.length] = to;
        this.to = newTo;
    }


    private String[] to;

    private String subject;

    private String content;
    private String htmlContent;

}



