package cn.firco.uclient.dto;

import java.util.List;

public record UserverFileResolveRequest(String accessId, List<Long> fileIds) {
}
