package dev.w0fv1.uclient.value;

import lombok.Data;

import java.util.List;

@Data
public class UThreadPublicPage {
    private List<UThreadPublicData> threadList = List.of();
    private Integer page;
    private Integer size;
    private Long totalElements;
    private Integer totalPages;
}
