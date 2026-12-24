package cn.firco.uclient.value;

import lombok.Data;

import java.util.List;

@Data
public class UThreadSectionPage {
    private List<UThreadSectionData> sectionList = List.of();
    private Integer page;
    private Integer size;
    private Long totalElements;
    private Integer totalPages;
}
