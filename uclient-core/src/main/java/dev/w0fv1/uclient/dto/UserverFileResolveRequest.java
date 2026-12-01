package dev.w0fv1.uclient.dto;

import java.util.List;

public record UserverFileResolveRequest(String accessId, List<Long> fileIds) {
}
