package dev.w0fv1.uclient.value;

import lombok.Data;

import java.util.List;

@Data
public class UThreadMessagePublicPage {
    private List<UThreadMessagePublicData> messageList = List.of();
    private Integer page;
    private Integer size;
    private Long totalElements;
    private Integer totalPages;
}
